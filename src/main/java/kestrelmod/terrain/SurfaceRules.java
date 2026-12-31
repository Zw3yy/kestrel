package kestrelmod.terrain;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import net.minecraft.world.level.levelgen.material.condition.ConditionEvaluator;
import net.minecraft.world.level.levelgen.material.rule.BlockRule;
import net.minecraft.world.level.levelgen.material.rule.RuleEvaluator;

/**
 * Vanilla knows which biomes a chunk has when it prepares the rules for surface blocks, but keeps asking the rules
 * of all other biomes for every block. Here they are left out. No rule has side effects, so the answers stay the same.
 */
public final class SurfaceRules {
	public static final ConditionEvaluator ALWAYS = () -> true;
	public static final ConditionEvaluator NEVER = () -> false;
	/** A rule that never has an answer. */
	public static final RuleEvaluator NOTHING = (x, y, z) -> null;

	private SurfaceRules() {
	}

	public static RuleEvaluator sequence(List<RuleEvaluator> rules) {
		List<RuleEvaluator> useful = new ArrayList<>();
		for (RuleEvaluator rule : rules) {
			if (rule == NOTHING) continue;
			if (rule instanceof Sequence inner) useful.addAll(List.of(inner.rules));
			else useful.add(rule);
			// This one always has an answer, so nothing after it is ever asked.
			if (useful.getLast() instanceof BlockRule) break;
		}
		if (useful.isEmpty()) return NOTHING;
		return useful.size() == 1 ? useful.getFirst() : new Sequence(useful.toArray(RuleEvaluator[]::new));
	}

	/** Neighbouring blocks mostly have the same biome. Made anew for every chunk and used by one thread. */
	public static final class InBiomes implements ConditionEvaluator {
		private final MaterialRuleContext context;
		private final HolderSet<Biome> biomes;
		private Holder<Biome> last;
		private boolean contained;

		public InBiomes(MaterialRuleContext context, HolderSet<Biome> biomes) {
			this.context = context;
			this.biomes = biomes;
		}

		@Override
		public boolean test() {
			Holder<Biome> biome = context.getBiome();
			if (biome != last) {
				contained = biomes.contains(biome);
				last = biome;
			}
			return contained;
		}
	}

	private static final class Sequence implements RuleEvaluator {
		private final RuleEvaluator[] rules;

		private Sequence(RuleEvaluator[] rules) {
			this.rules = rules;
		}

		@Override
		public BlockState tryApply(int x, int y, int z) {
			for (RuleEvaluator rule : rules) {
				BlockState state = rule.tryApply(x, y, z);
				if (state != null) return state;
			}
			return null;
		}
	}
}
