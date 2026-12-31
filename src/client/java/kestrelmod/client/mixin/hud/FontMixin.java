package kestrelmod.client.mixin.hud;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import kestrelmod.Kestrel;
import kestrelmod.client.hud.TextCache;
import net.minecraft.client.gui.Font;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Font.class)
abstract class FontMixin {
	@WrapMethod(method = "width(Ljava/lang/String;)I")
	private int kestrel$reuseWidth(String text, Operation<Integer> original) {
		if (!Kestrel.CONFIG.fastHud || text.length() > 256 || !RenderSystem.isOnRenderThread()) return original.call(text);
		return TextCache.width((Font) (Object) this, text, () -> original.call(text));
	}
}
