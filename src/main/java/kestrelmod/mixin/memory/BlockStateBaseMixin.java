package kestrelmod.mixin.memory;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import kestrelmod.memory.ShapeInterner;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class BlockStateBaseMixin {
	@Shadow
	private VoxelShape[] occlusionShapesByFace;

	@WrapMethod(method = "initCache")
	private void kestrel$shareShapes(Operation<Void> original) {
		ShapeInterner.whileBuildingState(original::call);
		occlusionShapesByFace = ShapeInterner.intern(occlusionShapesByFace);
	}
}
