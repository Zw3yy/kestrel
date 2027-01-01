package kestrelmod;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Settings from config/kestrel.properties. */
public final class KestrelConfig {
	/** Skip drawing mobs, items and block entities that are fully behind solid blocks. */
	public volatile boolean occlusionCulling = true;
	/** Let all nearby XP orbs of equal value merge, instead of about 1 pair in 40. */
	public volatile boolean mergeXpOrbs = true;
	/** Reuse text layout, find HUD layers faster and refresh F3 values 20 times per second. */
	public volatile boolean fastHud = true;
	/** Share duplicate block shapes and model parts, and use smaller locks in chunks. */
	public volatile boolean reduceMemory = true;
	/** Find collisions with blocks and entities faster. Changes nothing about how things move. */
	public volatile boolean fastCollisions = true;
	/** Work out the power of redstone wire faster. Changes neither the result nor the order of updates. */
	public volatile boolean fastRedstone = true;
	/** Look up every block only once per explosion. Destroys the same blocks and does the same damage. */
	public volatile boolean fastExplosions = true;
	/** Less repeated work when mobs look for paths, beds and workstations. They make the same decisions. */
	public volatile boolean fastMobAi = true;
	/** Less repeated work while new terrain is made. The terrain is the same. */
	public volatile boolean fastTerrain = true;
	/** Terrain does not have to wait for slow searches in saved regions. */
	public volatile boolean fastChunkLoading = true;
	/** New worlds open sooner: no waiting for a save right after loading, and the first chunks start earlier. */
	public volatile boolean fastWorldStart = true;
	/** FPS cap while the window is visible but not focused. 0 turns it off. */
	public volatile int unfocusedFps = 30;

	public static KestrelConfig load(Path file) {
		KestrelConfig config = new KestrelConfig();
		Properties properties = new Properties();

		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file)) {
				properties.load(reader);
			} catch (IOException | IllegalArgumentException e) {
				Kestrel.LOGGER.warn("Could not read {}, using defaults", file, e);
				return config;
			}
		}

		boolean complete = properties.containsKey("unfocusedFps");
		for (Feature feature : Feature.values()) {
			feature.set(config, readBoolean(properties, feature.key, feature.isOn(config)));
			complete &= properties.containsKey(feature.key);
		}
		config.unfocusedFps = readFps(properties, "unfocusedFps", config.unfocusedFps);

		// Also after an update, so that new settings can be found in the file.
		if (!complete) config.save(file);
		return config;
	}

	/** What is really used: these settings, without the features that another installed mod takes care of. */
	KestrelConfig active() {
		KestrelConfig active = new KestrelConfig();
		for (Feature feature : Feature.values()) {
			String other = feature.isOn(this) ? feature.leftTo() : null;
			if (other != null) Kestrel.LOGGER.info("Leaving {} to {}", feature.key, other);
			feature.set(active, feature.isOn(this) && other == null);
		}
		active.unfocusedFps = unfocusedFpsLeftTo() == null ? unfocusedFps : 0;

		// For testing: -Dkestrel.reduceMemory=false
		if ("false".equals(System.getProperty("kestrel.reduceMemory"))) active.reduceMemory = false;
		return active;
	}

	/** The name of an installed mod that limits the FPS instead, or null. */
	public static String unfocusedFpsLeftTo() {
		return Feature.firstInstalled("dynamic_fps");
	}

	/** Changes what can be changed while the game runs. The rest waits for a restart. */
	void applyTo(KestrelConfig active) {
		for (Feature feature : Feature.values()) {
			if (!feature.needsRestart) feature.set(active, feature.isOn(this) && feature.leftTo() == null);
		}
		if (unfocusedFpsLeftTo() == null) active.unfocusedFps = unfocusedFps;
	}

	void save(Path file) {
		Properties properties = new Properties();
		for (Feature feature : Feature.values()) properties.setProperty(feature.key, Boolean.toString(feature.isOn(this)));
		properties.setProperty("unfocusedFps", Integer.toString(unfocusedFps));

		try {
			Files.createDirectories(file.toAbsolutePath().getParent());
			try (Writer writer = Files.newBufferedWriter(file)) {
				properties.store(writer, "Kestrel settings. Restart the game to apply. unfocusedFps=0 turns that limit off.");
			}
		} catch (IOException e) {
			Kestrel.LOGGER.warn("Could not write {}", file, e);
		}
	}

	private static boolean readBoolean(Properties properties, String key, boolean fallback) {
		String value = properties.getProperty(key, "").trim();
		if (value.equalsIgnoreCase("true")) return true;
		if (value.equalsIgnoreCase("false")) return false;
		return fallback;
	}

	private static int readFps(Properties properties, String key, int fallback) {
		try {
			return Math.max(0, Integer.parseInt(properties.getProperty(key, "").trim()));
		} catch (NumberFormatException e) {
			return fallback;
		}
	}
}
