package kestrelmod.test.logic;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;
import kestrelmod.Kestrel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Asks thousands of random collision questions with and without Kestrel. Sits on 0,0,0, where section keys change sign. */
public final class CollisionFuzz {
	private static final int QUESTIONS = 60_000;
	private static final String[] ENTITIES = {"cow", "zombie", "oak_boat", "shulker", "minecart", "chicken", "experience_orb", "oak_chest_boat", "happy_ghast", "armor_stand"};

	@GameTest(maxTicks = 400, setupTicks = 100)
	public void collisionsAreUnchanged(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		boolean before = Kestrel.CONFIG.fastCollisions;
		Random random = new Random(7);
		for (int x = -3; x < 3; x++) for (int z = -3; z < 3; z++) level.getChunk(x, z);

		List<BlockState> states = new ArrayList<>();
		for (Block block : BuiltInRegistries.BLOCK) {
			if (!block.defaultBlockState().hasBlockEntity()) states.addAll(block.getStateDefinition().getPossibleStates());
		}
		// Each region has its own mix: only plain blocks, everything, or almost nothing.
		for (BlockPos pos : BlockPos.betweenClosed(-24, -20, -24, 23, 20, 23)) {
			int region = Math.floorMod((pos.getX() >> 4) * 7 + (pos.getY() >> 4) * 3 + (pos.getZ() >> 4), 4);
			BlockState state = Blocks.AIR.defaultBlockState();
			if (region == 0 && random.nextInt(3) == 0) state = random.nextBoolean() ? Blocks.STONE.defaultBlockState() : Blocks.OAK_SLAB.defaultBlockState();
			if (region == 1 && random.nextInt(4) == 0) state = states.get(random.nextInt(states.size()));
			if (region == 2 && random.nextInt(60) == 0) state = Blocks.OAK_FENCE.defaultBlockState();
			level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
		}

		List<Entity> entities = new ArrayList<>();
		for (int i = 0; i < 400; i++) {
			EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(ENTITIES[i % ENTITIES.length]));
			Entity entity = type.create(level, EntitySpawnReason.COMMAND);
			entity.setPos(random.nextDouble() * 44 - 22, random.nextDouble() * 38 - 19, random.nextDouble() * 44 - 22);
			if (level.addFreshEntity(entity)) entities.add(entity);
		}

		int[] hits = new int[5];
		try {
			for (int i = 0; i < QUESTIONS; i++) {
				Entity entity = entities.get(random.nextInt(entities.size()));
				Vec3 corner = new Vec3(random.nextDouble() * 44 - 22, random.nextDouble() * 38 - 19, random.nextDouble() * 44 - 22);
				// Many real boxes touch block borders exactly.
				if (i % 3 == 0) corner = new Vec3(Math.floor(corner.x), Math.floor(corner.y), Math.floor(corner.z));
				double size = i % 50 == 0 ? 20 : i % 7 == 0 ? 4 : 1.2;
				AABB box = new AABB(corner, corner.add(random.nextDouble() * size, random.nextDouble() * size, random.nextDouble() * size));
				Vec3 movement = new Vec3(random.nextGaussian() * 0.5, i % 5 == 0 ? 0 : random.nextGaussian() * 0.5, i % 4 == 0 ? 0 : random.nextGaussian() * 0.5);
				Entity source = i % 9 == 0 ? null : entity;
				AABB start = entity.getDimensions(entity.getPose()).makeBoundingBox(corner);

				hits[0] += compare(level, "blocks", box, () -> describe(level.getBlockCollisions(source, box)));
				hits[1] += compare(level, "solid entities", box, () -> describe(level.getEntityCollisions(source, box)));
				hits[2] += compare(level, "entities", box, () -> new ArrayList<>(level.getEntities(source, box)));
				hits[3] += compare(level, "support", box, () -> level.findSupportingBlock(entity, box).map(List::of).orElse(List.of()));
				hits[4] += compare(level, "movement", start, () -> {
					Vec3 result = Entity.collideBoundingBox(entity, movement, start, level, level.getEntityCollisions(entity, start.expandTowards(movement)));
					return result.equals(movement) ? List.of() : List.of(result, level.collidesWithSuffocatingBlock(entity, box));
				});
			}
		} finally {
			Kestrel.CONFIG.fastCollisions = before;
			entities.forEach(Entity::discard);
		}

		Kestrel.LOGGER.info("[FUZZ] {} questions of each kind gave equal answers. Not empty: {} blocks, {} solid entities, {} entities, {} support, {} movement",
				QUESTIONS, hits[0], hits[1], hits[2], hits[3], hits[4]);
		for (int hit : hits) if (hit < 500) throw new AssertionError("too few answers with anything in them");
		helper.succeed();
	}

	private static int compare(ServerLevel level, String kind, AABB box, Supplier<List<?>> question) {
		Kestrel.CONFIG.fastCollisions = false;
		List<?> vanilla = question.get();
		Kestrel.CONFIG.fastCollisions = true;
		List<?> kestrel = question.get();
		if (!vanilla.equals(kestrel)) {
			Kestrel.LOGGER.error("[FUZZ] {} in {}:\n  vanilla {}\n  kestrel {}", kind, box, vanilla, kestrel);
			throw new AssertionError("collisions differ: " + kind);
		}
		return vanilla.isEmpty() ? 0 : 1;
	}

	private static List<Object> describe(Iterable<VoxelShape> shapes) {
		List<Object> boxes = new ArrayList<>();
		for (VoxelShape shape : shapes) boxes.add(shape.toAabbs());
		return boxes;
	}
}
