package kestrelmod.test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import jdk.jfr.Recording;
import jdk.jfr.consumer.RecordedFrame;
import jdk.jfr.consumer.RecordingFile;
import kestrelmod.Kestrel;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

/** Frame times and a CPU profile for a hidden, a normal and a very busy HUD. */
final class HudBenchmark {
	private HudBenchmark() {
	}

	static void run(ClientGameTestContext context, TestSingleplayerContext world) {
		var server = world.getServer();
		server.runCommand("gamemode survival @a");
		server.runCommand("tp @a 0.5 -60 0.5 0 -90"); // Look at the sky, so the world costs little.
		String[] items = {"diamond_sword", "stone", "torch", "oak_stairs", "bow", "bread", "golden_apple", "water_bucket", "shield"};
		for (int i = 0; i < 36; i++) server.runCommand("item replace entity @a container." + i + " with " + items[i % 9] + " " + (i % 9 == 1 || i % 9 == 2 ? 64 : 1));
		context.runOnClient(mc -> {
			mc.options.framerateLimit().set(260);
			mc.options.inactivityFpsLimit().set(InactivityFpsLimit.MINIMIZED); // No AFK limit.
			mc.options.enableVsync().set(false);
			mc.getFramerateLimitTracker().setFramerateLimit(260);
		});
		context.waitTicks(100);

		context.runOnClient(mc -> setHudHidden(mc, true));
		measure(context, "hidden", 100);
		context.runOnClient(mc -> setHudHidden(mc, false));
		measure(context, "normal", 100);

		server.runCommand("scoreboard objectives add kestrel dummy \"Kestrel\"");
		server.runCommand("scoreboard objectives setdisplay sidebar kestrel");
		for (int i = 0; i < 15; i++) server.runCommand("scoreboard players set Player_number_" + i + " kestrel " + i * 137);
		context.runOnClient(mc -> {
			for (int i = 0; i < 100; i++) mc.player.sendSystemMessage(Component.literal("Chat message number " + i + " with some words to draw"));
		});
		measure(context, "chat+scoreboard", 60);
		context.runOnClient(mc -> mc.debugEntries.setOverlayVisible(true));
		measure(context, "chat+scoreboard+F3", 200);
		context.takeScreenshot("hud-busy");
		context.runOnClient(mc -> mc.debugEntries.setOverlayVisible(false));
		context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		measure(context, "inventory", 100);
		context.takeScreenshot("hud-inventory");
		context.setScreen(() -> null);
	}

	/** Alternates the feature on and off, so both see the same scene and the same warm-up. */
	private static void measure(ClientGameTestContext context, String name, int ticks) {
		if ("hud-profile".equals(System.getenv("KESTREL_BENCH"))) {
			profile(context, name, ticks);
			return;
		}
		if (name.equals("hidden")) return;
		context.waitTicks(40);
		context.runOnClient(mc -> HudTimer.begin());
		context.waitTicks(100);
		Kestrel.LOGGER.info("[HUD] {}: {}", name, context.computeOnClient(mc -> HudTimer.end()));
	}

	private static void profile(ClientGameTestContext context, String name, int ticks) {
		context.waitTicks(30);
		List<Long> samples = new ArrayList<>();
		try (Recording recording = new Recording()) {
			recording.enable("jdk.ExecutionSample").withPeriod(Duration.ofMillis(1));
			recording.start();
			for (int i = 0; i < ticks; i++) {
				context.waitTick();
				samples.add(context.computeOnClient(Minecraft::getFrameTimeNs));
			}
			recording.stop();
			Collections.sort(samples);
			Kestrel.LOGGER.info("[HUD] {}: median {} us, p90 {} us, {} fps", name, samples.get(ticks / 2) / 1000,
					samples.get(ticks * 9 / 10) / 1000, context.computeOnClient(Minecraft::getFps));
			Path file = Files.createTempFile("kestrel", ".jfr");
			recording.dump(file);
			report(file);
			Files.delete(file);
		} catch (IOException e) {
			throw new AssertionError(e);
		}
	}

	private static void report(Path file) throws IOException {
		Map<String, Integer> self = new HashMap<>(), inclusive = new HashMap<>();
		int total = 0;
		for (var event : RecordingFile.readAllEvents(file)) {
			if (!event.getEventType().getName().equals("jdk.ExecutionSample") || event.getStackTrace() == null) continue;
			if (event.getThread("sampledThread") == null || !"Render thread".equals(event.getThread("sampledThread").getJavaName())) continue;
			total++;
			Set<String> seen = new HashSet<>();
			boolean top = true;
			for (RecordedFrame frame : event.getStackTrace().getFrames()) {
				String type = frame.getMethod().getType().getName();
				String method = type.substring(type.lastIndexOf('.') + 1) + "." + frame.getMethod().getName();
				if (top) self.merge(method, 1, Integer::sum);
				top = false;
				if (type.contains(".gui.") || type.contains("GameRenderer") || type.contains("StagedVertexBuffer") || type.contains("StringSplitter") || type.contains(".debug.")) {
					if (seen.add(method)) inclusive.merge(method, 1, Integer::sum);
				}
			}
		}
		Kestrel.LOGGER.info("[HUD]   {} samples. self: {}", total, top(self, total, 10));
		Kestrel.LOGGER.info("[HUD]   inclusive: {}", top(inclusive, total, 24));
	}

	private static String top(Map<String, Integer> counts, int total, int limit) {
		return counts.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(limit)
				.map(e -> e.getKey() + " " + Math.round(e.getValue() * 1000.0 / Math.max(1, total)) / 10.0 + "%")
				.reduce((a, b) -> a + ", " + b).orElse("none");
	}

	private static void setHudHidden(Minecraft mc, boolean hidden) {
		try {
			var field = mc.gui.hud.getClass().getDeclaredField("isHidden");
			field.setAccessible(true);
			field.setBoolean(mc.gui.hud, hidden);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}
}
