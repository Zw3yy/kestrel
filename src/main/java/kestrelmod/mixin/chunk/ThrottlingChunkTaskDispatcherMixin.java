package kestrelmod.mixin.chunk;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import kestrelmod.Kestrel;
import net.minecraft.server.level.ThrottlingChunkTaskDispatcher;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Vanilla lets only 4 chunks at a time be on their way to the players of a dimension, and each has to wait for all of
 * its neighbours. Most processor threads have nothing to do then. More than 16 did not make a difference.
 */
@Mixin(ThrottlingChunkTaskDispatcher.class)
abstract class ThrottlingChunkTaskDispatcherMixin {
	@Unique
	private static final int KESTREL_LIMIT = Math.clamp(Runtime.getRuntime().availableProcessors() * 4L / 3, 4, 16);

	@ModifyExpressionValue(method = "popTasks", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lnet/minecraft/server/level/ThrottlingChunkTaskDispatcher;maxChunksInExecution:I"))
	private int kestrel$more(int vanilla) {
		return Kestrel.CONFIG.fastChunkLoading ? Math.max(vanilla, KESTREL_LIMIT) : vanilla;
	}
}
