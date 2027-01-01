package kestrelmod.test;

import com.terraformersmc.modmenu.api.ModMenuApi;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import kestrelmod.Feature;
import kestrelmod.Kestrel;
import kestrelmod.KestrelConfig;
import me.shedaniel.clothconfig2.api.AbstractConfigEntry;
import me.shedaniel.clothconfig2.gui.AbstractConfigScreen;
import me.shedaniel.clothconfig2.gui.entries.BooleanListEntry;
import me.shedaniel.clothconfig2.gui.entries.TextFieldListEntry;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Opens the page like Mod Menu does, presses the buttons and saves. Only with -PwithSettingsPage. */
final class SettingsPageTest {
	static void run(ClientGameTestContext context) {
		Path file = FabricLoader.getInstance().getConfigDir().resolve("kestrel.properties");
		String before = read(file);
		List<Boolean> active = states(Kestrel.CONFIG), chosen = states(Kestrel.SETTINGS);
		try {
			context.setScreen(() -> ModMenuApi.createModsScreen(null));
			context.waitTicks(20);
			context.takeScreenshot("mods");
			open(context);
			context.takeScreenshot("settings");
			context.getInput().setCursorPos(context.computeOnClient(mc -> mc.getWindow().getScreenWidth()) * 0.2, context.computeOnClient(mc -> mc.getWindow().getScreenHeight()) * 0.45);
			context.waitTicks(3);
			context.takeScreenshot("settings-tooltip");

			// Saving without changes must not turn anything off, not even what another mod does instead.
			save(context);
			check(states(Kestrel.SETTINGS).equals(chosen) && states(Kestrel.CONFIG).equals(active), "saving changed something");

			for (Feature feature : Feature.values()) {
				boolean was = feature.isOn(Kestrel.SETTINGS), used = feature.isOn(Kestrel.CONFIG);
				open(context);
				press(context, feature);
				check(feature.isOn(Kestrel.SETTINGS) == was, feature + " changed before saving");
				boolean asks = context.computeOnClient(mc -> ((AbstractConfigScreen) mc.gui.screen()).isRequiresRestart());
				save(context);
				check(feature.isOn(Kestrel.SETTINGS) == !was, feature + " was not saved");
				check(read(file).contains(feature.key + "=" + !was), feature + " is not in the file");
				boolean expected = feature.leftTo() != null ? used : feature.needsRestart ? used : !was;
				check(feature.isOn(Kestrel.CONFIG) == expected, feature + " is " + !expected + " in the game");
				check(asks == (feature.needsRestart && feature.leftTo() == null), feature + " asks for a restart: " + asks);
				for (Feature other : Feature.values()) {
					if (other != feature) check(other.isOn(Kestrel.SETTINGS) == chosen.get(other.ordinal()), other + " changed with " + feature);
				}
				feature.set(Kestrel.SETTINGS, was);
				Kestrel.saveSettings();
			}
			int fps = Kestrel.SETTINGS.unfocusedFps, usedFps = Kestrel.CONFIG.unfocusedFps;
			open(context);
			typeFps(context, "-5");
			check(context.computeOnClient(mc -> entry(mc.gui.screen(), "unfocusedFps").getConfigError().isPresent()), "-5 FPS was accepted");
			typeFps(context, "17");
			save(context);
			check(Kestrel.SETTINGS.unfocusedFps == 17 && read(file).contains("unfocusedFps=17"), "FPS were not saved");
			check(Kestrel.CONFIG.unfocusedFps == (KestrelConfig.unfocusedFpsLeftTo() == null ? 17 : usedFps), "wrong FPS in the game");
			Kestrel.SETTINGS.unfocusedFps = fps;
			Kestrel.saveSettings();
			Kestrel.LOGGER.info("[KESTREL-TEST] settings page: {} switches work, left to other mods: {}", Feature.values().length,
					java.util.Arrays.stream(Feature.values()).filter(f -> f.leftTo() != null).map(f -> f.key + " to " + f.leftTo()).toList());
		} finally {
			write(file, before);
			context.setScreen(() -> null);
		}
	}

	private static void open(ClientGameTestContext context) {
		context.setScreen(() -> {
			Screen screen = null;
			for (ModMenuApi api : FabricLoader.getInstance().getEntrypoints("modmenu", ModMenuApi.class)) {
				if (api.getClass().getName().startsWith("kestrelmod.")) screen = api.getModConfigScreenFactory().create(null);
			}
			check(screen != null, "Mod Menu has no page for Kestrel");
			return screen;
		});
		context.waitTicks(3);
	}

	private static void press(ClientGameTestContext context, Feature feature) {
		context.runOnClient(mc -> {
			button((BooleanListEntry) entry(mc.gui.screen(), feature.key)).onPress(null);
		});
	}

	private static void typeFps(ClientGameTestContext context, String text) {
		context.runOnClient(mc -> {
			try {
				Field box = TextFieldListEntry.class.getDeclaredField("textFieldWidget");
				box.setAccessible(true);
				((EditBox) box.get(entry(mc.gui.screen(), "unfocusedFps"))).setValue(text);
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}
		});
	}

	private static AbstractConfigEntry<?> entry(Screen screen, String key) {
		String name = Component.translatable("kestrel.settings." + key).getString();
		check(!name.startsWith("kestrel."), "no text for " + key);
		List<AbstractConfigEntry<?>> found = new ArrayList<>();
		for (List<AbstractConfigEntry<?>> category : ((AbstractConfigScreen) screen).getCategorizedEntries().values()) {
			for (AbstractConfigEntry<?> entry : category) if (entry.getFieldName().getString().equals(name)) found.add(entry);
		}
		check(found.size() == 1, found.size() + " entries for " + key);
		return found.getFirst();
	}

	private static Button button(BooleanListEntry toggle) {
		try {
			Field button = BooleanListEntry.class.getDeclaredField("buttonWidget");
			button.setAccessible(true);
			return (Button) button.get(toggle);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static void save(ClientGameTestContext context) {
		context.runOnClient(mc -> ((AbstractConfigScreen) mc.gui.screen()).saveAll(false));
		context.waitTick();
	}

	private static List<Boolean> states(KestrelConfig config) {
		List<Boolean> states = new ArrayList<>();
		for (Feature feature : Feature.values()) states.add(feature.isOn(config));
		return states;
	}

	private static String read(Path file) {
		try {
			return Files.readString(file);
		} catch (IOException e) {
			throw new AssertionError(e);
		}
	}

	private static void write(Path file, String text) {
		try {
			Files.writeString(file, text);
		} catch (IOException e) {
			throw new AssertionError(e);
		}
	}

	private static void check(boolean passed, String message) {
		if (!passed) throw new AssertionError(message);
	}
}
