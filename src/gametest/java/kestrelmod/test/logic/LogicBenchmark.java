package kestrelmod.test.logic;

import java.util.Arrays;
import kestrelmod.Kestrel;

/** Times the scenes with Kestrel's game logic changes on and off, taking turns. */
final class LogicBenchmark {
	private static final int ROUNDS = 5;

	interface Player {
		double microsPerTick(Scene scene, boolean kestrel);
	}

	private LogicBenchmark() {
	}

	static void run(String only, Player player) {
		for (Scene scene : Scene.all()) {
			if (only != null && !only.equals(scene.name())) continue;
			player.microsPerTick(scene, true);
			player.microsPerTick(scene, false);
			double[] on = new double[ROUNDS], off = new double[ROUNDS];
			for (int i = 0; i < ROUNDS; i++) {
				if (i % 2 == 0) on[i] = player.microsPerTick(scene, true);
				off[i] = player.microsPerTick(scene, false);
				if (i % 2 == 1) on[i] = player.microsPerTick(scene, true);
			}
			Arrays.sort(on);
			Arrays.sort(off);
			Kestrel.LOGGER.info(String.format("[BENCH] %-9s vanilla %.0f us/tick (%.0f-%.0f), kestrel %.0f (%.0f-%.0f), %+.0f%%", scene.name(),
					off[ROUNDS / 2], off[0], off[ROUNDS - 1], on[ROUNDS / 2], on[0], on[ROUNDS - 1], (on[ROUNDS / 2] / off[ROUNDS / 2] - 1) * 100));
		}
	}
}
