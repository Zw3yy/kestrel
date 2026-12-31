package kestrelmod.mixin.collision;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import kestrelmod.Kestrel;
import net.minecraft.core.AxisCycle;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.DiscreteVoxelShape;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Vanilla's formula, written out for shapes that are a single box. Most are: full blocks and entities. */
@Mixin(VoxelShape.class)
abstract class VoxelShapeMixin {
	@Shadow
	@Final
	protected DiscreteVoxelShape shape;

	@Shadow
	public abstract boolean isEmpty();

	@Shadow
	protected abstract double get(Direction.Axis axis, int index);

	@WrapMethod(method = "collideX")
	private double kestrel$collideBox(AxisCycle transform, AABB moving, double distance, Operation<Double> original) {
		if (!Kestrel.CONFIG.fastCollisions || shape.getXSize() != 1 || shape.getYSize() != 1 || shape.getZSize() != 1 || isEmpty()) {
			return original.call(transform, moving, distance);
		}
		if (Math.abs(distance) < 1.0E-7) return 0.0;

		AxisCycle inverse = transform.inverse();
		Direction.Axis a = inverse.cycle(Direction.Axis.X);
		if (distance > 0.0) {
			double max = moving.max(a), near = get(a, 0);
			if (!(max - 1.0E-7 < near) || !kestrel$overlaps(inverse, moving)) return distance;
			double gap = near - max;
			return gap >= -1.0E-7 ? Math.min(distance, gap) : distance;
		}
		if (distance < 0.0) {
			double min = moving.min(a), near = get(a, 1);
			if (min + 1.0E-7 < near || !kestrel$overlaps(inverse, moving)) return distance;
			double gap = near - min;
			return gap <= 1.0E-7 ? Math.max(distance, gap) : distance;
		}
		return distance;
	}

	@Unique
	private boolean kestrel$overlaps(AxisCycle inverse, AABB moving) {
		Direction.Axis b = inverse.cycle(Direction.Axis.Y), c = inverse.cycle(Direction.Axis.Z);
		return moving.min(b) + 1.0E-7 < get(b, 1) && !(moving.max(b) - 1.0E-7 < get(b, 0))
				&& moving.min(c) + 1.0E-7 < get(c, 1) && !(moving.max(c) - 1.0E-7 < get(c, 0));
	}
}
