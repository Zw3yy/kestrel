package kestrelmod.memory;

import kestrelmod.Feature;
import kestrelmod.FeatureMixinPlugin;

public final class MemoryMixinPlugin extends FeatureMixinPlugin {
	public MemoryMixinPlugin() {
		super("Memory savings", Feature.REDUCE_MEMORY);
	}
}
