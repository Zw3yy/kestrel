package kestrelmod.test.logic;

/** While active, "random" seeds handed out on the server thread repeat in the same order on every run. */
public final class FixedSeeds {
	private static Thread thread;
	private static long next;

	private FixedSeeds() {
	}

	static void start(long seed) {
		next = seed;
		thread = Thread.currentThread();
	}

	static void stop() {
		thread = null;
	}

	public static boolean active() {
		return Thread.currentThread() == thread;
	}

	public static long next() {
		next = next * 6364136223846793005L + 1442695040888963407L;
		return next;
	}
}
