package kestrelmod.test.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import kestrelmod.test.logic.FixedSeeds;
import net.minecraft.world.entity.ai.behavior.InsideBrownianWalk;
import net.minecraft.world.entity.ai.behavior.LongJumpToRandomPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Two behaviours shuffle with random numbers that nobody can seed, so vanilla itself plays out differently every time. */
@Mixin({InsideBrownianWalk.class, LongJumpToRandomPos.class})
abstract class UnseededShuffleMixin {
	@WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Ljava/util/Collections;shuffle(Ljava/util/List;)V"))
	private static void repeatable(List<?> list, Operation<Void> original) {
		if (FixedSeeds.active()) Collections.shuffle(list, new Random(FixedSeeds.next()));
		else original.call(list);
	}
}
