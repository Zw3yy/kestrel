package kestrelmod;

import java.nio.file.Path;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Kestrel implements ModInitializer {
	public static final String MOD_ID = "kestrel";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("kestrel.properties");
	/** What the player chose, as in the file. */
	public static final KestrelConfig SETTINGS = KestrelConfig.load(FILE);
	/** What is in use. */
	public static final KestrelConfig CONFIG = SETTINGS.active();

	@Override
	public void onInitialize() {
		LOGGER.info("Kestrel ready: occlusionCulling={}, mergeXpOrbs={}, unfocusedFps={}, fastHud={}",
				CONFIG.occlusionCulling, CONFIG.mergeXpOrbs, CONFIG.unfocusedFps, CONFIG.fastHud);
	}

	/** Call this after changing {@link #SETTINGS}. */
	public static void saveSettings() {
		SETTINGS.save(FILE);
		SETTINGS.applyTo(CONFIG);
	}
}
