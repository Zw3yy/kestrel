package kestrelmod.start;

import kestrelmod.Feature;
import kestrelmod.FeatureMixinPlugin;

public final class StartMixinPlugin extends FeatureMixinPlugin {
	public StartMixinPlugin() {
		super("Fast world start", Feature.FAST_WORLD_START);
	}
}
