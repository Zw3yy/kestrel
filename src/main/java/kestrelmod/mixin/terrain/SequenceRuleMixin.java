package kestrelmod.mixin.terrain;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.ArrayList;
import java.util.List;
import kestrelmod.Kestrel;
import kestrelmod.terrain.SurfaceRules;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import net.minecraft.world.level.levelgen.material.rule.RuleEvaluator;
import net.minecraft.world.level.levelgen.material.rule.SequenceRule;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(SequenceRule.class)
abstract class SequenceRuleMixin {
	@Shadow
	@Final
	private List<MaterialRule> sequence;

	@WrapMethod(method = "compile")
	private RuleEvaluator kestrel$onlyUseful(MaterialRuleContext context, Operation<RuleEvaluator> original) {
		if (!Kestrel.CONFIG.fastTerrain) return original.call(context);
		List<RuleEvaluator> rules = new ArrayList<>(sequence.size());
		for (MaterialRule rule : sequence) rules.add(rule.compile(context));
		return SurfaceRules.sequence(rules);
	}
}
