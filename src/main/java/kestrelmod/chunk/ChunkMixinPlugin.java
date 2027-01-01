package kestrelmod.chunk;

import kestrelmod.FeatureMixinPlugin;
import kestrelmod.Kestrel;

public final class ChunkMixinPlugin extends FeatureMixinPlugin {
	public ChunkMixinPlugin() {
		super("Fast chunk loading", Kestrel.CONFIG.fastChunkLoading, "c2me");
	}
}
