package kestrelmod;

import java.util.List;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Leaves the mixins of a feature out entirely when it is turned off, or when another mod already does the same job. */
public abstract class FeatureMixinPlugin implements IMixinConfigPlugin {
	private final String name;
	private final boolean enabled;

	protected FeatureMixinPlugin(String name, boolean wanted, String... otherMods) {
		this.name = name;
		boolean enabled = wanted;
		for (String mod : otherMods) enabled &= !FabricLoader.getInstance().isModLoaded(mod);
		this.enabled = enabled;
	}

	@Override
	public final boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		return enabled;
	}

	@Override
	public final void onLoad(String mixinPackage) {
		Kestrel.LOGGER.info("{}: {}", name, enabled);
	}

	@Override
	public String getRefMapperConfig() {
		return null;
	}

	@Override
	public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
	}

	@Override
	public List<String> getMixins() {
		return null;
	}

	@Override
	public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}

	@Override
	public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}
}
