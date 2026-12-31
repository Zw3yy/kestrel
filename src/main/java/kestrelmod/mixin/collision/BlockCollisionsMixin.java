package kestrelmod.mixin.collision;

import com.google.common.collect.AbstractIterator;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.BiFunction;
import kestrelmod.Kestrel;
import kestrelmod.collision.LargeShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Vanilla also looks at a layer of blocks around the box, only to find shapes that are larger than their
 * block. This leaves the layer out where no such block exists, and skips sections with only air. Blocks
 * are visited in the same order.
 */
@Mixin(BlockCollisions.class)
abstract class BlockCollisionsMixin<T> extends AbstractIterator<T> {
	@Shadow
	@Final
	private AABB box;
	@Shadow
	@Final
	private CollisionContext context;
	@Shadow
	@Final
	private BlockPos.MutableBlockPos pos;
	/** Null means that this search uses the fast path. Created when first needed. */
	@Shadow
	@Final
	@Mutable
	private VoxelShape entityShape;
	@Shadow
	@Final
	private CollisionGetter collisionGetter;
	@Shadow
	@Final
	private boolean onlySuffocatingBlocks;
	@Shadow
	@Final
	private BiFunction<BlockPos.MutableBlockPos, VoxelShape, T> resultProvider;

	@Unique
	private boolean kestrel$fast, kestrel$started, kestrel$shell;
	@Unique
	private int kestrel$minX, kestrel$minY, kestrel$minZ, kestrel$maxX, kestrel$maxY, kestrel$maxZ;
	@Unique
	private int kestrel$x, kestrel$y, kestrel$z;
	/** The section that the current block is in. Null if it has no blocks, or if the chunk is not an ordinary one. */
	@Unique
	private LevelChunkSection kestrel$section;
	@Unique
	private BlockGetter kestrel$chunk;
	@Unique
	private boolean kestrel$skip, kestrel$located;
	@Unique
	private int kestrel$sectionX, kestrel$sectionY, kestrel$sectionZ;

	@Shadow
	private BlockGetter getChunk(int x, int z) {
		throw new AssertionError();
	}

	@WrapOperation(
			method = "<init>(Lnet/minecraft/world/level/CollisionGetter;Lnet/minecraft/world/phys/shapes/CollisionContext;Lnet/minecraft/world/phys/AABB;ZLjava/util/function/BiFunction;)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/shapes/Shapes;create(Lnet/minecraft/world/phys/AABB;)Lnet/minecraft/world/phys/shapes/VoxelShape;"))
	private VoxelShape kestrel$createLater(AABB box, Operation<VoxelShape> original) {
		return Kestrel.CONFIG.fastCollisions ? null : original.call(box);
	}

	@WrapMethod(method = "computeNext")
	private T kestrel$computeNext(Operation<T> original) {
		if (!kestrel$started) {
			kestrel$started = true;
			kestrel$fast = entityShape == null;
			if (kestrel$fast) kestrel$start();
		}
		return kestrel$fast ? kestrel$next() : original.call();
	}

	@Unique
	private void kestrel$start() {
		int minX = Mth.floor(box.minX - 1.0E-7) - 1, maxX = Mth.floor(box.maxX + 1.0E-7) + 1;
		int minY = Mth.floor(box.minY - 1.0E-7) - 1, maxY = Mth.floor(box.maxY + 1.0E-7) + 1;
		int minZ = Mth.floor(box.minZ - 1.0E-7) - 1, maxZ = Mth.floor(box.maxZ + 1.0E-7) + 1;

		kestrel$shell = kestrel$needsShell(minX, minY, minZ, maxX, maxY, maxZ);
		int inset = kestrel$shell ? 0 : 1;
		kestrel$x = kestrel$minX = minX + inset;
		kestrel$y = kestrel$minY = minY + inset;
		kestrel$z = kestrel$minZ = minZ + inset;
		kestrel$maxX = maxX - inset;
		kestrel$maxY = maxY - inset;
		kestrel$maxZ = maxZ - inset;
	}

	@Unique
	private boolean kestrel$needsShell(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
		for (int chunkX = minX >> 4; chunkX <= maxX >> 4; chunkX++) {
			for (int chunkZ = minZ >> 4; chunkZ <= maxZ >> 4; chunkZ++) {
				BlockGetter chunk = getChunk(chunkX << 4, chunkZ << 4);
				if (chunk == null) continue;
				if (chunk.getClass() != LevelChunk.class) return true;

				LevelChunk levelChunk = (LevelChunk) chunk;
				LevelChunkSection[] sections = levelChunk.getSections();
				int first = Math.max(0, levelChunk.getSectionIndex(minY));
				int last = Math.min(sections.length - 1, levelChunk.getSectionIndex(maxY));
				for (int i = first; i <= last; i++) {
					if (!sections[i].hasOnlyAir() && ((LargeShapes) sections[i].getStates()).kestrel$mayHaveLargeShapes()) return true;
				}
			}
		}
		return false;
	}

	@Unique
	private T kestrel$next() {
		for (; kestrel$z <= kestrel$maxZ; kestrel$z++) {
			for (; kestrel$y <= kestrel$maxY; kestrel$y++) {
				int y = kestrel$y, z = kestrel$z;
				int rowFaces = !kestrel$shell ? 0
						: (y == kestrel$minY || y == kestrel$maxY ? 1 : 0) + (z == kestrel$minZ || z == kestrel$maxZ ? 1 : 0);

				while (kestrel$x <= kestrel$maxX) {
					int x = kestrel$x;
					kestrel$locate(x, y, z);
					if (kestrel$skip) {
						kestrel$x = (x | 15) + 1;
						continue;
					}

					kestrel$x++;
					int faces = kestrel$shell && (x == kestrel$minX || x == kestrel$maxX) ? rowFaces + 1 : rowFaces;
					if (faces == 3) continue;
					T result = kestrel$check(x, y, z, faces);
					if (result != null) return result;
				}
				kestrel$x = kestrel$minX;
			}
			kestrel$y = kestrel$minY;
		}
		return endOfData();
	}

	@Unique
	private void kestrel$locate(int x, int y, int z) {
		int sectionX = x >> 4, sectionY = y >> 4, sectionZ = z >> 4;
		if (kestrel$located && sectionX == kestrel$sectionX && sectionY == kestrel$sectionY && sectionZ == kestrel$sectionZ) return;
		kestrel$located = true;
		kestrel$sectionX = sectionX;
		kestrel$sectionY = sectionY;
		kestrel$sectionZ = sectionZ;

		BlockGetter chunk = getChunk(x, z);
		kestrel$chunk = chunk;
		kestrel$section = null;
		kestrel$skip = chunk == null;
		if (chunk != null && chunk.getClass() == LevelChunk.class) {
			LevelChunk levelChunk = (LevelChunk) chunk;
			int index = levelChunk.getSectionIndex(y);
			LevelChunkSection[] sections = levelChunk.getSections();
			if (index >= 0 && index < sections.length && !sections[index].hasOnlyAir()) kestrel$section = sections[index];
			else kestrel$skip = true;
		}
	}

	/** The same checks as vanilla. */
	@Unique
	private T kestrel$check(int x, int y, int z, int faces) {
		BlockState state;
		if (kestrel$section != null) {
			state = kestrel$section.getBlockState(x & 15, y & 15, z & 15);
			if (state.isAir()) return null;
			pos.set(x, y, z);
		} else {
			state = kestrel$chunk.getBlockState(pos.set(x, y, z));
		}

		if (onlySuffocatingBlocks && !state.isSuffocating(kestrel$chunk, pos)) return null;
		if (faces == 1 && !state.hasLargeCollisionShape()) return null;
		if (faces == 2 && !state.is(Blocks.MOVING_PISTON)) return null;

		VoxelShape blockShape = context.getCollisionShape(state, collisionGetter, pos);
		if (blockShape == Shapes.block()) {
			return box.intersects(x, y, z, x + 1.0, y + 1.0, z + 1.0) ? resultProvider.apply(pos, blockShape.move(pos)) : null;
		}
		if (blockShape.isEmpty()) return null;

		VoxelShape shape = blockShape.move(pos);
		if (entityShape == null) entityShape = Shapes.create(box);
		return Shapes.joinIsNotEmpty(shape, entityShape, BooleanOp.AND) ? resultProvider.apply(pos, shape) : null;
	}
}
