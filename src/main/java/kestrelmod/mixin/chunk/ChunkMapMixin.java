package kestrelmod.mixin.chunk;

import kestrelmod.Kestrel;
import kestrelmod.chunk.RegionScan;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkMap.class)
abstract class ChunkMapMixin {
	/** This chunk will be generated soon, which needs the answer. Vanilla only starts then, and everything waits. */
	@Inject(method = "createEmptyChunk", at = @At("HEAD"))
	private void kestrel$prepareRegion(ChunkPos pos, CallbackInfoReturnable<ChunkAccess> cir) {
		if (Kestrel.CONFIG.fastChunkLoading) ((RegionScan) ((SimpleRegionStorageAccessor) this).kestrel$worker()).kestrel$prepareRegion(pos);
	}
}
