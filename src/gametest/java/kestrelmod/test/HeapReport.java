package kestrelmod.test;

import com.sun.management.HotSpotDiagnosticMXBean;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.management.ObjectName;
import kestrelmod.Kestrel;

/** Writes a histogram of live objects, taken after a full garbage collection. */
final class HeapReport {
	private HeapReport() {
	}

	/** Full dump of live objects, for offline analysis. */
	static void dump(String name) {
		try {
			Files.deleteIfExists(Path.of(name + ".hprof"));
			ManagementFactory.getPlatformMXBean(HotSpotDiagnosticMXBean.class).dumpHeap(Path.of(name + ".hprof").toAbsolutePath().toString(), true);
		} catch (IOException e) {
			throw new AssertionError(e);
		}
	}

	static void write(String name) {
		try {
			String histogram = (String) ManagementFactory.getPlatformMBeanServer().invoke(
					new ObjectName("com.sun.management:type=DiagnosticCommand"), "gcClassHistogram",
					new Object[] {new String[0]}, new String[] {String[].class.getName()});
			Files.writeString(Path.of(name + ".txt"), histogram);
			String total = histogram.lines().filter(line -> line.startsWith("Total")).findFirst().orElse("?");
			Kestrel.LOGGER.info("[TEST] live heap ({}): {}", name, total.replaceAll("\\s+", " "));
		} catch (Exception e) {
			throw new AssertionError(e);
		}
	}
}
