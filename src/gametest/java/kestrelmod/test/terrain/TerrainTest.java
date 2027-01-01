package kestrelmod.test.terrain;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import jdk.jfr.Recording;
import jdk.jfr.consumer.RecordedFrame;
import jdk.jfr.consumer.RecordingFile;
import kestrelmod.Kestrel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** Generates real terrain with the game's own chunk system. Only runs with KESTREL_TERRAIN set. */
public final class TerrainTest {
	private static final int SIZE = 20;

	@GameTest(maxTicks = 6000)
	public void terrain(GameTestHelper helper) throws IOException {
		String mode = System.getenv("KESTREL_TERRAIN");
		if (mode == null) {
			helper.succeed();
			return;
		}
		if (mode.equals("fly")) {
			FlightTest flight = new FlightTest(helper.getLevel().getServer());
			helper.onEachTick(() -> {
				boolean done = false;
				try {
					done = flight.tick();
				} catch (Throwable e) {
					Kestrel.LOGGER.error("[TERRAIN] failed", e);
					stop(mode, false);
				}
				if (done) stop(mode, true);
			});
			return;
		}
		boolean passed = false;
		try {
		switch (mode) {
			case "profile" -> {
				profile(level(helper, "overworld"), "overworld");
				profile(level(helper, "the_nether"), "the_nether");
			}
			// One per launch, because the chunks stay in memory.
			case "bench-overworld" -> bench(helper, "overworld", 8);
			case "bench-nether" -> bench(helper, "the_nether", 8);
			case "compare-overworld" -> compare(helper, "overworld", 6);
			default -> {
				compare(helper, "overworld", 6);
				compare(helper, "the_nether", 3);
				compare(helper, "the_end", 2);
			}
		}
			passed = true;
		} catch (Throwable e) {
			Kestrel.LOGGER.error("[TERRAIN] failed", e);
		}
		stop(mode, passed);
	}

	private static void stop(String mode, boolean passed) {
		// Without saving, because nobody needs these thousands of chunks again.
		Kestrel.LOGGER.info("[TERRAIN] {} {}", mode, passed ? "finished" : "FAILED");
		org.apache.logging.log4j.LogManager.shutdown();
		Runtime.getRuntime().halt(passed ? 0 : 1);
	}

	private static ServerLevel level(GameTestHelper helper, String dimension) {
		for (ServerLevel each : helper.getLevel().getServer().getAllLevels()) if (each.dimension().identifier().getPath().equals(dimension)) return each;
		throw new AssertionError("no dimension " + dimension);
	}

	/** Somewhere that no launch has generated before. In chunks. */
	private static int unusedX() {
		return 10_000 + (int) (System.currentTimeMillis() / 1000 % 30_000) * 50;
	}

	/** Generates the same places with Kestrel, and twice without it to prove that vanilla repeats itself. */
	private static void compare(GameTestHelper helper, String dimension, int places) {
		ServerLevel kestrel = level(helper, dimension), vanilla = level(helper, dimension + "_vanilla"), again = level(helper, dimension + "_vanilla_again");
		boolean before = Kestrel.CONFIG.fastTerrain;
		long reads = TerrainStats.CHECKED_READS.sum();
		Set<String> blocks = new HashSet<>();
		int chunks = 0;
		try {
			for (int place = 0; place < places; place++) {
				// Biomes and structures change over longer distances.
				int x = unusedX(), z = -3000 + place * 997;
				Kestrel.CONFIG.fastTerrain = true;
				TerrainStats.checkReads = true;
				List<ChunkContent> fast = generateInOrder(kestrel, x, z);
				TerrainStats.checkReads = false;
				Kestrel.CONFIG.fastTerrain = false;
				List<ChunkContent> slow = generateInOrder(vanilla, x, z), control = generateInOrder(again, x, z);
				if (TerrainStats.WRONG_READ.get() != null) throw new AssertionError("wrong block read at " + TerrainStats.WRONG_READ.get());
				for (int i = 0; i < slow.size(); i++) {
					String repeat = slow.get(i).firstDifference(control.get(i)), changed = slow.get(i).firstDifference(fast.get(i));
					if (repeat != null) throw new AssertionError(dimension + " is not repeatable in vanilla: " + repeat);
					if (changed != null) throw new AssertionError(dimension + " differs with Kestrel: " + changed);
					slow.get(i).addTo(blocks);
					chunks++;
				}
			}
		} finally {
			TerrainStats.checkReads = false;
			Kestrel.CONFIG.fastTerrain = before;
		}
		reads = TerrainStats.CHECKED_READS.sum() - reads;
		Kestrel.LOGGER.info("[TERRAIN] {}: {} chunks are identical, {} kinds of blocks, {} reads checked", dimension, chunks, blocks.size(), reads);
		if (reads < 10_000) throw new AssertionError("too few reads");
	}

	/** Ores and trees reach into neighbouring chunks, and vanilla makes them in whatever order the chunks get ready. Here the order is fixed. */
	private static List<ChunkContent> generateInOrder(ServerLevel level, int fromX, int fromZ) {
		List<ChunkContent> chunks = new ArrayList<>();
		for (int x = -3; x < 9; x++) for (int z = -3; z < 9; z++) level.getChunk(fromX + x, fromZ + z, ChunkStatus.FEATURES);
		for (int x = 0; x < 6; x++) for (int z = 0; z < 6; z++) chunks.add(ChunkContent.of(level, level.getChunk(fromX + x, fromZ + z)));
		return chunks;
	}

	/** Both generate exactly the same places, taking turns in who goes first. */
	private static void bench(GameTestHelper helper, String dimension, int rounds) {
		ServerLevel kestrel = level(helper, dimension), vanilla = level(helper, dimension + "_vanilla");
		boolean before = Kestrel.CONFIG.fastTerrain;
		List<Long> fast = new ArrayList<>(), slow = new ArrayList<>(), fastSingle = new ArrayList<>(), slowSingle = new ArrayList<>();
		for (int round = -2; round < rounds; round++) {
			int x = unusedX(), z = round * 60;
			System.gc();
			for (int turn = 0; turn < 2; turn++) {
				boolean on = (round + turn & 1) == 0;
				Kestrel.CONFIG.fastTerrain = on;
				long single = TerrainStats.SINGLE_THREAD_NANOS.sum();
				long millis = generate(on ? kestrel : vanilla, x, z);
				single = (TerrainStats.SINGLE_THREAD_NANOS.sum() - single) / 1_000_000;
				if (round < 0) continue; // Warm up.
				(on ? fast : slow).add(millis);
				(on ? fastSingle : slowSingle).add(single);
			}
		}
		Kestrel.CONFIG.fastTerrain = before;
		int wins = 0;
		for (int i = 0; i < rounds; i++) if (fast.get(i) < slow.get(i)) wins++;
		long a = median(slow), b = median(fast);
		Kestrel.LOGGER.info("[TERRAIN] {} {} chunks: vanilla {} ms (single thread {}), kestrel {} ms (single thread {}), {}%, faster in {} of {} places", dimension, SIZE * SIZE,
				a, median(slowSingle), b, median(fastSingle), Math.round((b - a) * 100.0 / a), wins, rounds);
		long gc = 0;
		for (var bean : java.lang.management.ManagementFactory.getGarbageCollectorMXBeans()) gc += bean.getCollectionTime();
		Runtime runtime = Runtime.getRuntime();
		Kestrel.LOGGER.info("[TERRAIN]   {} memory: {} of {} MB used, {} ms of garbage collection since the start", dimension, (runtime.totalMemory() - runtime.freeMemory()) >> 20, runtime.maxMemory() >> 20, gc);
		Kestrel.LOGGER.info("[TERRAIN]   {} each place in ms: vanilla {} kestrel {}", dimension, slow, fast);
	}

	private static long median(List<Long> values) {
		return values.stream().sorted().skip(values.size() / 2).findFirst().orElseThrow();
	}

	/** Milliseconds for a square of chunks, all requested at once, like for a player who arrives somewhere new. */
	private static long generate(ServerLevel level, int fromX, int fromZ) {
		long start = System.nanoTime();
		try {
			Method request = ServerChunkCache.class.getDeclaredMethod("getChunkFutureMainThread", int.class, int.class, ChunkStatus.class, boolean.class);
			request.setAccessible(true);
			List<CompletableFuture<?>> chunks = new ArrayList<>();
			for (int x = 0; x < SIZE; x++) for (int z = 0; z < SIZE; z++) chunks.add((CompletableFuture<?>) request.invoke(level.getChunkSource(), fromX + x, fromZ + z, ChunkStatus.FULL, true));
			CompletableFuture<Void> all = CompletableFuture.allOf(chunks.toArray(CompletableFuture[]::new));
			level.getServer().managedBlock(all::isDone);
			all.join();
		} catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
			throw new AssertionError(e);
		}
		return (System.nanoTime() - start) / 1_000_000;
	}

	private static void profile(ServerLevel level, String name) throws IOException {
		int x = unusedX();
		if (level.dimension().identifier().getPath().equals("overworld")) for (int i = 0; i < 2; i++) generate(level, x, 100 + i * 60);
		else generate(level, x, 100);
		try (Recording recording = new Recording()) {
			recording.enable("jdk.ExecutionSample").withPeriod(Duration.ofMillis(10));
			recording.start();
			long millis = 0;
			for (int i = 0; i < 5; i++) {
				long start = System.currentTimeMillis();
				long took = generate(level, x, 400 + i * 60);
				ROUNDS.add(new long[] {start, took});
				millis += took;
			}
			recording.stop();
			Path file = Files.createTempFile("kestrel", ".jfr");
			recording.dump(file);
			report(name, millis / 5, file);
			Files.delete(file);
		}
	}

	private static final List<long[]> ROUNDS = new ArrayList<>();
	private static final String[] STEPS = {"generateFeatures", "buildTerrain", "createBiomes", "doCreateNoiseBiomes", "createStructures", "createReferences", "runLightUpdates", "lightChunk", "initializeLight", "managedBlock"};

	/** What the threads do during each tenth of a round, in samples per 20 ms. */
	private static void timeline(List<jdk.jfr.consumer.RecordedEvent> events) {
		Map<String, double[]> steps = new java.util.TreeMap<>();
		for (var event : events) {
			long time = event.getStartTime().toEpochMilli();
			for (long[] round : ROUNDS) {
				int part = (int) ((time - round[0]) * 10 / Math.max(1, round[1]));
				if (time < round[0] || part > 9) continue;
				String step = "other";
				for (var frame : event.getStackTrace().getFrames()) {
					for (String name : STEPS) if (frame.getMethod().getName().equals(name) && step.equals("other")) step = name;
				}
				steps.computeIfAbsent(step, k -> new double[10])[part] += 200.0 / round[1] / ROUNDS.size();
				steps.computeIfAbsent("~ all", k -> new double[10])[part] += 200.0 / round[1] / ROUNDS.size();
			}
		}
		steps.forEach((step, parts) -> {
			StringBuilder line = new StringBuilder();
			for (double part : parts) line.append(String.format(java.util.Locale.ROOT, "%6.2f", part));
			Kestrel.LOGGER.info("[TERRAIN]   timeline {} {}", String.format("%-20s", step), line);
		});
		ROUNDS.clear();
	}

	private static void report(String name, long millis, Path file) throws IOException {
		Map<String, Integer> self = new HashMap<>(), inclusive = new HashMap<>(), threads = new HashMap<>();
		timeline(RecordingFile.readAllEvents(file).stream().filter(e -> e.getEventType().getName().equals("jdk.ExecutionSample") && e.getStackTrace() != null).toList());
		int total = 0, single = 0;
		Map<String, Integer> singleSelf = new HashMap<>(), singleInclusive = new HashMap<>();
		Set<Long> slices = new HashSet<>(), singleSlices = new HashSet<>();
		for (var event : RecordingFile.readAllEvents(file)) {
			if (!event.getEventType().getName().equals("jdk.ExecutionSample") || event.getStackTrace() == null) continue;
			total++;
			String thread = event.getThread("sampledThread").getJavaName();
			threads.merge(thread == null ? "?" : thread.replaceAll("[0-9]+$", "#"), 1, Integer::sum);
			Set<String> seen = new HashSet<>();
			var frames = event.getStackTrace().getFrames();
			// Only one thread at a time runs these steps, so their time cannot be shared.
			boolean alone = frames.stream().anyMatch(frame -> frame.getMethod().getName().equals("runUntilWait"));
			long slice = event.getStartTime().toEpochMilli() / 20;
			slices.add(slice);
			if (alone) {
				single++;
				singleSlices.add(slice);
			}
			for (int i = 0; i < frames.size(); i++) {
				String method = name(frames.get(i));
				if (i == 0) self.merge(method, 1, Integer::sum);
				if (alone && i == 0) singleSelf.merge(method, 1, Integer::sum);
				if (alone && !seen.contains(method)) singleInclusive.merge(method, 1, Integer::sum);
				if (seen.add(method)) inclusive.merge(method, 1, Integer::sum);
			}
		}
		Kestrel.LOGGER.info("[TERRAIN] {}: {} ms for {} chunks, {} samples", name, millis, SIZE * SIZE, total);
		Kestrel.LOGGER.info("[TERRAIN]   threads: {}", top(threads, total, 10));
		Kestrel.LOGGER.info("[TERRAIN]   single thread: {} samples, busy in {} of {} time slices", single, singleSlices.size(), slices.size());
		Kestrel.LOGGER.info("[TERRAIN]   single self: {}", top(singleSelf, single, 45));
		Kestrel.LOGGER.info("[TERRAIN]   single inclusive: {}", top(singleInclusive, single, 170));
		Kestrel.LOGGER.info("[TERRAIN]   self: {}", top(self, total, 45));
		Kestrel.LOGGER.info("[TERRAIN]   inclusive: {}", top(inclusive, total, 150));
	}

	private static String name(RecordedFrame frame) {
		String type = frame.getMethod().getType().getName();
		return type.substring(type.lastIndexOf('.') + 1) + "." + frame.getMethod().getName();
	}

	private static String top(Map<String, Integer> counts, int total, int limit) {
		return counts.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(limit)
				.map(e -> e.getKey() + " " + Math.round(e.getValue() * 1000.0 / Math.max(1, total)) / 10.0 + "%")
				.reduce((a, b) -> a + ", " + b).orElse("none");
	}
}
