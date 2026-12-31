package kestrelmod.client.mixin.hud;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import kestrelmod.Kestrel;
import kestrelmod.client.hud.TextCache;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GuiGraphicsExtractor.class)
abstract class GuiGraphicsExtractorMixin {
	@WrapOperation(method = "text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)V", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/locale/Language;getVisualOrder(Lnet/minecraft/network/chat/FormattedText;)Lnet/minecraft/util/FormattedCharSequence;"))
	private FormattedCharSequence kestrel$reuseSequence(Language language, FormattedText text, Operation<FormattedCharSequence> original,
			@Local(argsOnly = true) String string) {
		return Kestrel.CONFIG.fastHud ? TextCache.sequence(language, text, string) : original.call(language, text);
	}
}
