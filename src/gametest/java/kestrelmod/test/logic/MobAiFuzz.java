package kestrelmod.test.logic;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import kestrelmod.Kestrel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.PoiTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathTypeCache;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;

/** Compares block path types, whole paths and searches for points of interest with and without Kestrel. */
public final class MobAiFuzz {
	private static final int SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;

	private static <T> T with(boolean fast, Supplier<T> question) {
		Kestrel.CONFIG.fastMobAi = fast;
		return question.get();
	}

	@GameTest(maxTicks = 400)
	public void pathTypesAreUnchanged(GameTestHelper helper) throws ReflectiveOperationException {
		ServerLevel level = helper.getLevel();
		BlockPos pos = new BlockPos(-400, 100, 8);
		level.getChunk(pos);
		Method method = WalkNodeEvaluator.class.getDeclaredMethod("getPathTypeFromState", BlockGetter.class, BlockPos.class);
		method.setAccessible(true);
		boolean before = Kestrel.CONFIG.fastMobAi;
		Map<TagKey<Block>, List<Holder<Block>>> tags = new HashMap<>();
		BuiltInRegistries.BLOCK.getTags().forEach(tag -> tags.put(tag.key(), tag.stream().toList()));
		try {
			Map<BlockState, PathType> normal = compareStates(level, pos, method);
			// Like a data pack that makes dirt count as a fence and removes all rails.
			Map<TagKey<Block>, List<Holder<Block>>> changed = new HashMap<>(tags);
			List<Holder<Block>> fences = new ArrayList<>(tags.get(BlockTags.FENCES));
			fences.add(Blocks.DIRT.builtInRegistryHolder());
			changed.put(BlockTags.FENCES, fences);
			changed.put(BlockTags.PATHFINDING_RAILS, List.of());
			reload(changed);
			Map<BlockState, PathType> other = compareStates(level, pos, method);
			if (other.get(Blocks.DIRT.defaultBlockState()) != PathType.FENCE || other.get(Blocks.RAIL.defaultBlockState()) == PathType.RAIL) throw new AssertionError("tags did not change");
			reload(tags);
			if (!compareStates(level, pos, method).equals(normal)) throw new AssertionError("tags did not change back");
			Kestrel.LOGGER.info("[FUZZ] {} block states have equal path types ({} kinds), also after tags changed", normal.size(), EnumSet.copyOf(normal.values()).size());
		} finally {
			reload(tags);
			Kestrel.CONFIG.fastMobAi = before;
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), SILENT);
		}
		helper.succeed();
	}

	private static void reload(Map<TagKey<Block>, List<Holder<Block>>> tags) {
		BuiltInRegistries.BLOCK.prepareTagReload(new TagLoader.LoadResult<>(BuiltInRegistries.BLOCK.key(), tags)).apply();
	}

	private static Map<BlockState, PathType> compareStates(ServerLevel level, BlockPos pos, Method method) throws ReflectiveOperationException {
		Map<BlockState, PathType> types = new HashMap<>();
		for (Block block : BuiltInRegistries.BLOCK) {
			for (BlockState state : block.getStateDefinition().getPossibleStates()) {
				level.setBlock(pos, state, SILENT);
				Kestrel.CONFIG.fastMobAi = false;
				PathType vanilla = (PathType) method.invoke(null, level, pos);
				Kestrel.CONFIG.fastMobAi = true;
				// The first answer is calculated, the second remembered.
				for (int i = 0; i < 2; i++) {
					Object kestrel = method.invoke(null, level, pos);
					if (kestrel != vanilla) throw new AssertionError("path type differs: " + state + ": vanilla " + vanilla + ", kestrel " + kestrel);
				}
				types.put(state, vanilla);
			}
		}
		return types;
	}

	@GameTest(maxTicks = 400)
	public void pathsAreUnchanged(GameTestHelper helper) throws ReflectiveOperationException {
		ServerLevel level = helper.getLevel();
		Random random = new Random(11);
		BlockPos from = new BlockPos(-464, 100, -32), to = new BlockPos(-417, 111, 15);
		for (int x = -32; x < -23; x++) for (int z = -5; z < 4; z++) level.getChunk(x, z);
		List<BlockState> anything = new ArrayList<>();
		for (Block block : BuiltInRegistries.BLOCK) anything.addAll(block.getStateDefinition().getPossibleStates());
		boolean before = Kestrel.CONFIG.fastMobAi;
		int found = 0, reached = 0, nodes = 0;
		try {
			for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
				int y = pos.getY() - from.getY();
				boolean solid = y <= 1 + (pos.getX() + pos.getZ() & 15) / 6;
				BlockState state = (solid ? Blocks.STONE : Blocks.AIR).defaultBlockState();
				if (random.nextInt(14) == 0) state = anything.get(random.nextInt(anything.size()));
				level.setBlock(pos, state, SILENT);
			}
			String[] types = {"zombie", "villager", "spider", "iron_golem", "chicken", "bee", "drowned", "ravager", "frog", "strider"};
			for (int i = 0; i < 1500; i++) {
				Mob mob = (Mob) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(types[i % types.length])).create(level, EntitySpawnReason.COMMAND);
				BlockPos start = surface(level, from, random), target = surface(level, from, random);
				mob.setPos(Vec3.atBottomCenterOf(start));
				mob.setOnGround(true);
				String vanilla = with(false, () -> path(level, mob, target));
				if (!vanilla.equals(with(false, () -> path(level, mob, target)))) throw new AssertionError("vanilla itself is not repeatable for " + mob);
				String kestrel = with(true, () -> path(level, mob, target));
				if (!vanilla.equals(kestrel)) throw new AssertionError("path differs: " + mob + " to " + target + "\n vanilla " + vanilla + "\n kestrel " + kestrel);
				if (!vanilla.equals("none")) found++;
				if (vanilla.startsWith("true")) reached++;
				nodes += vanilla.split(";").length - 1;
			}
		} finally {
			Kestrel.CONFIG.fastMobAi = before;
			for (BlockPos pos : BlockPos.betweenClosed(from, to)) level.setBlock(pos, Blocks.AIR.defaultBlockState(), SILENT);
		}
		Kestrel.LOGGER.info("[FUZZ] 1500 path searches are equal: {} found a path, {} reached the target, {} steps", found, reached, nodes);
		if (found < 500 || reached < 200) throw new AssertionError("too few paths");
		helper.succeed();
	}

	private static BlockPos surface(ServerLevel level, BlockPos from, Random random) {
		BlockPos pos = from.offset(2 + random.nextInt(44), 11, 2 + random.nextInt(44));
		while (pos.getY() > from.getY() + 1 && level.getBlockState(pos.below()).isAir()) pos = pos.below();
		return pos;
	}

	private static String path(ServerLevel level, Mob mob, BlockPos target) {
		try {
			// Start without vanilla's own memory, so that every block type has to be asked for.
			Field types = PathTypeCache.class.getDeclaredField("pathTypes");
			types.setAccessible(true);
			Arrays.fill((Object[]) types.get(level.getPathTypeCache()), null);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
		mob.getRandom().setSeed(7); // Flying mobs try random starting points.
		mob.getNavigation().stop();
		Path path = mob.getNavigation().createPath(target, 1);
		if (path == null) return "none";
		StringBuilder text = new StringBuilder().append(path.canReach()).append(path.getDistToTarget());
		for (int i = 0; i < path.getNodeCount(); i++) text.append(';').append(path.getNode(i)).append(path.getNode(i).type).append(path.getNode(i).costMalus);
		return text.toString();
	}

	@GameTest(maxTicks = 400)
	public void searchesAreUnchanged(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		PoiManager manager = level.getPoiManager();
		Random random = new Random(23);
		List<Holder<PoiType>> kinds = new ArrayList<>();
		BuiltInRegistries.POINT_OF_INTEREST_TYPE.asHolderIdMap().forEach(kinds::add);
		List<Predicate<Holder<PoiType>>> filters = List.of(kind -> true, kind -> kind.is(PoiTypeTags.VILLAGE), kind -> kind.is(PoiTypeTags.ACQUIRABLE_JOB_SITE), kind -> kind == kinds.get(0));
		List<BlockPos> placed = new ArrayList<>();
		boolean before = Kestrel.CONFIG.fastMobAi;
		int questions = 0, results = 0, nothing = 0;
		// The test world stays on disk, so the first place is loaded with sections from earlier launches. The other one is new every time.
		int unused = 100_000 + (int) (System.currentTimeMillis() / 1000 % 80_000) * 250;
		try {
			// Around the corner of four regions, and at changing heights. New ones keep appearing between the questions.
			for (int round = 0; round < 60; round++) {
				int middle = round % 2 == 0 ? -6000 : unused;
				for (int i = 0; i < 12; i++) {
					BlockPos pos = new BlockPos(middle + random.nextInt(200) - 100, random.nextInt(3) == 0 ? level.getMinY() + random.nextInt(level.getHeight()) : 60 + random.nextInt(20), random.nextInt(200) - 100);
					if (placed.contains(pos)) continue;
					manager.add(pos, kinds.get(random.nextInt(kinds.size())));
					placed.add(pos);
				}
				if (round % 4 == 3) for (int i = 0; i < 6; i++) manager.remove(placed.remove(random.nextInt(placed.size())));
				for (int i = 0; i < 100; i++) {
					// The first questions of a round reach places that were never loaded.
					int spread = i < 3 ? 130 + round * 40 : 130;
					BlockPos center = new BlockPos(middle + random.nextInt(2 * spread) - spread, 40 + random.nextInt(60), random.nextInt(2 * spread) - spread);
					int radius = i % 25 == 0 ? 128 : random.nextInt(70);
					Predicate<Holder<PoiType>> filter = filters.get(random.nextInt(filters.size()));
					PoiManager.Occupancy occupancy = PoiManager.Occupancy.values()[random.nextInt(3)];
					boolean fastFirst = random.nextBoolean();
					Supplier<List<PoiRecord>> question = () -> manager.getInSquare(filter, center, radius, occupancy).collect(Collectors.toList());
					List<PoiRecord> first = with(fastFirst, question), second = with(!fastFirst, question);
					if (!first.equals(second)) throw new AssertionError("search differs around " + center + " radius " + radius + ": " + first.size() + " and " + second.size());
					Supplier<Object> closest = () -> manager.findClosest(filter, center, radius, occupancy);
					if (!with(false, closest).equals(with(true, closest))) throw new AssertionError("closest differs around " + center);
					// Claims one, like a villager does. Both ways have to pick the same.
					if (i % 10 == 0) {
						Supplier<Object> next = () -> manager.getInRange(filter, center, radius, PoiManager.Occupancy.HAS_SPACE).map(PoiRecord::getPos).findFirst();
						Object vanilla = with(false, next);
						Object taken = with(true, () -> manager.take(filter, (kind, pos) -> true, center, radius));
						if (!vanilla.equals(taken)) throw new AssertionError("a different one was taken: " + vanilla + " and " + taken);
					}
					questions++;
					results += first.size();
					if (first.isEmpty()) nothing++;
				}
			}
		} finally {
			Kestrel.CONFIG.fastMobAi = before;
			placed.forEach(manager::remove);
		}
		Kestrel.LOGGER.info("[FUZZ] {} searches for beds and workstations are equal, {} results, {} searches found nothing", questions, results, nothing);
		if (results < 20_000) throw new AssertionError("too few results");
		helper.succeed();
	}
}
