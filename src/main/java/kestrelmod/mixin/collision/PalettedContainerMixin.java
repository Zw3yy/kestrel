package kestrelmod.mixin.collision;

import kestrelmod.collision.LargeShapes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.PalettedContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Palettes only ever grow, except when a packet replaces them. So the answer stays valid for as long as
 * the palette has the same size. Blocks that are gone may still be listed, which only costs time.
 */
@Mixin(PalettedContainer.class)
abstract class PalettedContainerMixin<T> implements LargeShapes {
	@Shadow
	private volatile PalettedContainer.Data<T> data;
	@Unique
	private Scan kestrel$scan;

	@Override
	public boolean kestrel$mayHaveLargeShapes() {
		PalettedContainer.Data<T> data = this.data;
		int size = data.palette().getSize();
		Scan scan = kestrel$scan;
		if (scan == null || scan.data != data || scan.size != size) {
			// Edges are only checked for moving pistons, corners never.
			boolean large = data.palette().maybeHas(value -> !(value instanceof BlockState state)
					|| state.hasLargeCollisionShape() || state.is(Blocks.MOVING_PISTON));
			kestrel$scan = scan = new Scan(data, size, large);
		}
		return scan.large;
	}

	@Inject(method = "read", at = @At("RETURN"))
	private void kestrel$forgetScan(CallbackInfo ci) {
		kestrel$scan = null;
	}

	@Unique
	private record Scan(Object data, int size, boolean large) {
	}
}
