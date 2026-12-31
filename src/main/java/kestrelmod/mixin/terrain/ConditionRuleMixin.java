package kestrelmod.mixin.terrain;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import kestrelmod.Kestrel;
import kestrelmod.terrain.SurfaceRules;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import net.minecraft.world.level.levelgen.material.condition.ConditionEvaluator;
import net.minecraft.world.level.levelgen.material.condition.MaterialCondition;
import net.minecraft.world.level.levelgen.material.rule.ConditionRule;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import net.minecraft.world.level.levelgen.material.rule.RuleEvaluator;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ConditionRule.class)
abstract class ConditionRuleMixin {
	@Shadow
	@Final
	private MaterialCondition ifTrue;
	@Shadow
	@Final
	private MaterialRule thenRun;

	@WrapMethod(method = "compile")
	private RuleEvaluator kestrel$onlyUseful(MaterialRuleContext context, Operation<RuleEvaluator> original) {
		if (!Kestrel.CONFIG.fastTerrain) return original.call(context);
		ConditionEvaluator condition = ifTrue.compile(context);
		if (condition == SurfaceRules.NEVER) return SurfaceRules.NOTHING;
		RuleEvaluator rule = thenRun.compile(context);
		if (condition == SurfaceRules.ALWAYS || rule == SurfaceRules.NOTHING) return rule;
		return (x, y, z) -> condition.test() ? rule.tryApply(x, y, z) : null;
	}
}
