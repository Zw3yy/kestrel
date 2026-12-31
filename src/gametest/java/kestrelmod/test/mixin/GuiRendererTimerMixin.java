package kestrelmod.test.mixin;

import kestrelmod.test.HudTimer;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
abstract class GuiRendererTimerMixin {
	@Inject(method = "render", at = @At("HEAD"))
	private void start(CallbackInfo ci) {
		HudTimer.renderStarts();
	}

	@Inject(method = "render", at = @At("RETURN"))
	private void end(CallbackInfo ci) {
		HudTimer.renderEnds();
	}
}
