package kestrelmod.memory;

import kestrelmod.FeatureMixinPlugin;
import kestrelmod.Kestrel;

public final class MemoryMixinPlugin extends FeatureMixinPlugin {
	public MemoryMixinPlugin() {
		super("Memory savings", Kestrel.CONFIG.reduceMemory, "ferritecore");
	}
}
