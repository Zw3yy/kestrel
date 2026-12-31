package kestrelmod.mixin.terrain;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import kestrelmod.Kestrel;
import kestrelmod.terrain.SurfaceRules;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import net.minecraft.world.level.levelgen.material.condition.ConditionEvaluator;
import net.minecraft.world.level.levelgen.material.condition.MaterialCondition;
import net.minecraft.world.level.levelgen.material.condition.NotCondition;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(NotCondition.class)
abstract class NotConditionMixin {
	@Shadow
	@Final
	private MaterialCondition target;

	@WrapMethod(method = "compile")
	private ConditionEvaluator kestrel$known(MaterialRuleContext context, Operation<ConditionEvaluator> original) {
		if (!Kestrel.CONFIG.fastTerrain) return original.call(context);
		ConditionEvaluator inner = target.compile(context);
		if (inner == SurfaceRules.NEVER) return SurfaceRules.ALWAYS;
		if (inner == SurfaceRules.ALWAYS) return SurfaceRules.NEVER;
		return () -> !inner.test();
	}
}
