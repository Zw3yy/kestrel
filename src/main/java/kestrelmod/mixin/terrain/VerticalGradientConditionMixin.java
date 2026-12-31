package kestrelmod.mixin.terrain;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import kestrelmod.Kestrel;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import net.minecraft.world.level.levelgen.material.condition.VerticalGradientCondition;
import net.minecraft.world.level.levelgen.material.condition.ConditionEvaluator;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Vanilla remembers the last answer, but asks only once per block, so remembering costs more than it saves. */
@Mixin(VerticalGradientCondition.class)
abstract class VerticalGradientConditionMixin {
	@Shadow
	@Final
	private Identifier randomName;
	@Shadow
	@Final
	private VerticalAnchor trueAtAndBelow;
	@Shadow
	@Final
	private VerticalAnchor falseAtAndAbove;

	@WrapMethod(method = "compile")
	private ConditionEvaluator kestrel$direct(MaterialRuleContext context, Operation<ConditionEvaluator> original) {
		if (!Kestrel.CONFIG.fastTerrain) return original.call(context);
		int bottom = context.resolveAnchorY(trueAtAndBelow);
		int top = context.resolveAnchorY(falseAtAndAbove);
		PositionalRandomFactory randoms = context.getOrCreateRandomFactory(randomName);
		return () -> {
			int y = context.blockY();
			if (y <= bottom) return true;
			if (y >= top) return false;
			return randoms.at(context.blockX(), y, context.blockZ()).nextFloat() < Mth.map((double) y, bottom, top, 1.0, 0.0);
		};
	}
}
