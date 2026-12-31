package kestrelmod.client.mixin.hud;

import kestrelmod.client.hud.GlyphState;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
abstract class GuiRendererMixin {
	/** Do not carry the lightmap or other textures over to a frame where they may have been replaced. */
	@Inject(method = "render", at = @At("HEAD"))
	private void kestrel$newFrame(CallbackInfo ci) {
		GlyphState.clear();
	}
}
