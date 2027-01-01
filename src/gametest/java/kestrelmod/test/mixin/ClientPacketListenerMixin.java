package kestrelmod.test.mixin;

import kestrelmod.test.start.StartTimes;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
	@Inject(method = "notifyPlayerLoaded", at = @At("HEAD"))
	private void playing(CallbackInfo ci) {
		StartTimes.reached("playing");
	}

	@Inject(method = "handleLevelChunkWithLight", at = @At("TAIL"))
	private void chunkArrived(CallbackInfo ci) {
		StartTimes.reached("first chunk arrived");
	}
}
