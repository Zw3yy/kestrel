package kestrelmod.start;

import kestrelmod.Kestrel;

public final class SpawnChunks {
	/**
	 * The loading screen closes when the player's own chunk is drawn. That takes the 8 chunks around it,
	 * and those can only be sent when the chunks around them are complete too.
	 */
	private static final int NEEDED_RADIUS = 2;

	private SpawnChunks() {
	}

	/** How many chunks in each direction a joining player waits for. The others follow while playing. */
	public static int radius(int vanilla) {
		return Kestrel.CONFIG.fastWorldStart ? Math.min(vanilla, NEEDED_RADIUS) : vanilla;
	}
}
