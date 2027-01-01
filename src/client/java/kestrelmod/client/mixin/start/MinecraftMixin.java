package kestrelmod.client.mixin.start;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import kestrelmod.Kestrel;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
	/** New worlds stay on the loading screen for another half second after they are ready. Saved worlds do not. */
	@ModifyExpressionValue(method = "doWorldLoad", at = @At(value = "CONSTANT", args = "longValue=500"))
	private long kestrel$noExtraWait(long delay) {
		return Kestrel.CONFIG.fastWorldStart ? 0 : delay;
	}
}
