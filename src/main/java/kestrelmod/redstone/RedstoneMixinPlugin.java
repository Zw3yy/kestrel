package kestrelmod.redstone;

import java.util.List;
import java.util.Set;
import kestrelmod.Kestrel;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Lithium and Alternate Current rewrite the same code, so this is left out entirely when one is installed. */
public final class RedstoneMixinPlugin implements IMixinConfigPlugin {
	private static final boolean ENABLED = Kestrel.CONFIG.fastRedstone
			&& !FabricLoader.getInstance().isModLoaded("lithium") && !FabricLoader.getInstance().isModLoaded("alternate-current");

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		return ENABLED;
	}

	@Override
	public void onLoad(String mixinPackage) {
		Kestrel.LOGGER.info("Fast redstone: {}", ENABLED);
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
