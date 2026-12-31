package kestrelmod.mixin.terrain;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import kestrelmod.Kestrel;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import net.minecraft.world.level.levelgen.material.condition.WaterCondition;
import net.minecraft.world.level.levelgen.material.condition.ConditionEvaluator;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Vanilla remembers the last answer, but asks only once per block, so remembering costs more than it saves. */
@Mixin(WaterCondition.class)
abstract class WaterConditionMixin {
	@Shadow
	@Final
	private int offset;
	@Shadow
	@Final
	private int surfaceDepthMultiplier;
	@Shadow
	@Final
	private boolean addStoneDepth;

	@WrapMethod(method = "compile")
	private ConditionEvaluator kestrel$direct(MaterialRuleContext context, Operation<ConditionEvaluator> original) {
		if (!Kestrel.CONFIG.fastTerrain) return original.call(context);
		int add = offset;
		int multiplier = surfaceDepthMultiplier;
		boolean addDepth = addStoneDepth;
		return () -> {
			int water = context.waterHeight();
			return water == Integer.MIN_VALUE
					|| context.blockY() + (addDepth ? context.stoneDepthAbove() : 0) >= water + add + context.surfaceDepth() * multiplier;
		};
	}
}
