package kestrelmod.client.mixin.hud;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import kestrelmod.Kestrel;
import kestrelmod.client.hud.TextCache;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.debug.DebugGroupContents;
import net.minecraft.network.chat.FormattedText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(DebugGroupContents.class)
abstract class DebugGroupContentsMixin {
	/** F3 texts are not changed after they are built, so they can be looked up by identity. */
	@WrapOperation(method = "extract", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;width(Lnet/minecraft/network/chat/FormattedText;)I"))
	private int kestrel$reuseWidth(Font font, FormattedText text, Operation<Integer> original) {
		return Kestrel.CONFIG.fastHud ? TextCache.width(font, text, () -> original.call(font, text)) : original.call(font, text);
	}
}
