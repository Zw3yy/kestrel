package kestrelmod.mixin.ai;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.EnumSet;
import java.util.Map;
import kestrelmod.Kestrel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(GoalSelector.class)
abstract class GoalSelectorMixin {
	@WrapMethod(method = "goalContainsAnyFlags")
	private static boolean kestrel$isDisabled(WrappedGoal goal, EnumSet<Goal.Flag> disabled, Operation<Boolean> original) {
		if (Kestrel.CONFIG.fastMobAi && disabled.isEmpty()) return false;
		return original.call(goal, disabled);
	}

	@WrapMethod(method = "goalCanBeReplacedForAllFlags")
	private static boolean kestrel$canStart(WrappedGoal goal, Map<Goal.Flag, WrappedGoal> running, Operation<Boolean> original) {
		// Nothing runs, so nothing has to be replaced.
		if (Kestrel.CONFIG.fastMobAi && running.isEmpty()) return true;
		return original.call(goal, running);
	}
}
