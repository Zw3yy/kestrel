package kestrelmod.mixin.terrain;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import kestrelmod.Kestrel;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.NoiseColumn;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Every open block underground belongs to the nearest of 12 water cells around it. Up to 12 blocks above each other
 * have the same 12 cells, so their horizontal distances are kept. Blocks near the border between two cells need more
 * than the nearest cell, and are left to vanilla.
 */
@Mixin(Aquifer.NoiseBasedAquifer.class)
abstract class NoiseBasedAquiferMixin {
	@Shadow
	@Final
	private long[] aquiferLocationCache;
	@Shadow
	@Final
	private Aquifer.FluidPicker globalFluidPicker;
	@Shadow
	@Final
	private int skipSamplingAboveY;
	@Shadow
	private boolean shouldScheduleFluidUpdate;

	@Unique
	private final int[] kestrel$cells = new int[12];
	@Unique
	private final int[] kestrel$cellY = new int[12];
	@Unique
	private final int[] kestrel$flatDistance = new int[12];
	@Unique
	private boolean kestrel$known;
	@Unique
	private int kestrel$x;
	@Unique
	private int kestrel$z;
	@Unique
	private int kestrel$layer;

	@Shadow
	private int getIndex(int gridX, int gridY, int gridZ) {
		throw new AssertionError();
	}

	@Shadow
	private Aquifer.FluidStatus getAquiferStatus(int index) {
		throw new AssertionError();
	}

	@WrapMethod(method = "computeSubstance")
	private BlockState kestrel$nearest(int x, int y, int z, double density, Operation<BlockState> original) {
		if (density > 0.0) {
			shouldScheduleFluidUpdate = false;
			return NoiseColumn.SOLID;
		}
		if (!Kestrel.CONFIG.fastTerrain || y > skipSamplingAboveY || SharedConstants.DEBUG_DISABLE_FLUID_GENERATION
				|| !kestrel$cells(x, Math.floorDiv(y + 1, 12), z)
				|| globalFluidPicker.computeFluid(x, y, z).at(y).is(Blocks.LAVA)) {
			return original.call(x, y, z, density);
		}

		int nearest = Integer.MAX_VALUE, second = Integer.MAX_VALUE;
		int nearestCell = 0, secondCell = 0;
		for (int i = 0; i < 12; i++) {
			int dy = kestrel$cellY[i] - y;
			int distance = kestrel$flatDistance[i] + dy * dy;
			// With equal distances the later cell wins, as in vanilla.
			if (distance <= nearest) {
				second = nearest;
				secondCell = nearestCell;
				nearest = distance;
				nearestCell = i;
			} else if (distance <= second) {
				second = distance;
				secondCell = i;
			}
		}

		int lead = second - nearest;
		if (lead < 25) return original.call(x, y, z, density);
		Aquifer.FluidStatus status = getAquiferStatus(kestrel$cells[nearestCell]);
		// 12² - 10², the lead from which vanilla expects no flowing water between two cells.
		shouldScheduleFluidUpdate = lead <= 44 && !status.equals(getAquiferStatus(kestrel$cells[secondCell]));
		return status.at(y);
	}

	/** False if vanilla has not chosen all places yet. It does so when asked about this block. */
	@Unique
	private boolean kestrel$cells(int x, int layer, int z) {
		if (kestrel$known && x == kestrel$x && z == kestrel$z && layer == kestrel$layer) return true;
		kestrel$known = false;
		int gridX = (x - 5) >> 4, gridZ = (z - 5) >> 4;
		int i = 0;
		for (int cx = 0; cx <= 1; cx++) {
			for (int cy = -1; cy <= 1; cy++) {
				for (int cz = 0; cz <= 1; cz++, i++) {
					int cell = getIndex(gridX + cx, layer + cy, gridZ + cz);
					long place = aquiferLocationCache[cell];
					if (place == Long.MAX_VALUE) return false;
					int dx = BlockPos.getX(place) - x, dz = BlockPos.getZ(place) - z;
					kestrel$cells[i] = cell;
					kestrel$cellY[i] = BlockPos.getY(place);
					kestrel$flatDistance[i] = dx * dx + dz * dz;
				}
			}
		}
		kestrel$x = x;
		kestrel$z = z;
		kestrel$layer = layer;
		return kestrel$known = true;
	}
}
