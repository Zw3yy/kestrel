package kestrelmod.mixin.start;

import kestrelmod.start.SpawnChunks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(targets = "net.minecraft.server.network.config.PrepareSpawnTask$Ready")
abstract class PrepareSpawnTaskReadyMixin {
	@ModifyArg(method = "spawn", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;waitForEntities(Lnet/minecraft/world/level/ChunkPos;I)V"), index = 1)
	private int kestrel$neededRadius(int radius) {
		return SpawnChunks.radius(radius);
	}
}
