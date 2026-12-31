package kestrelmod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Kestrel implements ModInitializer {
	public static final String MOD_ID = "kestrel";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	public static final KestrelConfig CONFIG = KestrelConfig.load(FabricLoader.getInstance().getConfigDir().resolve("kestrel.properties"));

	@Override
	public void onInitialize() {
		// Step aside when a dedicated mod already does the same job.
		if (yieldTo("entityculling", CONFIG.occlusionCulling)) CONFIG.occlusionCulling = false;
		if (yieldTo("clumps", CONFIG.mergeXpOrbs)) CONFIG.mergeXpOrbs = false;
		if (yieldTo("dynamic_fps", CONFIG.unfocusedFps > 0)) CONFIG.unfocusedFps = 0;
		if (yieldTo("immediatelyfast", CONFIG.fastHud)) CONFIG.fastHud = false;

		LOGGER.info("Kestrel ready: occlusionCulling={}, mergeXpOrbs={}, unfocusedFps={}, fastHud={}",
				CONFIG.occlusionCulling, CONFIG.mergeXpOrbs, CONFIG.unfocusedFps, CONFIG.fastHud);
	}

	private static boolean yieldTo(String otherMod, boolean enabled) {
		if (!enabled || !FabricLoader.getInstance().isModLoaded(otherMod)) return false;
		LOGGER.info("Found {}, turning off Kestrel's equivalent feature", otherMod);
		return true;
	}
}
