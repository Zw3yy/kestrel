package kestrelmod.test.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import kestrelmod.test.terrain.TerrainStats;
import net.minecraft.server.level.ThrottlingChunkTaskDispatcher;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lets the flight test try other limits. */
@Mixin(ThrottlingChunkTaskDispatcher.class)
abstract class ThrottlingMixin {
	@ModifyExpressionValue(method = "popTasks", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lnet/minecraft/server/level/ThrottlingChunkTaskDispatcher;maxChunksInExecution:I"))
	private int limit(int vanilla) {
		return TerrainStats.ticketLimit > 0 ? TerrainStats.ticketLimit : vanilla;
	}
}
