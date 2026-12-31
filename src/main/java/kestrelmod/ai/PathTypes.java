package kestrelmod.ai;

import net.minecraft.world.level.pathfinder.PathType;

/**
 * Remembers for each block state how mobs can walk on it. Vanilla goes through a list of tags every time.
 * Everything is forgotten when tags change.
 */
public final class PathTypes {
	/** One object per path type. A block state points to one, which is only valid while its table is the current one. */
	public record Entry(PathType type, Table table) {
	}

	public static final class Table {
		private final Entry[] entries;

		private Table() {
			PathType[] types = PathType.values();
			entries = new Entry[types.length];
			for (PathType type : types) entries[type.ordinal()] = new Entry(type, this);
		}

		public Entry entry(PathType type) {
			return entries[type.ordinal()];
		}
	}

	/** Implemented by block states. */
	public interface Holder {
		Entry kestrel$pathType();

		void kestrel$setPathType(Entry entry);
	}

	private static volatile Table table = new Table();

	private PathTypes() {
	}

	public static Table table() {
		return table;
	}

	public static void forget() {
		table = new Table();
	}
}
