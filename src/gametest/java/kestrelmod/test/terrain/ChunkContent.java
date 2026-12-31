package kestrelmod.test.terrain;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;

/** Everything that world generation decides about a chunk, except its first animals. */
record ChunkContent(String where, BlockState[] blocks, List<String> details) {
	static ChunkContent of(ServerLevel level, LevelChunk chunk) {
		LevelChunkSection[] sections = chunk.getSections();
		BlockState[] blocks = new BlockState[sections.length * 4096];
		List<String> details = new ArrayList<>();
		for (int s = 0; s < sections.length; s++) {
			for (int i = 0; i < 4096; i++) blocks[s * 4096 + i] = sections[s].getBlockState(i & 15, i >> 8, i >> 4 & 15);
			for (int i = 0; i < 64; i++) details.add("biome " + s + "/" + i + " " + chunk.getBiome(chunk.getPos().getMinBlockX() + (i & 3) * 4, chunk.getMinY() + s * 16 + (i >> 4) * 4, chunk.getPos().getMinBlockZ() + (i >> 2 & 3) * 4).getRegisteredName());
		}
		for (Heightmap.Types type : List.of(Heightmap.Types.WORLD_SURFACE, Heightmap.Types.OCEAN_FLOOR, Heightmap.Types.MOTION_BLOCKING)) {
			for (int i = 0; i < 256; i++) details.add("height " + type + " " + i + " " + chunk.getHeight(type, i & 15, i >> 4));
		}
		// Blocks that are updated once the chunk is used, such as water that has to flow.
		var updates = chunk.getPostProcessing();
		for (int i = 0; i < updates.length; i++) if (updates[i] != null) details.add("updates " + i + " " + updates[i]);
		new TreeMap<BlockPos, Object>(chunk.getBlockEntities()).keySet()
				.forEach(pos -> details.add("block entity " + pos.toShortString() + " " + chunk.getBlockEntity(pos).saveWithFullMetadata(level.registryAccess())));
		new TreeMap<>(chunk.getAllStarts().entrySet().stream().collect(java.util.stream.Collectors.toMap(e -> String.valueOf(level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getKey(e.getKey())), e -> e.getValue().getPieces().size() + " pieces in " + e.getValue().getBoundingBox())))
				.forEach((name, start) -> details.add("structure " + name + " " + start));
		return new ChunkContent(chunk.getPos().toString(), blocks, details);
	}

	/** Null if there is none. */
	String firstDifference(ChunkContent other) {
		for (int i = 0; i < blocks.length; i++) {
			if (blocks[i] != other.blocks[i]) return "chunk " + where + " block " + i % 4096 + " of section " + i / 4096 + ": " + blocks[i] + " and " + other.blocks[i];
		}
		for (int i = 0; i < Math.max(details.size(), other.details.size()); i++) {
			String mine = i < details.size() ? details.get(i) : "nothing", theirs = i < other.details.size() ? other.details.get(i) : "nothing";
			if (!mine.equals(theirs)) return "chunk " + where + ": " + mine + " and " + theirs;
		}
		return null;
	}

	void addTo(Set<String> kinds) {
		for (BlockState state : blocks) kinds.add(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
	}
}
