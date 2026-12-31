package kestrelmod.terrain;

import kestrelmod.FeatureMixinPlugin;
import kestrelmod.Kestrel;

public final class TerrainMixinPlugin extends FeatureMixinPlugin {
	public TerrainMixinPlugin() {
		super("Fast terrain", Kestrel.CONFIG.fastTerrain, "c2me");
	}
}
