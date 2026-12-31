package kestrelmod.test.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import kestrelmod.test.terrain.TerrainStats;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Applied last, so it sees Kestrel's answers. */
@Mixin(value = WorldGenRegion.class, priority = 2000)
abstract class WorldGenRegionCheckMixin {
	@Shadow
	public abstract ChunkAccess getChunk(int chunkX, int chunkZ);

	@WrapMethod(method = "getBlockState")
	private BlockState checkedBlock(BlockPos pos, Operation<BlockState> original) {
		BlockState state = original.call(pos);
		if (TerrainStats.checkReads) check(pos, state, getChunk(pos.getX() >> 4, pos.getZ() >> 4).getBlockState(pos));
		return state;
	}

	@WrapMethod(method = "getFluidState")
	private FluidState checkedFluid(BlockPos pos, Operation<FluidState> original) {
		FluidState state = original.call(pos);
		if (TerrainStats.checkReads) check(pos, state, getChunk(pos.getX() >> 4, pos.getZ() >> 4).getFluidState(pos));
		return state;
	}

	private static void check(BlockPos pos, Object kestrel, Object vanilla) {
		TerrainStats.CHECKED_READS.increment();
		if (kestrel != vanilla) TerrainStats.WRONG_READ.compareAndSet(null, pos.toShortString() + ": vanilla " + vanilla + ", kestrel " + kestrel);
	}
}
