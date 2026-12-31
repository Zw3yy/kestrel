package kestrelmod.test.mixin;

import kestrelmod.test.HudTimer;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class GuiTimerMixin {
	@Inject(method = "extractRenderState", at = @At("HEAD"))
	private void start(CallbackInfo ci) {
		HudTimer.extractStarts();
	}

	@Inject(method = "extractRenderState", at = @At("RETURN"))
	private void end(CallbackInfo ci) {
		HudTimer.extractEnds();
	}
}
