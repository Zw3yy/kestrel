package kestrelmod.test.mixin;

import kestrelmod.test.start.StartTimes;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class MinecraftStartMixin {
	@Inject(method = "doWorldLoad", at = @At("HEAD"))
	private void dataReady(CallbackInfo ci) {
		StartTimes.reached("data packs loaded");
	}

	@Inject(method = "doWorldLoad", at = @At("RETURN"))
	private void serverReady(CallbackInfo ci) {
		StartTimes.reached("server ready, logging in");
	}
}
