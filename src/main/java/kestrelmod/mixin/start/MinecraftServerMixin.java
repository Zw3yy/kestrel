package kestrelmod.mixin.start;

import kestrelmod.Kestrel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.server.network.config.PrepareSpawnTask;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.storage.LevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
	@Shadow
	public abstract ServerLevel overworld();

	/**
	 * The first player of a new world appears near this point, and has to wait for the chunks around it.
	 * They can already be made while the rest of the server starts. The ticket runs out by itself.
	 */
	@Inject(method = "createLevels", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;setInitialSpawn(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/storage/ServerLevelData;ZZLnet/minecraft/server/level/progress/LevelLoadListener;)V", shift = At.Shift.AFTER))
	private void kestrel$startSpawnChunks(CallbackInfo ci) {
		if (!Kestrel.CONFIG.fastWorldStart) return;
		ServerLevel level = overworld();
		LevelData.RespawnData spawn = level.getLevelData().getRespawnData();
		if (spawn.dimension() != level.dimension()) return;
		BlockPos pos = spawn.pos();
		level.getChunkSource().addTicketWithRadius(TicketType.PLAYER_SPAWN, ChunkPos.containing(pos), PrepareSpawnTask.PREPARE_CHUNK_RADIUS);
	}
}
