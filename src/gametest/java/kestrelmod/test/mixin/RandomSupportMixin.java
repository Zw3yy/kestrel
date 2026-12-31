package kestrelmod.test.mixin;

import kestrelmod.test.logic.FixedSeeds;
import net.minecraft.world.level.levelgen.RandomSupport;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RandomSupport.class)
abstract class RandomSupportMixin {
	@Inject(method = "generateUniqueSeed", at = @At("HEAD"), cancellable = true)
	private static void repeatable(CallbackInfoReturnable<Long> cir) {
		if (FixedSeeds.active()) cir.setReturnValue(FixedSeeds.next());
	}
}
