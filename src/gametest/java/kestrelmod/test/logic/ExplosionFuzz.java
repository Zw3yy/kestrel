package kestrelmod.test.logic;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import kestrelmod.Kestrel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.SimpleExplosionDamageCalculator;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Compares which blocks explosions destroy, in which order, and how exposed entities are, with and without Kestrel. */
public final class ExplosionFuzz {
	private static final String[] SOURCES = {"tnt", "creeper", "wither_skull", "tnt_minecart", "end_crystal"};

	@GameTest(maxTicks = 400)
	public void explosionsAreUnchanged(GameTestHelper helper) throws ReflectiveOperationException {
		ServerLevel level = helper.getLevel();
		Random random = new Random(5);
		for (int x = -12; x < -5; x++) for (int z = -3; z < 3; z++) level.getChunk(x, z);

		List<BlockState> anything = new ArrayList<>();
		for (Block block : BuiltInRegistries.BLOCK) anything.addAll(block.getStateDefinition().getPossibleStates());
		BlockState[] common = {Blocks.STONE.defaultBlockState(), Blocks.DIRT.defaultBlockState(), Blocks.OAK_PLANKS.defaultBlockState(), Blocks.WATER.defaultBlockState(),
				Blocks.OBSIDIAN.defaultBlockState(), Blocks.RAIL.defaultBlockState(), Blocks.OAK_FENCE.defaultBlockState(), Blocks.NETHER_PORTAL.defaultBlockState()};
		int[] layers = {level.getMinY(), 0, level.getMaxY() - 31};
		Method calculate = ServerExplosion.class.getDeclaredMethod("calculateExplodedPositions");
		calculate.setAccessible(true);

		boolean before = Kestrel.CONFIG.fastExplosions;
		int explosions = 0, destroyed = 0, exposures = 0, partly = 0;
		try {
			for (int bottom : layers) {
				BlockPos from = new BlockPos(-176, bottom, -32), to = new BlockPos(-113, bottom + 31, 31);
				for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
					// From open air in the west to solid in the east.
					BlockState state = Blocks.AIR.defaultBlockState();
					if (random.nextInt(64) < pos.getX() + 176) state = random.nextInt(8) == 0 ? anything.get(random.nextInt(anything.size())) : common[random.nextInt(random.nextBoolean() ? 3 : common.length)];
					level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
				}

				for (int i = 0; i < 500; i++) {
					Vec3 center = point(random, bottom);
					if (i % 5 == 0) center = Vec3.atCenterOf(BlockPos.containing(center));
					if (i % 7 == 0) center = Vec3.atLowerCornerOf(BlockPos.containing(center));
					if (i % 2 == 1) center = aimAtBorder(random, center);
					Entity source = i % 6 == 5 ? null : create(level, SOURCES[i % 6], center);
					if (source instanceof WitherSkull skull) skull.setDangerous(random.nextBoolean());
					if (source instanceof MinecartTNT cart && random.nextBoolean()) cart.primeFuse(null);
					ExplosionDamageCalculator calculator = switch (i % 4) {
						case 0 -> new SimpleExplosionDamageCalculator(random.nextBoolean(), true, Optional.empty(), Optional.empty());
						case 1 -> PrimedTnt.USED_PORTAL_DAMAGE_CALCULATOR;
						default -> null;
					};
					// 12 is above the limit for the fast way.
					float radius = i % 40 == 0 ? 12.0F : i % 3 == 0 ? 4.0F : 0.3F + random.nextFloat() * 9.7F;
					ServerExplosion explosion = new ServerExplosion(level, source, null, calculator, center, radius, false, Explosion.BlockInteraction.DESTROY);
					long seed = random.nextLong();

					Kestrel.CONFIG.fastExplosions = false;
					level.getRandom().setSeed(seed);
					List<?> vanilla = (List<?>) calculate.invoke(explosion);
					int vanillaRandom = level.getRandom().nextInt();
					Kestrel.CONFIG.fastExplosions = true;
					level.getRandom().setSeed(seed);
					List<?> kestrel = (List<?>) calculate.invoke(explosion);
					if (!vanilla.equals(kestrel)) {
						throw new AssertionError("destroyed blocks differ: " + source + " radius " + radius + " at " + center + ", " + vanilla.size() + " and " + kestrel.size());
					}
					if (level.getRandom().nextInt() != vanillaRandom) throw new AssertionError("different number of random numbers used");
					explosions++;
					destroyed += vanilla.size();
				}

				String[] targets = {"cow", "tnt", "item", "ghast", "chicken", "iron_golem", "oak_boat", "armor_stand"};
				for (int i = 0; i < 6000; i++) {
					Vec3 center = point(random, bottom);
					Vec3 near = center.add(random.nextGaussian() * 3, random.nextGaussian() * 3, random.nextGaussian() * 3);
					if (i % 11 == 0) near = Vec3.atBottomCenterOf(BlockPos.containing(near));
					if (i % 97 == 0) near = center;
					Entity target = create(level, targets[i % targets.length], near);
					Kestrel.CONFIG.fastExplosions = false;
					float vanilla = ServerExplosion.getSeenPercent(center, target);
					Kestrel.CONFIG.fastExplosions = true;
					float kestrel = ServerExplosion.getSeenPercent(center, target);
					if (vanilla != kestrel) throw new AssertionError("exposure differs: " + target + " from " + center + ": vanilla " + vanilla + ", kestrel " + kestrel);
					exposures++;
					if (vanilla > 0 && vanilla < 1) partly++;
				}
			}
		} finally {
			Kestrel.CONFIG.fastExplosions = before;
			for (int bottom : layers) {
				for (BlockPos pos : BlockPos.betweenClosed(-176, bottom, -32, -113, bottom + 31, 31)) {
					level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
				}
			}
		}
		Kestrel.LOGGER.info("[FUZZ] {} explosions destroy the same {} blocks in the same order, {} exposures are equal, {} of them partial", explosions, destroyed, exposures, partly);
		if (destroyed < 20_000 || partly < 1000) throw new AssertionError("too little happened");
		helper.succeed();
	}

	/** Moves the center so that one ray lands on a block border in all directions, where the smallest rounding difference shows. */
	private static Vec3 aimAtBorder(Random random, Vec3 center) {
		int[] cell = {random.nextInt(16), random.nextInt(16), random.nextInt(16)};
		cell[random.nextInt(3)] = random.nextBoolean() ? 0 : 15;
		double x = cell[0] / 15.0F * 2.0F - 1.0F, y = cell[1] / 15.0F * 2.0F - 1.0F, z = cell[2] / 15.0F * 2.0F - 1.0F;
		double length = Math.sqrt(x * x + y * y + z * z);
		int steps = 2 + random.nextInt(8);
		double dx = 0, dy = 0, dz = 0;
		for (int i = 0; i < steps; i++) {
			dx += x / length * 0.3F;
			dy += y / length * 0.3F;
			dz += z / length * 0.3F;
		}
		return new Vec3(Math.floor(center.x) - dx, Math.floor(center.y) - dy, Math.floor(center.z) - dz);
	}

	private static Vec3 point(Random random, int bottom) {
		return new Vec3(-170 + random.nextDouble() * 52, bottom + random.nextDouble() * 32, -26 + random.nextDouble() * 52);
	}

	private static Entity create(ServerLevel level, String type, Vec3 pos) {
		Entity entity = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(type)).create(level, EntitySpawnReason.COMMAND);
		entity.setPos(pos);
		return entity;
	}
}
