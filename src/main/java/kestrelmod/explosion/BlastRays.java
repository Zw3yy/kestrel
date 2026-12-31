package kestrelmod.explosion;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

/**
 * Finds the blocks that an explosion destroys. The same 1352 rays as vanilla, with the same random numbers
 * and rounding, but every block is looked up once per explosion instead of once per step. Blocks are added
 * in the same order, because drops and fire depend on it.
 */
public final class BlastRays {
	/** Larger explosions are not from vanilla, and would need a lot of memory here. */
	private static final float MAX_RADIUS = 10.0F;
	private static final double[] STEPS = steps();

	private static final byte UNKNOWN = 0, KNOWN = 1, ADDED = 2, OUTSIDE = 3;

	private final ServerExplosion explosion;
	private final ServerLevel level;
	private final ExplosionDamageCalculator calculator;
	private final Set<BlockPos> result = new HashSet<>();
	private final int minX, minY, minZ, size;
	/** Only used if a modded block has negative resistance, which lets rays leave the area. Never remembered. */
	private final int spare;
	private final byte[] status;
	private final float[] cost;
	private final BlockState[] states;

	private BlastRays(ServerExplosion explosion, ExplosionDamageCalculator calculator) {
		this.explosion = explosion;
		this.level = explosion.level();
		this.calculator = calculator;
		// Without any resistance, a ray loses 0.225 of at most 1.3 radii per step of 0.3 blocks.
		int reach = Mth.ceil(explosion.radius() * 1.3F / 0.225F * 0.3F) + 2;
		Vec3 center = explosion.center();
		size = 2 * reach + 1;
		minX = Mth.floor(center.x) - reach;
		minY = Mth.floor(center.y) - reach;
		minZ = Mth.floor(center.z) - reach;
		spare = size * size * size;
		status = new byte[spare + 1];
		cost = new float[status.length];
		states = new BlockState[status.length];
	}

	/** Null if this explosion might have rules that change while it is calculated. */
	public static Set<BlockPos> calculate(ServerExplosion explosion, ExplosionDamageCalculator calculator, Entity source) {
		if (!(explosion.radius() > 0.0F && explosion.radius() <= MAX_RADIUS)) return null;
		if (!isVanilla(calculator) || source != null && !isVanilla(source)) return null;
		BlastRays rays = new BlastRays(explosion, calculator);
		rays.run();
		return rays.result;
	}

	private static boolean isVanilla(Object object) {
		return object.getClass().getName().startsWith("net.minecraft.");
	}

	private void run() {
		Vec3 center = explosion.center();
		RandomSource random = level.getRandom();
		float radius = explosion.radius();
		for (int ray = 0; ray < STEPS.length; ray += 3) {
			double stepX = STEPS[ray], stepY = STEPS[ray + 1], stepZ = STEPS[ray + 2];
			float power = radius * (0.7F + random.nextFloat() * 0.6F);
			double x = center.x, y = center.y, z = center.z;

			while (power > 0.0F) {
				int blockX = Mth.floor(x), blockY = Mth.floor(y), blockZ = Mth.floor(z);
				int dx = blockX - minX, dy = blockY - minY, dz = blockZ - minZ;
				int index = dx < 0 || dy < 0 || dz < 0 || dx >= size || dy >= size || dz >= size ? spare : (dy * size + dz) * size + dx;
				if (index == spare) status[spare] = UNKNOWN;
				byte known = status[index];
				if (known == UNKNOWN) known = lookUp(index, blockX, blockY, blockZ);
				if (known == OUTSIDE) break;

				power -= cost[index];
				if (known == KNOWN && power > 0.0F) {
					BlockPos pos = new BlockPos(blockX, blockY, blockZ);
					if (calculator.shouldBlockExplode(explosion, level, pos, states[index], power)) {
						result.add(pos);
						status[index] = ADDED;
					}
				}

				x += stepX;
				y += stepY;
				z += stepZ;
				power -= 0.22500001F;
			}
		}
	}

	private byte lookUp(int index, int x, int y, int z) {
		BlockPos pos = new BlockPos(x, y, z);
		BlockState state = level.getBlockState(pos);
		FluidState fluid = level.getFluidState(pos);
		if (!level.isInWorldBounds(pos)) return status[index] = OUTSIDE;

		states[index] = state;
		Optional<Float> resistance = calculator.getBlockExplosionResistance(explosion, level, pos, state, fluid);
		cost[index] = resistance.isPresent() ? (resistance.get() + 0.3F) * 0.3F : 0.0F;
		return status[index] = KNOWN;
	}

	/** The movement per step of each ray, calculated exactly like vanilla does. */
	private static double[] steps() {
		double[] steps = new double[1352 * 3];
		int i = 0;
		for (int xx = 0; xx < 16; xx++) {
			for (int yy = 0; yy < 16; yy++) {
				for (int zz = 0; zz < 16; zz++) {
					if (xx != 0 && xx != 15 && yy != 0 && yy != 15 && zz != 0 && zz != 15) continue;
					double x = xx / 15.0F * 2.0F - 1.0F;
					double y = yy / 15.0F * 2.0F - 1.0F;
					double z = zz / 15.0F * 2.0F - 1.0F;
					double length = Math.sqrt(x * x + y * y + z * z);
					x /= length;
					y /= length;
					z /= length;
					steps[i++] = x * 0.3F;
					steps[i++] = y * 0.3F;
					steps[i++] = z * 0.3F;
				}
			}
		}
		return steps;
	}
}
