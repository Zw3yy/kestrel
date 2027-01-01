package kestrelmod.mixin.chunk;

import java.io.IOException;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.storage.RegionFile;
import net.minecraft.world.level.chunk.storage.RegionFileStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(RegionFileStorage.class)
public interface RegionFileStorageAccessor {
	/** Null if there is no such file and it should not be created. */
	@Invoker("getRegionFile")
	RegionFile kestrel$regionFile(ChunkPos pos, boolean create) throws IOException;
}
