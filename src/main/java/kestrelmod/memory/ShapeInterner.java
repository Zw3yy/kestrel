package kestrelmod.memory;

import it.unimi.dsi.fastutil.doubles.DoubleList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.ArrayVoxelShape;
import net.minecraft.world.phys.shapes.CubeVoxelShape;
import net.minecraft.world.phys.shapes.DiscreteVoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.SliceShape;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Shares block shapes, and tables derived from them, that have identical contents.
 *
 * <p>Entries are never removed, so this must only see shapes that belong to block states, never
 * ones computed during play.
 */
public final class ShapeInterner {
	private static final ConcurrentHashMap<Key, VoxelShape> SHAPES = new ConcurrentHashMap<>();
	private static final ConcurrentHashMap<List<Boolean>, boolean[]> FLAGS = new ConcurrentHashMap<>();
	private static final ConcurrentHashMap<IdentityKey, VoxelShape[]> FACE_ARRAYS = new ConcurrentHashMap<>();
	private static final ThreadLocal<Boolean> BUILDING_STATE = ThreadLocal.withInitial(() -> false);

	private ShapeInterner() {
	}

	/** Runs block state setup. Face shapes created inside are shared. */
	public static void whileBuildingState(Runnable setup) {
		BUILDING_STATE.set(true);
		try {
			setup.run();
		} finally {
			BUILDING_STATE.set(false);
		}
	}

	public static VoxelShape internFace(VoxelShape face) {
		return BUILDING_STATE.get() ? intern(face) : face;
	}

	public static VoxelShape intern(VoxelShape shape) {
		// The game compares these two by identity.
		if (shape == null || shape == Shapes.block() || shape == Shapes.empty()) return shape;
		Class<?> type = shape.getClass();
		// Only types whose behaviour is fully described by the key.
		if (type != ArrayVoxelShape.class && type != CubeVoxelShape.class && type != SliceShape.class) return shape;
		VoxelShape existing = SHAPES.putIfAbsent(Key.of(shape), shape);
		return existing == null ? shape : existing;
	}

	public static boolean[] intern(boolean[] flags) {
		Boolean[] boxed = new Boolean[flags.length];
		Arrays.setAll(boxed, i -> flags[i]);
		return FLAGS.computeIfAbsent(List.of(boxed), key -> flags);
	}

	public static VoxelShape[] intern(VoxelShape[] faces) {
		return FACE_ARRAYS.computeIfAbsent(new IdentityKey(faces), key -> faces);
	}

	/**
	 * Everything a shape's behaviour depends on. The first and last full cells are included because
	 * slices take them from their parent, so they do not always follow from the cells.
	 */
	private record Key(Class<?> type, long[] data, int hash) {
		static Key of(VoxelShape shape) {
			DiscreteVoxelShape cells = ((ShapeAccess) shape).kestrel$cells();
			int sizeX = cells.getXSize(), sizeY = cells.getYSize(), sizeZ = cells.getZSize();
			int cellCount = sizeX * sizeY * sizeZ;
			DoubleList[] coords = new DoubleList[3];
			int length = 12 + (cellCount + 63) / 64;
			for (Direction.Axis axis : Direction.Axis.values()) {
				coords[axis.ordinal()] = shape.getCoords(axis);
				length += coords[axis.ordinal()].size();
			}

			long[] data = new long[length];
			int at = 0;
			data[at++] = sizeX;
			data[at++] = sizeY;
			data[at++] = sizeZ;
			for (Direction.Axis axis : Direction.Axis.values()) {
				DoubleList list = coords[axis.ordinal()];
				data[at++] = list.size();
				data[at++] = cells.firstFull(axis);
				data[at++] = cells.lastFull(axis);
				for (int i = 0; i < list.size(); i++) data[at++] = Double.doubleToRawLongBits(list.getDouble(i));
			}
			int bit = 0;
			for (int x = 0; x < sizeX; x++) {
				for (int y = 0; y < sizeY; y++) {
					for (int z = 0; z < sizeZ; z++, bit++) {
						if (cells.isFull(x, y, z)) data[at + (bit >> 6)] |= 1L << bit;
					}
				}
			}
			return new Key(shape.getClass(), data, 31 * shape.getClass().hashCode() + Arrays.hashCode(data));
		}

		@Override
		public boolean equals(Object other) {
			return other instanceof Key key && hash == key.hash && type == key.type && Arrays.equals(data, key.data);
		}

		@Override
		public int hashCode() {
			return hash;
		}
	}

	private record IdentityKey(VoxelShape[] shapes) {
		@Override
		public boolean equals(Object other) {
			if (!(other instanceof IdentityKey key) || shapes.length != key.shapes.length) return false;
			for (int i = 0; i < shapes.length; i++) if (shapes[i] != key.shapes[i]) return false;
			return true;
		}

		@Override
		public int hashCode() {
			int hash = 1;
			for (VoxelShape shape : shapes) hash = 31 * hash + System.identityHashCode(shape);
			return hash;
		}
	}
}
