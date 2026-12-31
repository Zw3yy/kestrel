package kestrelmod.explosion;

import kestrelmod.FeatureMixinPlugin;
import kestrelmod.Kestrel;

public final class ExplosionMixinPlugin extends FeatureMixinPlugin {
	public ExplosionMixinPlugin() {
		super("Fast explosions", Kestrel.CONFIG.fastExplosions, "lithium");
	}
}
