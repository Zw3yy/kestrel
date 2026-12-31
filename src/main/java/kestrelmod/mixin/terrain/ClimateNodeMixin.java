package kestrelmod.mixin.terrain;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.List;
import kestrelmod.Kestrel;
import net.minecraft.world.level.biome.Climate;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Choosing a biome compares the climate with many of these. The limits are kept together instead of in 7 objects. */
@Mixin(targets = "net.minecraft.world.level.biome.Climate$RTree$Node")
abstract class ClimateNodeMixin {
	@Shadow
	@Final
	protected Climate.Parameter[] parameterSpace;
	@Unique
	private long[] kestrel$limits;

	@Inject(method = "<init>", at = @At("RETURN"))
	private void kestrel$collect(List<Climate.Parameter> parameters, CallbackInfo ci) {
		long[] limits = new long[parameterSpace.length * 2];
		for (int i = 0; i < parameterSpace.length; i++) {
			limits[i * 2] = parameterSpace[i].min();
			limits[i * 2 + 1] = parameterSpace[i].max();
		}
		kestrel$limits = limits;
	}

	@WrapMethod(method = "distance([J)J")
	private long kestrel$distance(long[] target, Operation<Long> original) {
		if (!Kestrel.CONFIG.fastTerrain) return original.call((Object) target);
		long[] limits = kestrel$limits;
		long sum = 0;
		for (int i = 0; i < 7; i++) {
			long value = target[i];
			long above = value - limits[i * 2 + 1] + 1; // The upper limit is already outside.
			long outside = above > 0 ? above : Math.max(limits[i * 2] - value, 0);
			sum += outside * outside;
		}
		return sum;
	}
}
