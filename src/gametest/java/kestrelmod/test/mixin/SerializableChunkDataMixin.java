package kestrelmod.test.mixin;

import kestrelmod.test.terrain.TerrainStats;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SerializableChunkData.class)
abstract class SerializableChunkDataMixin {
	@Inject(method = "read", at = @At("HEAD"))
	private void count(CallbackInfoReturnable<ProtoChunk> cir) {
		TerrainStats.CHUNKS_READ.increment();
	}
}
