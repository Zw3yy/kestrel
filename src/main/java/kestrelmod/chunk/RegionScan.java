package kestrelmod.chunk;

import net.minecraft.world.level.ChunkPos;

/** Implemented by the workers that read and write region files. */
public interface RegionScan {
	/** Starts to look for chunks from before Minecraft 1.18 in this region, because terrain next to it will ask for them. */
	void kestrel$prepareRegion(ChunkPos pos);
}
