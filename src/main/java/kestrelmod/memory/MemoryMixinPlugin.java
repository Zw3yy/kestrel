package kestrelmod.memory;

import java.util.List;
import java.util.Set;
import kestrelmod.Kestrel;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Leaves the memory mixins out entirely when they are turned off or FerriteCore is installed. */
public final class MemoryMixinPlugin implements IMixinConfigPlugin {
	private static final boolean ENABLED = Kestrel.CONFIG.reduceMemory && !FabricLoader.getInstance().isModLoaded("ferritecore");

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		return ENABLED;
	}

	@Override
	public void onLoad(String mixinPackage) {
		Kestrel.LOGGER.info("Memory savings: {}", ENABLED);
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
