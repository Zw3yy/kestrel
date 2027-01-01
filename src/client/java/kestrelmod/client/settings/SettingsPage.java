package kestrelmod.client.settings;

import java.util.ArrayList;
import java.util.List;
import kestrelmod.Feature;
import kestrelmod.Kestrel;
import kestrelmod.KestrelConfig;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Shows what the player chose, and says so when another mod does the work instead. Needs Cloth Config. */
public final class SettingsPage {
	private static final String PREFIX = "kestrel.settings.";

	private SettingsPage() {
	}

	public static Screen create(Screen parent) {
		ConfigBuilder builder = ConfigBuilder.create()
				.setParentScreen(parent)
				.setTitle(Component.translatable(PREFIX + "title"))
				.setSavingRunnable(Kestrel::saveSettings);
		ConfigCategory category = builder.getOrCreateCategory(Component.translatable(PREFIX + "category"));
		ConfigEntryBuilder entries = builder.entryBuilder();
		KestrelConfig settings = Kestrel.SETTINGS, defaults = new KestrelConfig();

		for (Feature feature : Feature.values()) {
			String other = feature.leftTo();
			var entry = entries.startBooleanToggle(Component.translatable(PREFIX + feature.key), feature.isOn(settings))
					.setDefaultValue(feature.isOn(defaults))
					.setTooltip(tooltip(feature.key, feature.needsRestart, other))
					.setYesNoTextSupplier(on -> text(on, other))
					.setSaveConsumer(on -> feature.set(settings, on));
			// With the other mod installed, nothing changes either way.
			if (feature.needsRestart && other == null) entry.requireRestart();
			category.addEntry(entry.build());
		}

		category.addEntry(entries.startIntField(Component.translatable(PREFIX + "unfocusedFps"), settings.unfocusedFps)
				.setDefaultValue(defaults.unfocusedFps)
				.setMin(0)
				.setTooltip(tooltip("unfocusedFps", false, KestrelConfig.unfocusedFpsLeftTo()))
				.setSaveConsumer(fps -> settings.unfocusedFps = fps)
				.build());
		return builder.build();
	}

	private static Component text(boolean on, String other) {
		if (!on) return CommonComponents.OPTION_OFF.copy().withStyle(ChatFormatting.RED);
		return other == null ? CommonComponents.OPTION_ON.copy().withStyle(ChatFormatting.GREEN)
				: Component.translatable(PREFIX + "leftTo", other).withStyle(ChatFormatting.YELLOW);
	}

	private static Component[] tooltip(String key, boolean needsRestart, String other) {
		List<Component> lines = new ArrayList<>();
		lines.add(Component.translatable(PREFIX + key + ".tooltip"));
		if (other != null) lines.add(Component.translatable(PREFIX + "leftTo.tooltip", other).withStyle(ChatFormatting.YELLOW));
		else if (needsRestart) lines.add(Component.translatable(PREFIX + "restart").withStyle(ChatFormatting.GRAY));
		return lines.toArray(Component[]::new);
	}
}
