package kestrelmod.test.mixin;

import kestrelmod.test.start.StartTimes;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.server.level.progress.LevelLoadListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLoadTracker.class)
abstract class LevelLoadTrackerMixin {
	@Inject(method = "start", at = @At("HEAD"))
	private void started(LevelLoadListener.Stage stage, int chunks, CallbackInfo ci) {
		StartTimes.reached(stage + " starts");
	}

	@Inject(method = "finish", at = @At("HEAD"))
	private void finished(LevelLoadListener.Stage stage, CallbackInfo ci) {
		StartTimes.reached(stage + " done");
	}

	@Inject(method = "startClientLoad", at = @At("HEAD"))
	private void joined(CallbackInfo ci) {
		StartTimes.reached("client joined");
	}

	@Inject(method = "loadingPacketsReceived", at = @At("HEAD"))
	private void chunksComing(CallbackInfo ci) {
		StartTimes.reached("chunks announced");
	}
}
