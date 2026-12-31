package kestrelmod.mixin.terrain;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.Set;
import kestrelmod.Kestrel;
import kestrelmod.terrain.SurfaceRules;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import net.minecraft.world.level.levelgen.material.condition.BiomeCondition;
import net.minecraft.world.level.levelgen.material.condition.ConditionEvaluator;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(BiomeCondition.class)
abstract class BiomeConditionMixin {
	@Shadow
	@Final
	private HolderSet<Biome> biomes;

	@Shadow
	private boolean canNeverMatch(Set<Holder<Biome>> possibleBiomes) {
		throw new AssertionError();
	}

	@Shadow
	private boolean willAlwaysMatch(Set<Holder<Biome>> possibleBiomes) {
		throw new AssertionError();
	}

	/** The same decision as vanilla, but in a form that the rules around it recognize. */
	@WrapMethod(method = "compile")
	private ConditionEvaluator kestrel$known(MaterialRuleContext context, Operation<ConditionEvaluator> original) {
		Set<Holder<Biome>> biomes = Kestrel.CONFIG.fastTerrain ? context.possibleBiomes() : null;
		if (biomes != null) {
			if (canNeverMatch(biomes)) return SurfaceRules.NEVER;
			if (willAlwaysMatch(biomes)) return SurfaceRules.ALWAYS;
		}
		if (!Kestrel.CONFIG.fastTerrain) return original.call(context);
		return new SurfaceRules.InBiomes(context, this.biomes);
	}
}
