package kestrelmod.client.mixin.hud;

import kestrelmod.Kestrel;
import kestrelmod.client.hud.BoundsList;
import kestrelmod.client.hud.LayerBounds;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.renderer.state.gui.GuiRenderState$Node")
abstract class GuiLayerMixin implements LayerBounds {
	@Unique
	private final BoundsList kestrel$bounds = new BoundsList();

	@Override
	public BoundsList kestrel$bounds() {
		return kestrel$bounds;
	}

	@Inject(method = "addItem", at = @At("HEAD"))
	private void kestrel$item(GuiItemRenderState state, CallbackInfo ci) {
		if (Kestrel.CONFIG.fastHud) kestrel$bounds.add(state.bounds());
	}

	@Inject(method = "addText", at = @At("HEAD"))
	private void kestrel$text(GuiTextRenderState state, CallbackInfo ci) {
		if (Kestrel.CONFIG.fastHud) kestrel$bounds.add(state.bounds());
	}

	@Inject(method = "addPicturesInPictureState", at = @At("HEAD"))
	private void kestrel$picture(PictureInPictureRenderState state, CallbackInfo ci) {
		if (Kestrel.CONFIG.fastHud) kestrel$bounds.add(state.bounds());
	}

	@Inject(method = "addGuiElement", at = @At("HEAD"))
	private void kestrel$element(GuiElementRenderState state, CallbackInfo ci) {
		if (Kestrel.CONFIG.fastHud) kestrel$bounds.add(state.bounds());
	}
}
