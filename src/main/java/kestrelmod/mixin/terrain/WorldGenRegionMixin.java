package kestrelmod.mixin.terrain;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import kestrelmod.Kestrel;
import kestrelmod.terrain.RegionBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.attribute.EnvironmentAttributeReader;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStep;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldGenRegion.class)
abstract class WorldGenRegionMixin {
	@Shadow
	@Final
	private StaticCache2D<ChunkAccess> cache;
	@Shadow
	@Final
	private ChunkStep generatingStep;
	@Shadow
	@Final
	private int centerChunkX;
	@Shadow
	@Final
	private int centerChunkZ;
	@Shadow
	@Final
	private int writeRadius;

	@Unique
	private RegionBlocks kestrel$blocks;
	@Unique
	private volatile EnvironmentAttributeSystem kestrel$attributes;

	@Inject(method = "<init>", at = @At("RETURN"))
	private void kestrel$prepare(ServerLevel level, StaticCache2D<GenerationChunkHolder> holders, ChunkStep step, ChunkAccess center, CallbackInfo ci) {
		if (!Kestrel.CONFIG.fastTerrain || writeRadius < 0) return;
		int allowed = generatingStep.directDependencies().size();
		kestrel$blocks = new RegionBlocks(centerChunkX, centerChunkZ, writeRadius, level.getMinY(), level.getHeight(), (x, z) ->
				Math.max(Math.abs(x - centerChunkX), Math.abs(z - centerChunkZ)) < allowed && cache.contains(x, z) ? cache.get(x, z) : null);
	}

	@WrapMethod(method = "getBlockState")
	private BlockState kestrel$block(BlockPos pos, Operation<BlockState> original) {
		RegionBlocks blocks = kestrel$blocks;
		if (blocks != null) {
			int x = pos.getX(), y = pos.getY(), z = pos.getZ();
			LevelChunkSection section = blocks.section(x, y, z);
			if (section != null) return section.hasOnlyAir() ? Blocks.AIR.defaultBlockState() : section.getBlockState(x & 15, y & 15, z & 15);
		}
		return original.call(pos);
	}

	@WrapMethod(method = "getFluidState")
	private FluidState kestrel$fluid(BlockPos pos, Operation<FluidState> original) {
		RegionBlocks blocks = kestrel$blocks;
		if (blocks != null) {
			int x = pos.getX(), y = pos.getY(), z = pos.getZ();
			LevelChunkSection section = blocks.section(x, y, z);
			if (section != null) return section.hasOnlyAir() ? Fluids.EMPTY.defaultFluidState() : section.getFluidState(x & 15, y & 15, z & 15);
		}
		return original.call(pos);
	}

	/** Collects the attributes of every biome for every step of every chunk, and hardly anything ever asks for them. */
	@WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/attribute/EnvironmentAttributeSystem$Builder;addStaticLayers(Lnet/minecraft/world/level/LevelAccessor;)Lnet/minecraft/world/attribute/EnvironmentAttributeSystem$Builder;"))
	private EnvironmentAttributeSystem.Builder kestrel$later(EnvironmentAttributeSystem.Builder builder, LevelAccessor level, Operation<EnvironmentAttributeSystem.Builder> original) {
		return Kestrel.CONFIG.fastTerrain ? builder : original.call(builder, level);
	}

	@WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/attribute/EnvironmentAttributeSystem$Builder;build()Lnet/minecraft/world/attribute/EnvironmentAttributeSystem;"))
	private EnvironmentAttributeSystem kestrel$notNow(EnvironmentAttributeSystem.Builder builder, Operation<EnvironmentAttributeSystem> original) {
		return Kestrel.CONFIG.fastTerrain ? null : original.call(builder);
	}

	@WrapMethod(method = "environmentAttributes")
	private EnvironmentAttributeReader kestrel$now(Operation<EnvironmentAttributeReader> original) {
		EnvironmentAttributeReader attributes = original.call();
		if (attributes != null) return attributes;
		// Two threads could both make one. They are the same.
		if (kestrel$attributes == null) kestrel$attributes = EnvironmentAttributeSystem.builder().addStaticLayers((LevelAccessor) this).build();
		return kestrel$attributes;
	}
}
