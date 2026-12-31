package kestrelmod.ai;

import java.util.Optional;

/** The sections of one chunk that hold points of interest, from bottom to top. Most chunks have none. */
public final class SectionColumn {
	private static final Object[] NONE = {};

	private Object[] sections = NONE;
	private int known;

	/** Only while the storage puts a section, so this is never changed by reading. */
	public void set(int index, int height, Optional<?> section, boolean first) {
		if (first) known++;
		if (section.isEmpty() && sections == NONE) return;
		if (sections == NONE) sections = new Object[height];
		sections[index] = section.orElse(null);
	}

	boolean isLoaded(int height) {
		return known == height;
	}

	/** Entries can be null. */
	Object[] sections() {
		return sections;
	}

	/** Implemented by section storages. */
	public interface Storage {
		SectionColumn kestrel$column(long chunk);
	}
}
