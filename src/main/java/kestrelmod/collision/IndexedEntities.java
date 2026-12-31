package kestrelmod.collision;

import java.util.List;

/** Direct access to the lists inside a ClassInstanceMultiMap. */
public interface IndexedEntities<T> {
	List<T> kestrel$all();

	/** Null if this class was never searched for before. */
	List<T> kestrel$existing(Class<?> type);
}
