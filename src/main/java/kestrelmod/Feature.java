package kestrelmod;

import java.util.function.Predicate;
import net.fabricmc.loader.api.FabricLoader;

/** Everything that can be turned on and off, and the mods that already do the same job. */
public enum Feature {
	OCCLUSION_CULLING("occlusionCulling", false, c -> c.occlusionCulling, (c, on) -> c.occlusionCulling = on, "entityculling"),
	FAST_HUD("fastHud", false, c -> c.fastHud, (c, on) -> c.fastHud = on, "immediatelyfast"),
	MERGE_XP_ORBS("mergeXpOrbs", false, c -> c.mergeXpOrbs, (c, on) -> c.mergeXpOrbs = on, "clumps"),
	REDUCE_MEMORY("reduceMemory", true, c -> c.reduceMemory, (c, on) -> c.reduceMemory = on, "ferritecore"),
	FAST_TERRAIN("fastTerrain", true, c -> c.fastTerrain, (c, on) -> c.fastTerrain = on, "c2me"),
	FAST_CHUNK_LOADING("fastChunkLoading", true, c -> c.fastChunkLoading, (c, on) -> c.fastChunkLoading = on, "c2me"),
	FAST_WORLD_START("fastWorldStart", true, c -> c.fastWorldStart, (c, on) -> c.fastWorldStart = on, "ksyxis"),
	FAST_MOB_AI("fastMobAi", true, c -> c.fastMobAi, (c, on) -> c.fastMobAi = on, "lithium"),
	FAST_COLLISIONS("fastCollisions", true, c -> c.fastCollisions, (c, on) -> c.fastCollisions = on, "lithium"),
	FAST_REDSTONE("fastRedstone", true, c -> c.fastRedstone, (c, on) -> c.fastRedstone = on, "lithium", "alternate-current"),
	FAST_EXPLOSIONS("fastExplosions", true, c -> c.fastExplosions, (c, on) -> c.fastExplosions = on, "lithium");

	/** Its name in the settings file. */
	public final String key;
	/** Part of the game's code is only changed at startup, and only for features that are on. */
	public final boolean needsRestart;
	private final Predicate<KestrelConfig> getter;
	private final Setter setter;
	private final String[] otherMods;

	Feature(String key, boolean needsRestart, Predicate<KestrelConfig> getter, Setter setter, String... otherMods) {
		this.key = key;
		this.needsRestart = needsRestart;
		this.getter = getter;
		this.setter = setter;
		this.otherMods = otherMods;
	}

	public boolean isOn(KestrelConfig config) {
		return getter.test(config);
	}

	public void set(KestrelConfig config, boolean on) {
		setter.set(config, on);
	}

	/** The name of an installed mod that does this instead, or null. */
	public String leftTo() {
		return firstInstalled(otherMods);
	}

	static String firstInstalled(String... mods) {
		for (String mod : mods) {
			var found = FabricLoader.getInstance().getModContainer(mod);
			if (found.isPresent()) return found.get().getMetadata().getName();
		}
		return null;
	}

	private interface Setter {
		void set(KestrelConfig config, boolean on);
	}
}
