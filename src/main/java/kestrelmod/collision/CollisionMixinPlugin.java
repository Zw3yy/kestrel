package kestrelmod.collision;

import kestrelmod.FeatureMixinPlugin;
import kestrelmod.Kestrel;

public final class CollisionMixinPlugin extends FeatureMixinPlugin {
	public CollisionMixinPlugin() {
		super("Fast collisions", Kestrel.CONFIG.fastCollisions, "lithium");
	}
}
