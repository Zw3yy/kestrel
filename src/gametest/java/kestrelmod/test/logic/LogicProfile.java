package kestrelmod.test.logic;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.LongSupplier;
import jdk.jfr.Recording;
import jdk.jfr.consumer.RecordedFrame;
import jdk.jfr.consumer.RecordingFile;
import kestrelmod.Kestrel;

/** Shows where a scene's game ticks spend their time. */
final class LogicProfile {
	private LogicProfile() {
	}

	static void run(String name, LongSupplier scene) {
		try (Recording recording = new Recording()) {
			recording.enable("jdk.ExecutionSample").withPeriod(Duration.ofMillis(1));
			recording.start();
			long micros = scene.getAsLong();
			recording.stop();
			Path file = Files.createTempFile("kestrel", ".jfr");
			recording.dump(file);
			report(name, micros, file);
			Files.delete(file);
		} catch (IOException e) {
			throw new AssertionError(e);
		}
	}

	private static void report(String name, long micros, Path file) throws IOException {
		Map<String, Integer> self = new HashMap<>(), inclusive = new HashMap<>();
		int total = 0;
		for (var event : RecordingFile.readAllEvents(file)) {
			if (!event.getEventType().getName().equals("jdk.ExecutionSample") || event.getStackTrace() == null) continue;
			var frames = event.getStackTrace().getFrames();
			int end = 0;
			while (end < frames.size() && !frames.get(end).getMethod().getName().equals("timedTick")) end++;
			if (end == frames.size()) continue;
			total++;
			Set<String> seen = new HashSet<>();
			for (int i = 0; i < end; i++) {
				String method = name(frames.get(i));
				if (i == 0) self.merge(method, 1, Integer::sum);
				if (seen.add(method)) inclusive.merge(method, 1, Integer::sum);
			}
		}
		Kestrel.LOGGER.info("[PROFILE] {}: {} us/tick, {} samples", name, micros, total);
		Kestrel.LOGGER.info("[PROFILE]   self: {}", top(self, total, 14));
		Kestrel.LOGGER.info("[PROFILE]   inclusive: {}", top(inclusive, total, 45));
	}

	private static String name(RecordedFrame frame) {
		String type = frame.getMethod().getType().getName();
		return type.substring(type.lastIndexOf('.') + 1) + "." + frame.getMethod().getName();
	}

	private static String top(Map<String, Integer> counts, int total, int limit) {
		return counts.entrySet().stream().filter(e -> !e.getKey().contains("ambda") && !e.getKey().startsWith("0x"))
				.sorted((a, b) -> b.getValue() - a.getValue()).limit(limit)
				.map(e -> e.getKey() + " " + Math.round(e.getValue() * 1000.0 / Math.max(1, total)) / 10.0 + "%")
				.reduce((a, b) -> a + ", " + b).orElse("none");
	}
}
