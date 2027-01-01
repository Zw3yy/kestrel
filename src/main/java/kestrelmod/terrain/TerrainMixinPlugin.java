package kestrelmod.terrain;

import kestrelmod.Feature;
import kestrelmod.FeatureMixinPlugin;

public final class TerrainMixinPlugin extends FeatureMixinPlugin {
	public TerrainMixinPlugin() {
		super("Fast terrain", Feature.FAST_TERRAIN);
	}
}
