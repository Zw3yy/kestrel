package kestrelmod.test.logic;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import kestrelmod.Kestrel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.SharedConstants;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.minecraft.world.level.chunk.storage.SimpleRegionStorage;

/** Looks for chunks from old versions with Kestrel and without it. The answers decide where terrain is blended. */
public final class RegionScanTest {
	private static final int REGIONS = 3, SIZE = REGIONS * 32;

	@GameTest(maxTicks = 400)
	public void regionScan(GameTestHelper helper) throws Exception {
		if (System.getenv("KESTREL_TERRAIN") != null) {
			helper.succeed();
			return;
		}
		boolean before = Kestrel.CONFIG.fastChunkLoading;
		int old = 0, answers = 0, damaged = 0, waiting = 0;
		try {
			for (int seed = 0; seed < 4; seed++) {
				Path folder = Files.createTempDirectory("kestrel-regions");
				try {
					Random random = new Random(seed);
					List<ChunkPos> places = new ArrayList<>();
					try (SimpleRegionStorage storage = open(helper, folder)) {
						for (int i = 0; i < 700; i++) {
							// One region stays empty, and has no file.
							ChunkPos pos = new ChunkPos(random.nextInt(SIZE) - 32, random.nextInt(SIZE) - 32);
							if (pos.getRegionX() == 1 && pos.getRegionZ() == 1) continue;
							places.add(pos);
							storage.write(pos, chunk(random));
						}
						storage.synchronize(true).join();
					}
					// Broken data in the middle of a file.
					for (Path file : Files.list(folder).toList()) {
						byte[] bytes = Files.readAllBytes(file);
						for (int i = 0; i < 12; i++) {
							int at = 8192 + 4096 * random.nextInt(bytes.length / 4096 - 2);
							bytes[at + random.nextInt(40)] ^= (byte) (1 + random.nextInt(255));
							damaged++;
						}
						Files.write(file, bytes);
					}
					// The same chunks again, but not saved yet when the question comes.
					long late = random.nextLong();
					List<Boolean> vanilla = ask(helper, folder, places, late, false), kestrel = ask(helper, folder, places, late, true);
					waiting += 100;
					for (int i = 0; i < vanilla.size(); i++) {
						if (!vanilla.get(i).equals(kestrel.get(i))) throw helper.assertionException("chunk " + (i / SIZE - 32) + ", " + (i % SIZE - 32) + " of seed " + seed + ": vanilla " + vanilla.get(i) + ", kestrel " + kestrel.get(i));
						if (vanilla.get(i)) old++;
						answers++;
					}
				} finally {
					try (var files = Files.walk(folder)) {
						for (Path file : files.sorted(Comparator.reverseOrder()).toList()) Files.delete(file);
					}
				}
			}
		} finally {
			Kestrel.CONFIG.fastChunkLoading = before;
		}
		if (old < 500 || answers - old < 500) throw helper.assertionException("only " + old + " old chunks of " + answers);
		Kestrel.LOGGER.info("[FUZZ] {} searches for old chunks are equal, {} found one, {} bytes damaged, {} chunks not saved yet", answers, old, damaged, waiting);
		helper.succeed();
	}

	/** On its own copy of the files, because the late chunks get saved. */
	private static List<Boolean> ask(GameTestHelper helper, Path folder, List<ChunkPos> places, long seed, boolean fast) throws IOException {
		Kestrel.CONFIG.fastChunkLoading = fast;
		Path copy = Files.createDirectories(folder.resolve(fast ? "fast" : "slow"));
		for (Path file : Files.list(folder).filter(Files::isRegularFile).toList()) Files.copy(file, copy.resolve(file.getFileName()));
		List<Boolean> answers = new ArrayList<>();
		try (SimpleRegionStorage storage = open(helper, copy)) {
			Random random = new Random(seed);
			for (int i = 0; i < 100; i++) {
				ChunkPos pos = random.nextBoolean() ? places.get(random.nextInt(places.size())) : new ChunkPos(random.nextInt(SIZE) - 32, random.nextInt(SIZE) - 32);
				CompoundTag tag = chunk(random);
				storage.write(pos, () -> tag);
			}
			for (int x = -32; x < SIZE - 32; x++) for (int z = -32; z < SIZE - 32; z++) answers.add(storage.isOldChunkAround(new ChunkPos(x, z), 0));
			storage.synchronize(true).join();
		}
		return answers;
	}

	private static CompoundTag chunk(Random random) {
		CompoundTag tag = new CompoundTag();
		int current = SharedConstants.getCurrentVersion().dataVersion().version();
		switch (random.nextInt(8)) {
			case 0 -> tag.putInt("DataVersion", 5121);
			case 1 -> tag.putInt("DataVersion", 5122);
			case 2 -> tag.putInt("DataVersion", 2860);
			case 3 -> {
				tag.putInt("DataVersion", current);
				tag.put("blending_data", new CompoundTag());
			}
			case 4 -> {}
			default -> tag.putInt("DataVersion", current);
		}
		byte[] rest = new byte[random.nextInt(9000)];
		random.nextBytes(rest);
		tag.putByteArray("rest", rest);
		return tag;
	}

	private static SimpleRegionStorage open(GameTestHelper helper, Path folder) {
		return new SimpleRegionStorage(new RegionStorageInfo("test", Level.OVERWORLD, "chunk"), folder, helper.getLevel().getServer().getFixerUpper(), false, DataFixTypes.CHUNK);
	}
}
