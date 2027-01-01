package kestrelmod.test.mixin;

import kestrelmod.test.start.StartTimes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.client.multiplayer.LevelLoadTracker$WaitingForPlayerChunk")
abstract class WaitingForPlayerChunkMixin {
	@Inject(method = "isReady", at = @At("RETURN"))
	private void ready(CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ()) StartTimes.reached("own chunk drawn");
	}
}
