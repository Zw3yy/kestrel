package kestrelmod.collision;

import kestrelmod.Feature;
import kestrelmod.FeatureMixinPlugin;

public final class CollisionMixinPlugin extends FeatureMixinPlugin {
	public CollisionMixinPlugin() {
		super("Fast collisions", Feature.FAST_COLLISIONS);
	}
}
