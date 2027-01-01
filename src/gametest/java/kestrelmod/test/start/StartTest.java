package kestrelmod.test.start;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import kestrelmod.Kestrel;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * Creates worlds and opens them again in the normal game, without the lockstep of client tests, and measures every step.
 * KESTREL_START=5 gradlew runStartTest
 */
public final class StartTest implements ClientModInitializer {
	private static final long[] SEEDS = {11, 42, 1234, 777, 90210, 31337, 2468, 555};
	private final Map<String, Map<String, List<Integer>>> times = new LinkedHashMap<>();
	private final String run = Long.toString(System.currentTimeMillis(), 36);
	private int rounds, opened, ticksPlayed;
	private boolean opening, leaving, fast;

	@Override
	public void onInitializeClient() {
		if (System.getenv("KESTREL_START") == null) return;
		rounds = Integer.parseInt(System.getenv("KESTREL_START"));
		if (System.getenv("KESTREL_START_PROFILE") != null) {
			StartTimes.sampler = new StepSampler();
			StartTimes.sampler.start();
		}
		ClientTickEvents.END_CLIENT_TICK.register(this::tick);
	}

	private void tick(Minecraft mc) {
		if (mc.level == null) {
			if (opening || mc.gui.overlay() != null || !(mc.gui.screen() instanceof TitleScreen)) return;
			leaving = false;
			if (opened == rounds * 4 + 2) {
				opening = true;
				report();
				if (StartTimes.sampler != null) StartTimes.sampler.report(rounds * 2);
				mc.stop();
				return;
			}
			opening = true;
			ticksPlayed = 0;
			// Not from within this tick, like a click.
			mc.schedule(() -> open(mc));
		} else if (!leaving && StartTimes.steps().containsKey("playing") && ++ticksPlayed == 20) {
			record();
			leaving = true;
			opening = false;
			opened++;
			mc.schedule(() -> {
				StartTimes.click("leaving");
				mc.disconnectFromWorld(Component.literal("done"));
				StartTimes.reached("left");
				int ms = StartTimes.steps().get("left");
				if (opened > 2) times.computeIfAbsent("leaving" + (fast ? ", on" : ", off"), k -> new LinkedHashMap<>()).computeIfAbsent("left", k -> new ArrayList<>()).add(ms);
			});
		}
	}

	private void open(Minecraft mc) {
		// Every seed with the feature on and off, in changing order. The first world only warms up.
		int world = opened / 2, round = (world + 1) / 2;
		fast = world % 2 == round % 2;
		Kestrel.CONFIG.fastWorldStart = fast;
		String id = "start-" + run + "-" + world;
		String on = fast ? ", on" : ", off";
		StartTimes.click((opened < 2 ? "first " : "") + (opened % 2 == 0 ? "new world" : "saved world") + on);
		if (opened % 2 == 0) {
			LevelSettings settings = new LevelSettings(id, GameType.SURVIVAL, LevelSettings.DifficultySettings.DEFAULT, true, WorldDataConfiguration.DEFAULT);
			mc.createWorldOpenFlows().createFreshLevel(id, settings, new WorldOptions(SEEDS[round % SEEDS.length], true, false),
					WorldPresets::createNormalWorldDimensions, mc.gui.screen());
		} else {
			mc.createWorldOpenFlows().openWorld(id, () -> {
				throw new AssertionError("could not open " + id);
			});
		}
	}

	private void record() {
		Map<String, Integer> steps = StartTimes.steps();
		boolean warmUp = opened < 2;
		String kind = (opened % 2 == 0 ? "new world" : "saved world") + (fast ? ", on" : ", off");
		Kestrel.LOGGER.info("[START] {}{}: {}", kind, warmUp ? " (first, not counted)" : "", steps);
		if (warmUp) return;
		steps.forEach((step, ms) -> times.computeIfAbsent(kind, k -> new LinkedHashMap<>()).computeIfAbsent(step, k -> new ArrayList<>()).add(ms));
	}

	private void report() {
		times.forEach((kind, steps) -> steps.forEach((step, all) -> {
			Collections.sort(all);
			Kestrel.LOGGER.info("[START] median {}: {} ms {} {}", kind, all.get(all.size() / 2), step, all);
		}));
	}
}
