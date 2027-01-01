package kestrelmod.test.start;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import kestrelmod.Kestrel;

/** Looks at the main threads every few milliseconds and counts which methods they are in, for every step. */
final class StepSampler extends Thread {
	private static final int EVERY_MS = 4;
	private final Map<String, Map<String, Integer>> seen = new HashMap<>();
	private final Map<String, Integer> samples = new HashMap<>();
	private volatile String step;

	StepSampler() {
		super("Kestrel start sampler");
		setDaemon(true);
	}

	/** Null while nothing is measured. */
	void step(String step) {
		this.step = step;
	}

	@Override
	public void run() {
		while (true) {
			try {
				Thread.sleep(EVERY_MS);
			} catch (InterruptedException e) {
				return;
			}
			String now = step;
			if (now == null) continue;
			Set<Thread> threads = Thread.getAllStackTraces().keySet();
			for (Thread thread : threads) {
				if (!thread.getName().equals("Server thread") && !thread.getName().equals("Render thread")) continue;
				String key = now + " | " + thread.getName();
				synchronized (this) {
					samples.merge(key, 1, Integer::sum);
					Map<String, Integer> methods = seen.computeIfAbsent(key, k -> new HashMap<>());
					Set<String> once = new HashSet<>();
					for (StackTraceElement frame : thread.getStackTrace()) {
						String name = frame.getClassName();
						if (once.add(name.substring(name.lastIndexOf('.') + 1) + "." + frame.getMethodName())) {
							methods.merge(name.substring(name.lastIndexOf('.') + 1) + "." + frame.getMethodName(), 1, Integer::sum);
						}
					}
				}
			}
		}
	}

	synchronized void report(int opens) {
		samples.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
			if (entry.getValue() * EVERY_MS / opens < 40) return;
			List<Map.Entry<String, Integer>> methods = new ArrayList<>(seen.get(entry.getKey()).entrySet());
			methods.sort(Map.Entry.<String, Integer>comparingByValue().reversed());
			StringBuilder line = new StringBuilder();
			for (var method : methods.subList(0, Math.min(45, methods.size()))) {
				int percent = method.getValue() * 100 / entry.getValue();
				if (percent < 8) break;
				line.append("\n      ").append(percent).append("% ").append(method.getKey());
			}
			Kestrel.LOGGER.info("[PROFILE] {} ({} samples){}", entry.getKey(), entry.getValue(), line);
		});
	}
}
