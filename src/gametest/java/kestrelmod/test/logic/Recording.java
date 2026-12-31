package kestrelmod.test.logic;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.storage.TagValueOutput;

/** Everything that happened in one run of a scene, tick by tick. */
final class Recording {
	/** What a thing looked like after a tick: a short description, and a hash of all its saved data. */
	record Entry(String brief, int data) {
	}

	/** Slow and large, only for looking into a difference. Best together with KESTREL_SCENE. */
	private static final boolean FULL_DATA = System.getenv("KESTREL_FULL_DATA") != null;

	final List<Map<String, Entry>> ticks = new ArrayList<>();
	private final int[] blocks = new int[9 * 42 * 256];
	long nanos;
	int blockChanges;

	private final Set<Integer> seen = new HashSet<>();
	private final Map<String, Integer> lastData = new HashMap<>();
	private final Map<String, String> lastText = new HashMap<>();

	void capture(ServerLevel level, BlockPos origin) {
		Map<String, Entry> tick = new HashMap<>();
		for (Entity entity : level.getAllEntities()) {
			if (!Parity.inScene(origin, entity.position())) continue;
			TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
			entity.saveWithoutId(output);
			if (seen.add(entity.getId())) activity.merge("entity " + entity.getType().toShortString(), 1, Integer::sum);
			String brief = entity.getType().toShortString() + " at " + entity.position() + " moving " + entity.getDeltaMovement() + " facing " + entity.getYRot();
			CompoundTag data = output.buildResult();
			sortAttributes(data);
			if (FULL_DATA) brief += " " + data;
			tick.put("entity " + entity.getId(), new Entry(brief, data.hashCode()));
		}

		for (int chunkX = 0; chunkX < Scene.SIZE; chunkX += 16) {
			for (int chunkZ = 0; chunkZ < Scene.SIZE; chunkZ += 16) captureChunk(level, origin, chunkX, chunkZ, tick);
		}
		List<Long> active = Parity.activeChunks(level);
		tick.put("active chunks", new Entry(active.size() + " chunks", active.hashCode()));
		tick.put("level random", new Entry("", Parity.peekRandom(level)));
		ticks.add(tick);
	}

	/** Saved in the order of a map of objects, which changes with every launch and means nothing. */
	private static void sortAttributes(CompoundTag entity) {
		if (entity.get("attributes") instanceof ListTag attributes) {
			ListTag sorted = new ListTag();
			attributes.stream().sorted(Comparator.comparing(Tag::toString)).forEach(sorted::add);
			entity.put("attributes", sorted);
		}
		if (entity.get("Passengers") instanceof ListTag passengers) {
			for (Tag passenger : passengers) if (passenger instanceof CompoundTag tag) sortAttributes(tag);
		}
	}

	private void captureChunk(ServerLevel level, BlockPos origin, int chunkX, int chunkZ, Map<String, Entry> tick) {
		LevelChunk chunk = level.getChunkAt(origin.offset(chunkX, 0, chunkZ));
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int y = -2; y < 40; y++) {
			int index = (chunkZ / 16 * 3 + chunkX / 16) * 42 * 256 + (y + 2) * 256;
			LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(origin.getY() + y));
			boolean air = section.hasOnlyAir();
			for (int i = 0; i < 256; i++, index++) {
				int x = i & 15, z = i >> 4;
				BlockState state = air ? null : section.getBlockState(x, origin.getY() + y & 15, z);
				int id = air ? 0 : Block.getId(state);
				if (blocks[index] == id) continue;
				blocks[index] = id;
				tick.put("block " + (chunkX + x) + "," + y + "," + (chunkZ + z), new Entry("became " + (air ? "air" : state), id));
				if (!ticks.isEmpty()) {
					blockChanges++;
					if (!air) activity.merge("block " + BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath(), 1, Integer::sum);
				}
			}
		}

		for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
			pos.set(blockEntity.getBlockPos());
			String name = "contents " + (pos.getX() - origin.getX()) + "," + (pos.getY() - origin.getY()) + "," + (pos.getZ() - origin.getZ());
			CompoundTag data = blockEntity.saveWithoutMetadata(level.registryAccess());
			int hash = data.hashCode();
			// Text is slow, so only make it for what changed.
			Integer before = lastData.put(name, hash);
			if (before == null || before != hash) {
				if (before != null) activity.merge("contents " + BuiltInRegistries.BLOCK.getKey(blockEntity.getBlockState().getBlock()).getPath(), 1, Integer::sum);
				String text = data.toString();
				lastText.put(name, text.length() > 300 ? text.substring(0, 300) : text);
			}
			tick.put(name, new Entry(lastText.get(name), hash));
		}
	}

	private final Map<String, Integer> activity = new TreeMap<>();

	/** What was seen changing after the start, to notice scenes in which nothing happens. */
	String coverage() {
		return activity.toString();
	}

	boolean happened(String thing) {
		return activity.containsKey(thing);
	}

	/** One line per thing and tick, to find out where two launches went apart. */
	void write(Path file) {
		try {
			Files.createDirectories(file.getParent());
			try (BufferedWriter writer = Files.newBufferedWriter(file)) {
				for (int tick = 0; tick < ticks.size(); tick++) {
					for (Map.Entry<String, Entry> entry : new TreeMap<>(ticks.get(tick)).entrySet()) {
						writer.write(tick + " " + entry.getKey() + " " + entry.getValue() + "\n");
					}
				}
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** Null if equal, otherwise the first tick that differs and what differed. */
	String firstDifference(Recording other) {
		for (int tick = 0; tick < Math.min(ticks.size(), other.ticks.size()); tick++) {
			Map<String, Entry> a = ticks.get(tick), b = other.ticks.get(tick);
			if (a.equals(b)) continue;
			TreeMap<String, Entry> names = new TreeMap<>(a);
			names.putAll(b);
			StringBuilder text = new StringBuilder("tick " + tick + ":");
			int shown = 0, total = 0;
			for (String name : names.keySet()) {
				if (java.util.Objects.equals(a.get(name), b.get(name))) continue;
				total++;
				if (shown++ < 4) text.append("\n    ").append(name).append("\n      ").append(a.get(name)).append("\n      ").append(b.get(name));
			}
			return text.append("\n    ").append(total).append(" differences in this tick").toString();
		}
		return ticks.size() == other.ticks.size() ? null : "different length";
	}

	/** Same value in every process, as long as the scene plays out the same. */
	String fingerprint() {
		long hash = 1;
		for (Map<String, Entry> tick : ticks) {
			for (Map.Entry<String, Entry> entry : new TreeMap<>(tick).entrySet()) {
				hash = hash * 1099511628211L + entry.getKey().hashCode();
				hash = hash * 1099511628211L + entry.getValue().brief().hashCode();
				// Block ids and saved data are stable for the same game version.
				hash = hash * 1099511628211L + entry.getValue().data();
			}
		}
		return Long.toHexString(hash);
	}
}
