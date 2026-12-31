package kestrelmod.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.platform.FramerateLimitTracker;
import kestrelmod.Kestrel;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FramerateLimitTracker.class)
abstract class FramerateLimitTrackerMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@ModifyReturnValue(method = "getFramerateLimit", at = @At("RETURN"))
	private int kestrel$limitUnfocused(int limit) {
		int unfocused = Kestrel.CONFIG.unfocusedFps;
		return unfocused > 0 && !minecraft.isWindowActive() ? Math.min(limit, unfocused) : limit;
	}
}
