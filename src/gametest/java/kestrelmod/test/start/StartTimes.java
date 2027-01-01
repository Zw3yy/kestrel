package kestrelmod.test.start;

import java.util.LinkedHashMap;
import java.util.Map;

/** When each step of opening a world was first reached, in milliseconds after the click. */
public final class StartTimes {
	private static long start;
	private static final Map<String, Integer> STEPS = new LinkedHashMap<>();

	static StepSampler sampler;
	private static String kind;

	private StartTimes() {
	}

	static synchronized void click(String kind) {
		StartTimes.kind = kind;
		STEPS.clear();
		start = System.nanoTime();
		sample("click");
	}

	private static void sample(String step) {
		if (sampler != null) sampler.step(step == null ? null : kind + " | after " + step);
	}

	public static synchronized void reached(String step) {
		if (STEPS.putIfAbsent(step, (int) ((System.nanoTime() - start) / 1_000_000)) == null) sample(step.equals("playing") || step.equals("left") ? null : step);
	}

	static synchronized Map<String, Integer> steps() {
		return new LinkedHashMap<>(STEPS);
	}
}
