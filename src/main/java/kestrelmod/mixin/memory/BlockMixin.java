package kestrelmod.mixin.memory;

import java.util.function.Function;
import kestrelmod.memory.ShapeInterner;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Block.class)
abstract class BlockMixin {
	/** Every wall or fence type builds the same shapes again for itself. */
	@ModifyVariable(method = "getShapeForEachState*", at = @At("HEAD"), argsOnly = true)
	private Function<BlockState, VoxelShape> kestrel$shareShapes(Function<BlockState, VoxelShape> calculator) {
		return calculator.andThen(ShapeInterner::intern);
	}
}
