package kestrelmod.mixin.start;

import kestrelmod.start.SpawnChunks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(targets = "net.minecraft.server.network.config.PrepareSpawnTask$Preparing")
abstract class PrepareSpawnTaskPreparingMixin {
	@ModifyArg(method = "lambda$tick$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerChunkCache;addTicketAndLoadWithRadius(Lnet/minecraft/server/level/TicketType;Lnet/minecraft/world/level/ChunkPos;I)Ljava/util/concurrent/CompletableFuture;"), index = 2)
	private int kestrel$neededRadius(int radius) {
		return SpawnChunks.radius(radius);
	}
}
