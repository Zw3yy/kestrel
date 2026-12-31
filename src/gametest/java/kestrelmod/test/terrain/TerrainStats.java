package kestrelmod.test.terrain;

import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.LongAdder;

/** Filled by the test mixins from the world generation threads. */
public final class TerrainStats {
	public static final LongAdder SINGLE_THREAD_NANOS = new LongAdder();
	public static final LongAdder CHECKED_READS = new LongAdder();
	public static final AtomicReference<String> WRONG_READ = new AtomicReference<>();
	/** Compares every single read with vanilla's way. */
	public static volatile boolean checkReads;

	private TerrainStats() {
	}
}
