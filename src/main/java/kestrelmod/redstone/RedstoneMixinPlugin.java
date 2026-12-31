package kestrelmod.redstone;

import kestrelmod.FeatureMixinPlugin;
import kestrelmod.Kestrel;

public final class RedstoneMixinPlugin extends FeatureMixinPlugin {
	public RedstoneMixinPlugin() {
		super("Fast redstone", Kestrel.CONFIG.fastRedstone, "lithium", "alternate-current");
	}
}
