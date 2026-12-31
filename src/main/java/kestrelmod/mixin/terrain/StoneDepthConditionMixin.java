package kestrelmod.mixin.terrain;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import kestrelmod.Kestrel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.placement.CaveSurface;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import net.minecraft.world.level.levelgen.material.condition.StoneDepthCondition;
import net.minecraft.world.level.levelgen.material.condition.ConditionEvaluator;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Vanilla remembers the last answer, but asks only once per block, so remembering costs more than it saves. */
@Mixin(StoneDepthCondition.class)
abstract class StoneDepthConditionMixin {
	@Shadow
	@Final
	private int offset;
	@Shadow
	@Final
	private boolean addSurfaceDepth;
	@Shadow
	@Final
	private int secondaryDepthRange;
	@Shadow
	@Final
	private CaveSurface surfaceType;

	@WrapMethod(method = "compile")
	private ConditionEvaluator kestrel$direct(MaterialRuleContext context, Operation<ConditionEvaluator> original) {
		if (!Kestrel.CONFIG.fastTerrain) return original.call(context);
		boolean ceiling = surfaceType == CaveSurface.CEILING;
		int limit = 1 + offset;
		boolean addDepth = addSurfaceDepth;
		int range = secondaryDepthRange;
		return () -> {
			int depth = ceiling ? context.stoneDepthBelow() : context.stoneDepthAbove();
			int allowed = addDepth ? limit + context.surfaceDepth() : limit;
			if (range != 0) allowed += (int) Mth.map(context.getSurfaceSecondary(), -1.0, 1.0, 0.0, range);
			return depth <= allowed;
		};
	}
}
