package kestrelmod.test.logic;

import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import kestrelmod.Kestrel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneTorchBlock;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.pathfinder.PathTypeCache;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.Vec3;

/**
 * Plays scenes several times from exactly the same start and compares every tick. Game logic
 * optimizations must not change anything, so any difference is a bug.
 */
public final class Parity {
	private static final BlockPos ORIGIN = new BlockPos(1024, 100, 1024);
	private static final long START_TIME = 1_000_000;
	private static final int FIRST_ENTITY_ID = 10_000_000;

	private enum Mode {
		/** Every Kestrel feature that may not change behaviour. */
		KESTREL,
		VANILLA,
		/** Proves the scene is repeatable at all. */
		VANILLA_AGAIN,
		/** Proves the comparison notices a tiny change. */
		SABOTAGED
	}

	@GameTest(maxTicks = 2000)
	public void gameLogicIsUnchanged(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		List<String> problems = new ArrayList<>(), coverage = new ArrayList<>();
		// The test structure is somewhere else on every launch. Its chunks would use up random numbers.
		List<Long> forced = new ArrayList<>(level.getForceLoadedChunks());
		forced.forEach(chunk -> level.setChunkForced(ChunkPos.getX(chunk), ChunkPos.getZ(chunk), false));

		String only = System.getenv("KESTREL_SCENE");
		if ("logic-profile".equals(System.getenv("KESTREL_BENCH"))) {
			for (Scene scene : Scene.all()) {
				if (only != null && !List.of(only.split(",")).contains(scene.name())) continue;
				play(level, scene, Mode.KESTREL); // Warm up.
				LogicProfile.run(scene.name(), () -> play(level, scene, Mode.KESTREL).nanos / scene.ticks() / 1000);
			}
			helper.succeed();
			return;
		}

		if ("logic".equals(System.getenv("KESTREL_BENCH"))) {
			LogicBenchmark.run(only, (scene, kestrel) -> play(level, scene, kestrel ? Mode.KESTREL : Mode.VANILLA).nanos / 1000.0 / scene.ticks());
			helper.succeed();
			return;
		}

		for (Scene scene : Scene.all()) {
			if (only != null && !List.of(only.split(",")).contains(scene.name())) continue;
			Recording vanilla;
			try {
				vanilla = play(level, scene, Mode.VANILLA);
			} catch (SceneError e) {
				problems.add(e.getMessage());
				continue;
			}
			for (String thing : scene.mustHappen()) {
				if (!vanilla.happened(thing)) problems.add(scene.name() + ": never happened: " + thing);
			}
			vanilla.write(Path.of("logic", scene.name() + ".txt"));
			coverage.add(scene.name() + ": " + vanilla.coverage());
			String repeat = vanilla.firstDifference(play(level, scene, Mode.VANILLA_AGAIN));
			Recording kestrel = play(level, scene, Mode.KESTREL);
			String changed = vanilla.firstDifference(kestrel);
			String sabotaged = vanilla.firstDifference(play(level, scene, Mode.SABOTAGED));

			if (repeat != null) problems.add(scene.name() + " is not repeatable in vanilla, " + repeat);
			else if (changed != null) problems.add(scene.name() + " plays out differently with Kestrel, " + changed);
			if (sabotaged == null) problems.add(scene.name() + ": the comparison missed the sabotage");

			Kestrel.LOGGER.info("[LOGIC] {}: {} ticks, {} things tracked, {} block changes, fingerprint {}, {}",
					scene.name(), scene.ticks(), vanilla.ticks.getLast().size(), vanilla.blockChanges, vanilla.fingerprint(),
					repeat != null ? "NOT REPEATABLE" : changed != null ? "DIFFERENT" : "identical");
		}

		forced.forEach(chunk -> level.setChunkForced(ChunkPos.getX(chunk), ChunkPos.getZ(chunk), true));
		for (String line : coverage) Kestrel.LOGGER.info("[COVERAGE] {}", line);
		for (String problem : problems) Kestrel.LOGGER.error("[LOGIC] {}", problem);
		if (!problems.isEmpty()) throw new AssertionError(problems.size() + " game logic problems, see the log");
		helper.succeed();
	}

	/** Its own method, so that the profiler can tell the game's work from the test's. */
	private static void timedTick(ServerLevel level) {
		level.tick(() -> true);
	}

	private static final class SceneError extends RuntimeException {
		SceneError(String message) {
			super(message);
		}
	}

	private static Recording play(ServerLevel level, Scene scene, Mode mode) {
		boolean mergeXpOrbs = Kestrel.CONFIG.mergeXpOrbs;
		Kestrel.CONFIG.mergeXpOrbs = false; // Changes behaviour on purpose.
		boolean fastCollisions = Kestrel.CONFIG.fastCollisions;
		boolean fastRedstone = Kestrel.CONFIG.fastRedstone;
		boolean fastExplosions = Kestrel.CONFIG.fastExplosions;
		boolean fastMobAi = Kestrel.CONFIG.fastMobAi;
		Kestrel.CONFIG.fastCollisions = Kestrel.CONFIG.fastRedstone = Kestrel.CONFIG.fastExplosions = Kestrel.CONFIG.fastMobAi = mode == Mode.KESTREL;
		// Benchmarks one feature on its own, with all others on in both cases.
		if ("fastMobAi".equals(System.getenv("KESTREL_BENCH_ONLY"))) Kestrel.CONFIG.fastCollisions = Kestrel.CONFIG.fastRedstone = Kestrel.CONFIG.fastExplosions = true;
		FixedSeeds.start(scene.name().hashCode());
		try {
			reset(level);
			CommandSourceStack source = level.getServer().createCommandSourceStack().withLevel(level)
					.withPosition(Vec3.atLowerCornerOf(ORIGIN));
			List<String> failed = scene.commands().stream().map(command -> run(source, command)).filter(Objects::nonNull).toList();
			if (!failed.isEmpty()) throw new SceneError(scene.name() + " commands failed:\n    " + String.join("\n    ", failed));
			finishLighting(level);

			Recording recording = new Recording();
			recording.capture(level, ORIGIN);
			for (int tick = 0; tick < scene.ticks(); tick++) {
				if (mode == Mode.SABOTAGED && tick == scene.ticks() / 2) sabotage(level, scene);
				long start = System.nanoTime();
				timedTick(level);
				recording.nanos += System.nanoTime() - start;
				finishLighting(level);
				recording.capture(level, ORIGIN);
			}
			return recording;
		} finally {
			clear(level);
			FixedSeeds.stop();
			Kestrel.CONFIG.mergeXpOrbs = mergeXpOrbs;
			Kestrel.CONFIG.fastCollisions = fastCollisions;
			Kestrel.CONFIG.fastRedstone = fastRedstone;
			Kestrel.CONFIG.fastExplosions = fastExplosions;
			Kestrel.CONFIG.fastMobAi = fastMobAi;
		}
	}

	/** The smallest mistake an optimization could make in this kind of scene. */
	private static void sabotage(ServerLevel level, Scene scene) {
		for (BlockPos pos : BlockPos.betweenClosed(ORIGIN, ORIGIN.offset(Scene.SIZE - 1, 4, Scene.SIZE - 1))) {
			BlockState state = level.getBlockState(pos);
			if (scene.name().equals("hoppers") && level.getBlockEntity(pos) instanceof HopperBlockEntity hopper) {
				set(HopperBlockEntity.class, hopper, "cooldownTime", (int) get(HopperBlockEntity.class, hopper, "cooldownTime") + 1);
				return;
			}
			if ((scene.name().equals("redstone") || scene.name().equals("wires")) && state.is(Blocks.REDSTONE_WIRE) && state.getValue(RedstoneWireBlock.POWER) > 1) {
				level.setBlock(pos, state.setValue(RedstoneWireBlock.POWER, state.getValue(RedstoneWireBlock.POWER) - 1), Block.UPDATE_CLIENTS);
				return;
			}
		}
		for (Entity entity : level.getAllEntities()) {
			if (inScene(ORIGIN, entity.position())) {
				entity.setPos(entity.position().add(1e-9, 0, 0));
				return;
			}
		}
		level.getRandom().nextInt(); // Nothing else to disturb. Random ticks and explosions use this.
	}

	private static void reset(ServerLevel level) {
		for (int x = 0; x < 3; x++) {
			for (int z = 0; z < 3; z++) level.setChunkForced((ORIGIN.getX() >> 4) + x, (ORIGIN.getZ() >> 4) + z, true);
		}
		clear(level);

		GameRules rules = level.getGameRules();
		rules.set(GameRules.SPAWN_MOBS, false, level.getServer());
		rules.set(GameRules.ADVANCE_TIME, false, level.getServer());
		rules.set(GameRules.ADVANCE_WEATHER, false, level.getServer());
		rules.set(GameRules.RANDOM_TICK_SPEED, 3, level.getServer());
		String time = run(level.getServer().createCommandSourceStack().withLevel(level), "time set 18000");
		if (time != null && !time.contains("already")) throw new AssertionError(time);
		// Settles whatever the last scene left behind, and waits until every chunk is fully active.
		// Chunks outside the scene matter too, because they all draw from the level's random numbers.
		int waited = 0, stable = 0;
		List<Long> active = List.of();
		while (stable < 20 || !chunksActive(level)) {
			level.tick(() -> true);
			finishLighting(level);
			List<Long> now = activeChunks(level);
			stable = now.equals(active) ? stable + 1 : 0;
			active = now;
			if (++waited > 2000) throw new SceneError("chunks did not become active");
		}
		clear(level);
		for (int x = 0; x < 3; x++) {
			// Occupied time raises the local difficulty.
			for (int z = 0; z < 3; z++) level.getChunk((ORIGIN.getX() >> 4) + x, (ORIGIN.getZ() >> 4) + z).setInhabitedTime(0);
		}

		((ServerLevelData) level.getLevelData()).setGameTime(START_TIME);
		level.getRandom().setSeed(42);
		// Beds and workstations that vanilla still remembers although the blocks are gone, and how mobs could walk before.
		PoiManager poi = level.getPoiManager();
		List<BlockPos> left = poi.getInSquare(type -> true, ORIGIN.offset(24, 0, 24), 64, PoiManager.Occupancy.ANY).map(PoiRecord::getPos).toList();
		left.forEach(poi::remove);
		// Vanilla can still report a village nearby after its last bed is gone.
		SectionPos center = SectionPos.of(ORIGIN.offset(24, 1, 24));
		poi.sectionsToVillage(center);
		Object distances = get(PoiManager.class, poi, "distanceTracker");
		((Map<?, ?>) get(distances.getClass(), distances, "levels")).clear();
		if (level.sectionsToVillage(center) != 7) throw new AssertionError("still close to a village");
		Arrays.fill((Object[]) get(PathTypeCache.class, level.getPathTypeCache(), "pathTypes"), null);
		((Map<?, ?>) get(RedstoneTorchBlock.class, null, "RECENT_TOGGLES")).clear(); // Or torches burn out earlier on the next run.
		// Each loot table continues its own random sequence. Start them over, independent of the world seed.
		level.getServer().getRandomSequences().setSeedDefaults(42, false, true);
		level.getServer().getRandomSequences().clear();
		set(Level.class, level, "randValue", 42);
		((AtomicInteger) get(ServerLevel.class, null, "ENTITY_COUNTER")).set(FIRST_ENTITY_ID);

		BlockPos.betweenClosed(ORIGIN, ORIGIN.offset(Scene.SIZE - 1, 0, Scene.SIZE - 1))
				.forEach(pos -> {
					level.setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
					level.setBlock(pos.below(), Blocks.BEDROCK.defaultBlockState(), Block.UPDATE_CLIENTS);
				});
		// Nothing may leave the scene, or it would still be there on the next run.
		for (int i = 0; i < Scene.SIZE; i++) {
			for (int y = 0; y < 30; y++) {
				for (BlockPos pos : List.of(new BlockPos(i, y, 0), new BlockPos(i, y, Scene.SIZE - 1), new BlockPos(0, y, i), new BlockPos(Scene.SIZE - 1, y, i))) {
					level.setBlock(ORIGIN.offset(pos), Blocks.BARRIER.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		}
	}

	/** In ticking order. */
	static List<Long> activeChunks(ServerLevel level) {
		List<Long> chunks = new ArrayList<>();
		level.getChunkSource().chunkMap.forEachBlockTickingChunk(chunk -> chunks.add(chunk.getPos().pack()));
		return chunks;
	}

	private static boolean chunksActive(ServerLevel level) {
		for (int x = 0; x < 3; x++) {
			for (int z = 0; z < 3; z++) {
				BlockPos pos = ORIGIN.offset(x * 16, 0, z * 16);
				if (!level.isPositionEntityTicking(pos) || level.getChunkAt(pos).getFullStatus() != FullChunkStatus.ENTITY_TICKING) return false;
			}
		}
		return true;
	}

	private static void clear(ServerLevel level) {
		// Twice, because removing blocks and entities can drop items.
		for (int round = 0; round < 2; round++) {
			BlockPos.betweenClosed(ORIGIN.offset(0, -2, 0), ORIGIN.offset(Scene.SIZE - 1, 40, Scene.SIZE - 1)).forEach(pos -> {
				if (!level.getBlockState(pos).isAir()) level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
			});
			List<Entity> entities = new ArrayList<>();
			level.getAllEntities().forEach(entities::add);
			for (Entity entity : entities) if (inScene(ORIGIN, entity.position())) entity.discard();
		}
		BoundingBox area = BoundingBox.fromCorners(ORIGIN.offset(-16, -120, -16), ORIGIN.offset(Scene.SIZE + 16, 120, Scene.SIZE + 16));
		level.getBlockTicks().clearArea(area);
		level.getFluidTicks().clearArea(area);
	}

	static boolean inScene(BlockPos origin, Vec3 pos) {
		return Math.abs(pos.x - origin.getX() - Scene.SIZE / 2.0) < Scene.SIZE && Math.abs(pos.z - origin.getZ() - Scene.SIZE / 2.0) < Scene.SIZE;
	}

	/** Lighting runs on its own thread, and mobs and plants depend on it. */
	private static void finishLighting(ServerLevel level) {
		var engine = level.getChunkSource().getLightEngine();
		List<CompletableFuture<?>> pending = new ArrayList<>();
		for (int x = 0; x < 3; x++) {
			for (int z = 0; z < 3; z++) pending.add(engine.waitForPendingTasks((ORIGIN.getX() >> 4) + x, (ORIGIN.getZ() >> 4) + z));
		}
		engine.tryScheduleUpdate();
		CompletableFuture<Void> all = CompletableFuture.allOf(pending.toArray(CompletableFuture[]::new));
		level.getServer().managedBlock(all::isDone);
	}

	private static String run(CommandSourceStack source, String command) {
		int[] successes = {0};
		StringBuilder message = new StringBuilder();
		CommandSource listener = new CommandSource() {
			@Override
			public void sendSystemMessage(Component text) {
				message.append(text.getString()).append(' ');
			}

			@Override
			public boolean acceptsSuccess() {
				return false;
			}

			@Override
			public boolean acceptsFailure() {
				return true;
			}

			@Override
			public boolean shouldInformAdmins() {
				return false;
			}
		};
		source.getServer().getCommands().performPrefixedCommand(source.withSource(listener).withCallback((success, result) -> {
			if (success) successes[0]++;
		}), command);
		return successes[0] > 0 ? null : command + " -> " + message;
	}

	/** The next number the level would produce, without using it up. */
	static int peekRandom(ServerLevel level) {
		RandomSource random = level.getRandom();
		Object seed = get(random.getClass(), random, "seed");
		return seed.toString().hashCode();
	}

	private static Object get(Class<?> type, Object target, String name) {
		try {
			Field field = type.getDeclaredField(name);
			field.setAccessible(true);
			return field.get(target);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static void set(Class<?> type, Object target, String name, Object value) {
		try {
			Field field = type.getDeclaredField(name);
			field.setAccessible(true);
			field.set(target, value);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}
}
