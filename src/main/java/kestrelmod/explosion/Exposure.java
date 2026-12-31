package kestrelmod.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * How much of an entity an explosion can reach. Same rays as vanilla, but it only asks whether something
 * is in the way, not what and where, and it passes over air without asking for shapes and fluids.
 */
public final class Exposure {
	private final Level level;
	private final CollisionContext context;
	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
	private LevelChunk chunk;
	private int chunkX, chunkZ;

	private Exposure(Entity entity) {
		level = entity.level();
		context = CollisionContext.of(entity);
	}

	public static float of(Vec3 center, Entity entity) {
		AABB box = entity.getBoundingBox();
		double stepX = 1.0 / ((box.maxX - box.minX) * 2.0 + 1.0);
		double stepY = 1.0 / ((box.maxY - box.minY) * 2.0 + 1.0);
		double stepZ = 1.0 / ((box.maxZ - box.minZ) * 2.0 + 1.0);
		double offsetX = (1.0 - Math.floor(1.0 / stepX) * stepX) / 2.0;
		double offsetZ = (1.0 - Math.floor(1.0 / stepZ) * stepZ) / 2.0;
		if (stepX < 0.0 || stepY < 0.0 || stepZ < 0.0) return 0.0F;

		Exposure exposure = new Exposure(entity);
		int clear = 0, count = 0;
		for (double x = 0.0; x <= 1.0; x += stepX) {
			for (double y = 0.0; y <= 1.0; y += stepY) {
				for (double z = 0.0; z <= 1.0; z += stepZ) {
					Vec3 from = new Vec3(Mth.lerp(x, box.minX, box.maxX) + offsetX, Mth.lerp(y, box.minY, box.maxY), Mth.lerp(z, box.minZ, box.maxZ) + offsetZ);
					if (!exposure.isBlocked(from, center)) clear++;
					count++;
				}
			}
		}
		return (float) clear / count;
	}

	/** Visits the same blocks as BlockGetter.traverseBlocks. */
	private boolean isBlocked(Vec3 from, Vec3 to) {
		if (from.equals(to)) return false;
		double toX = Mth.lerp(-1.0E-7, to.x, from.x), toY = Mth.lerp(-1.0E-7, to.y, from.y), toZ = Mth.lerp(-1.0E-7, to.z, from.z);
		double fromX = Mth.lerp(-1.0E-7, from.x, to.x), fromY = Mth.lerp(-1.0E-7, from.y, to.y), fromZ = Mth.lerp(-1.0E-7, from.z, to.z);
		int x = Mth.floor(fromX), y = Mth.floor(fromY), z = Mth.floor(fromZ);
		if (blocks(x, y, z, from, to)) return true;

		double dx = toX - fromX, dy = toY - fromY, dz = toZ - fromZ;
		int signX = Mth.sign(dx), signY = Mth.sign(dy), signZ = Mth.sign(dz);
		double deltaX = signX == 0 ? Double.MAX_VALUE : signX / dx;
		double deltaY = signY == 0 ? Double.MAX_VALUE : signY / dy;
		double deltaZ = signZ == 0 ? Double.MAX_VALUE : signZ / dz;
		double nextX = deltaX * (signX > 0 ? 1.0 - Mth.frac(fromX) : Mth.frac(fromX));
		double nextY = deltaY * (signY > 0 ? 1.0 - Mth.frac(fromY) : Mth.frac(fromY));
		double nextZ = deltaZ * (signZ > 0 ? 1.0 - Mth.frac(fromZ) : Mth.frac(fromZ));

		while (nextX <= 1.0 || nextY <= 1.0 || nextZ <= 1.0) {
			if (nextX < nextY && nextX < nextZ) {
				x += signX;
				nextX += deltaX;
			} else if (nextX >= nextY && nextY < nextZ) {
				y += signY;
				nextY += deltaY;
			} else {
				z += signZ;
				nextZ += deltaZ;
			}
			if (blocks(x, y, z, from, to)) return true;
		}
		return false;
	}

	private boolean blocks(int x, int y, int z, Vec3 from, Vec3 to) {
		pos.set(x, y, z);
		BlockState state = read(x, y, z);
		if (state == null || state.isAir()) return false;
		VoxelShape shape = state.getCollisionShape(level, pos, context);
		return !shape.isEmpty() && shape.clip(from, to, pos) != null;
	}

	/** Null for sections with only air. */
	private BlockState read(int x, int y, int z) {
		if (!level.isInValidBounds(pos)) return null;
		if (chunk == null || chunkX != x >> 4 || chunkZ != z >> 4) {
			chunkX = x >> 4;
			chunkZ = z >> 4;
			chunk = level.getChunk(chunkX, chunkZ);
		}
		if (chunk.getClass() != LevelChunk.class) return chunk.getBlockState(pos);
		LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(y));
		return section.hasOnlyAir() ? null : section.getBlockState(x & 15, y & 15, z & 15);
	}
}
