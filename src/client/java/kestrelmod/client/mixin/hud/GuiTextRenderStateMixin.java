package kestrelmod.client.mixin.hud;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import kestrelmod.Kestrel;
import kestrelmod.client.hud.TextCache;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GuiTextRenderState.class)
abstract class GuiTextRenderStateMixin {
	@WrapOperation(method = "ensurePrepared", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/Font;prepareText(Lnet/minecraft/util/FormattedCharSequence;FFIZZI)Lnet/minecraft/client/gui/Font$PreparedText;"))
	private Font.PreparedText kestrel$reuseLayout(Font font, FormattedCharSequence text, float x, float y, int color, boolean shadow,
			boolean includeEmpty, int background, Operation<Font.PreparedText> original) {
		if (!Kestrel.CONFIG.fastHud) return original.call(font, text, x, y, color, shadow, includeEmpty, background);
		return TextCache.prepare(new TextCache.Key(font, text, x, y, color, shadow, includeEmpty, background),
				() -> original.call(font, text, x, y, color, shadow, includeEmpty, background));
	}
}
