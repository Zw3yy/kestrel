package kestrelmod.mixin.redstone;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import kestrelmod.Kestrel;
import kestrelmod.redstone.WireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.redstone.DefaultRedstoneWireEvaluator;
import net.minecraft.world.level.redstone.RedstoneWireEvaluator;
import org.spongepowered.asm.mixin.Mixin;

/** Only replaces the calculation. Which blocks get updated, and in which order, stays up to vanilla. */
@Mixin(DefaultRedstoneWireEvaluator.class)
abstract class DefaultRedstoneWireEvaluatorMixin extends RedstoneWireEvaluator {
	private DefaultRedstoneWireEvaluatorMixin(RedstoneWireBlock wireBlock) {
		super(wireBlock);
	}

	@WrapMethod(method = "calculateTargetStrength")
	private int kestrel$calculate(Level level, BlockPos pos, Operation<Integer> original) {
		// Modded wires may have rules of their own.
		if (!Kestrel.CONFIG.fastRedstone || wireBlock.getClass() != RedstoneWireBlock.class) return original.call(level, pos);
		return ((WireSignal) wireBlock).kestrel$targetPower(level, pos);
	}
}
