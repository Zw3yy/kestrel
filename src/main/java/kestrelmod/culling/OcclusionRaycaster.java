package kestrelmod.culling;

/**
 * Decides whether a box can be seen from a point in a grid of opaque and see-through blocks.
 *
 * <p>Rays go to the centre and to a lattice of points on the surface, spaced less than one block
 * apart. Blocks touching the box never hide it. This errs towards "visible", but slivers seen through
 * diagonal gaps can still fall between rays, so callers should pass a box larger than the target.
 */
public final class OcclusionRaycaster {
	private static final double MAX_SPACING = 0.35;

	@FunctionalInterface
	public interface OpaqueBlocks {
		boolean isOpaque(int x, int y, int z);
	}

	private OcclusionRaycaster() {
	}

	public static boolean canSee(OpaqueBlocks blocks, double camX, double camY, double camZ,
			double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
		// A camera inside a block (spectator, freecam) sees through the world.
		if (blocks.isOpaque(floor(camX), floor(camY), floor(camZ))) return true;

		// The centre first: it settles most visible targets with a single ray.
		if (rayReaches(blocks, camX, camY, camZ, (minX + maxX) / 2, (minY + maxY) / 2, (minZ + maxZ) / 2,
				minX, minY, minZ, maxX, maxY, maxZ)) return true;

		int stepsX = steps(maxX - minX), stepsY = steps(maxY - minY), stepsZ = steps(maxZ - minZ);

		for (int iy = stepsY; iy >= 0; iy--) {
			double y = minY + (maxY - minY) * iy / stepsY;
			for (int ix = 0; ix <= stepsX; ix++) {
				double x = minX + (maxX - minX) * ix / stepsX;
				for (int iz = 0; iz <= stepsZ; iz++) {
					// Interior points add nothing over the surface.
					if (ix > 0 && ix < stepsX && iy > 0 && iy < stepsY && iz > 0 && iz < stepsZ) continue;
					double z = minZ + (maxZ - minZ) * iz / stepsZ;
					if (rayReaches(blocks, camX, camY, camZ, x, y, z, minX, minY, minZ, maxX, maxY, maxZ)) return true;
				}
			}
		}

		return false;
	}

	private static int steps(double size) {
		return Math.max(1, (int) Math.ceil(size / MAX_SPACING));
	}

	private static boolean rayReaches(OpaqueBlocks blocks, double fromX, double fromY, double fromZ,
			double toX, double toY, double toZ,
			double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
		double dx = toX - fromX, dy = toY - fromY, dz = toZ - fromZ;
		int x = floor(fromX), y = floor(fromY), z = floor(fromZ);
		int endX = floor(toX), endY = floor(toY), endZ = floor(toZ);
		int stepX = dx > 0 ? 1 : -1, stepY = dy > 0 ? 1 : -1, stepZ = dz > 0 ? 1 : -1;
		double deltaX = dx == 0 ? Double.POSITIVE_INFINITY : Math.abs(1 / dx);
		double deltaY = dy == 0 ? Double.POSITIVE_INFINITY : Math.abs(1 / dy);
		double deltaZ = dz == 0 ? Double.POSITIVE_INFINITY : Math.abs(1 / dz);
		double nextX = dx == 0 ? Double.POSITIVE_INFINITY : (dx > 0 ? x + 1 - fromX : fromX - x) * deltaX;
		double nextY = dy == 0 ? Double.POSITIVE_INFINITY : (dy > 0 ? y + 1 - fromY : fromY - y) * deltaY;
		double nextZ = dz == 0 ? Double.POSITIVE_INFINITY : (dz > 0 ? z + 1 - fromZ : fromZ - z) * deltaZ;

		for (int remaining = Math.abs(endX - x) + Math.abs(endY - y) + Math.abs(endZ - z); remaining > 0; remaining--) {
			if (nextX <= nextY && nextX <= nextZ) {
				x += stepX;
				nextX += deltaX;
			} else if (nextY <= nextZ) {
				y += stepY;
				nextY += deltaY;
			} else {
				z += stepZ;
				nextZ += deltaZ;
			}

			boolean touchesBox = x + 1 >= minX && x <= maxX && y + 1 >= minY && y <= maxY && z + 1 >= minZ && z <= maxZ;
			if (touchesBox) return true;
			if (blocks.isOpaque(x, y, z)) return false;
		}

		return true;
	}

	private static int floor(double value) {
		return (int) Math.floor(value);
	}
}
