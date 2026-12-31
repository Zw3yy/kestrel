package kestrelmod.ai;

import kestrelmod.FeatureMixinPlugin;
import kestrelmod.Kestrel;

public final class AiMixinPlugin extends FeatureMixinPlugin {
	public AiMixinPlugin() {
		super("Fast mob AI", Kestrel.CONFIG.fastMobAi, "lithium");
	}
}
