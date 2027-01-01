package kestrelmod.chunk;

import kestrelmod.Feature;
import kestrelmod.FeatureMixinPlugin;

public final class ChunkMixinPlugin extends FeatureMixinPlugin {
	public ChunkMixinPlugin() {
		super("Fast chunk loading", Feature.FAST_CHUNK_LOADING);
	}
}
