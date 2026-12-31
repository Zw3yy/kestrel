package kestrelmod.test;

import java.util.Arrays;
import kestrelmod.Kestrel;

/** Times only the HUD code, switching the feature every frame so both modes see the same conditions. */
public final class HudTimer {
	private static final long[][] SAMPLES = new long[2][20_000];
	private static final int[] COUNT = new int[2];
	private static volatile boolean running;
	private static long frame, start, spent;

	private HudTimer() {
	}

	static void begin() {
		COUNT[0] = COUNT[1] = 0;
		running = true;
	}

	/** Median and mean microseconds, without and with the feature. */
	static String end() {
		running = false;
		Kestrel.CONFIG.fastHud = true;
		String[] text = new String[2];
		double[] median = new double[2];
		for (int mode = 0; mode < 2; mode++) {
			long[] sorted = Arrays.copyOf(SAMPLES[mode], COUNT[mode]);
			Arrays.sort(sorted);
			median[mode] = sorted[sorted.length / 2] / 1000.0;
			// Leave out the slowest 1%, which is garbage collection and other interruptions.
			double mean = Arrays.stream(sorted, 0, sorted.length * 99 / 100).average().orElse(0) / 1000;
			text[mode] = String.format("median %.1f mean %.1f us (%d frames)", median[mode], mean, sorted.length);
		}
		return "off " + text[0] + ", on " + text[1] + String.format(", change %+.1f%%", (median[1] / median[0] - 1) * 100);
	}

	public static void extractStarts() {
		if (!running) return;
		frame++;
		Kestrel.CONFIG.fastHud = (frame & 1) == 1;
		start = System.nanoTime();
	}

	public static void extractEnds() {
		if (running) spent = System.nanoTime() - start;
	}

	public static void renderStarts() {
		if (running) start = System.nanoTime();
	}

	public static void renderEnds() {
		if (!running || spent == 0) return;
		int mode = Kestrel.CONFIG.fastHud ? 1 : 0;
		if (COUNT[mode] < SAMPLES[mode].length) SAMPLES[mode][COUNT[mode]++] = spent + System.nanoTime() - start;
		spent = 0;
	}
}
