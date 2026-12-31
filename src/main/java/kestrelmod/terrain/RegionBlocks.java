package kestrelmod.terrain;

import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.ProtoChunk;

/**
 * The chunks that a world generation step may read without a warning. Vanilla checks distances, statuses and
 * the world height again for every block. Never changes after it was made, because several threads can read it.
 */
public final class RegionBlocks {
	private final int minX, minZ, size, minY, height;
	private final LevelChunkSection[][] sections;

	public RegionBlocks(int centerX, int centerZ, int radius, int minY, int height, ChunkGetter chunks) {
		this.minX = centerX - radius;
		this.minZ = centerZ - radius;
		this.size = 2 * radius + 1;
		this.minY = minY;
		this.height = height;
		this.sections = new LevelChunkSection[size * size][];
		for (int x = 0; x < size; x++) {
			for (int z = 0; z < size; z++) {
				ChunkAccess chunk = chunks.get(minX + x, minZ + z);
				// Other kinds can have their own rules, for example finished chunks.
				if (chunk != null && chunk.getClass() == ProtoChunk.class && chunk.getMinY() == minY && chunk.getHeight() == height) {
					sections[x * size + z] = chunk.getSections();
				}
			}
		}
	}

	/** Null if vanilla has to answer. */
	public LevelChunkSection section(int x, int y, int z) {
		int chunkX = (x >> 4) - minX, chunkZ = (z >> 4) - minZ, above = y - minY;
		if (chunkX < 0 || chunkX >= size || chunkZ < 0 || chunkZ >= size || above < 0 || above >= height) return null;
		LevelChunkSection[] column = sections[chunkX * size + chunkZ];
		return column == null ? null : column[above >> 4];
	}

	public interface ChunkGetter {
		/** Null if the chunk may not be used. */
		ChunkAccess get(int x, int z);
	}
}
