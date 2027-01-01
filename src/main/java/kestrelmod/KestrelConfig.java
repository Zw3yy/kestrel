package kestrelmod;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Settings from config/kestrel.properties, read once at startup. */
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

		config.occlusionCulling = readBoolean(properties, "occlusionCulling", config.occlusionCulling);
		config.mergeXpOrbs = readBoolean(properties, "mergeXpOrbs", config.mergeXpOrbs);
		config.fastHud = readBoolean(properties, "fastHud", config.fastHud);
		config.reduceMemory = readBoolean(properties, "reduceMemory", config.reduceMemory);
		config.fastCollisions = readBoolean(properties, "fastCollisions", config.fastCollisions);
		config.fastRedstone = readBoolean(properties, "fastRedstone", config.fastRedstone);
		config.fastExplosions = readBoolean(properties, "fastExplosions", config.fastExplosions);
		config.fastMobAi = readBoolean(properties, "fastMobAi", config.fastMobAi);
		config.fastTerrain = readBoolean(properties, "fastTerrain", config.fastTerrain);
		config.fastChunkLoading = readBoolean(properties, "fastChunkLoading", config.fastChunkLoading);
		config.unfocusedFps = readFps(properties, "unfocusedFps", config.unfocusedFps);

		if (!Files.exists(file)) config.save(file);

		// For testing: -Dkestrel.reduceMemory=false
		if ("false".equals(System.getProperty("kestrel.reduceMemory"))) config.reduceMemory = false;
		return config;
	}

	private void save(Path file) {
		Properties properties = new Properties();
		properties.setProperty("occlusionCulling", Boolean.toString(occlusionCulling));
		properties.setProperty("mergeXpOrbs", Boolean.toString(mergeXpOrbs));
		properties.setProperty("fastHud", Boolean.toString(fastHud));
		properties.setProperty("reduceMemory", Boolean.toString(reduceMemory));
		properties.setProperty("fastCollisions", Boolean.toString(fastCollisions));
		properties.setProperty("fastRedstone", Boolean.toString(fastRedstone));
		properties.setProperty("fastExplosions", Boolean.toString(fastExplosions));
		properties.setProperty("fastMobAi", Boolean.toString(fastMobAi));
		properties.setProperty("fastTerrain", Boolean.toString(fastTerrain));
		properties.setProperty("fastChunkLoading", Boolean.toString(fastChunkLoading));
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
