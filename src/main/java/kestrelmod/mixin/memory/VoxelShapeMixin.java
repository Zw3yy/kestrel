package kestrelmod.mixin.memory;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import kestrelmod.memory.ShapeAccess;
import kestrelmod.memory.ShapeInterner;
import net.minecraft.world.phys.shapes.DiscreteVoxelShape;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(VoxelShape.class)
abstract class VoxelShapeMixin implements ShapeAccess {
	@Shadow
	@Final
	protected DiscreteVoxelShape shape;

	@Override
	public DiscreteVoxelShape kestrel$cells() {
		return shape;
	}

	@ModifyReturnValue(method = "calculateFace", at = @At("RETURN"))
	private VoxelShape kestrel$shareFace(VoxelShape face) {
		return ShapeInterner.internFace(face);
	}
}
