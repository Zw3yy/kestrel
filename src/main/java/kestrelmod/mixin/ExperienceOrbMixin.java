package kestrelmod.mixin;

import kestrelmod.Kestrel;
import net.minecraft.world.entity.ExperienceOrb;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ExperienceOrb.class)
abstract class ExperienceOrbMixin {
	/** Vanilla also requires the ids to match modulo 40, which leaves most orbs unmerged. */
	@Inject(method = "canMerge(Lnet/minecraft/world/entity/ExperienceOrb;II)Z", at = @At("HEAD"), cancellable = true)
	private static void kestrel$mergeAnyEqualValue(ExperienceOrb orb, int id, int value, CallbackInfoReturnable<Boolean> cir) {
		if (Kestrel.CONFIG.mergeXpOrbs) cir.setReturnValue(!orb.isRemoved() && orb.getValue() == value);
	}
}
