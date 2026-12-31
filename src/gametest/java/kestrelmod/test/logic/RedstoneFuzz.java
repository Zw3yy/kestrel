package kestrelmod.test.logic;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import kestrelmod.Kestrel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.DefaultRedstoneWireEvaluator;

/** Fills an area with random redstone and compares the power of a wire at every spot, with and without Kestrel. */
public final class RedstoneFuzz {
	@GameTest(maxTicks = 400)
	public void wirePowerIsUnchanged(GameTestHelper helper) throws ReflectiveOperationException {
		ServerLevel level = helper.getLevel();
		Random random = new Random(11);
		for (int x = 5; x < 10; x++) for (int z = -3; z < 3; z++) level.getChunk(x, z);

		List<Block> sources = new ArrayList<>();
		for (Block block : BuiltInRegistries.BLOCK) {
			if (block != Blocks.REDSTONE_WIRE && block.getStateDefinition().getPossibleStates().stream().anyMatch(BlockState::isSignalSource)) sources.add(block);
		}
		List<BlockState> anything = new ArrayList<>();
		for (Block block : BuiltInRegistries.BLOCK) anything.addAll(block.getStateDefinition().getPossibleStates());
		BlockState[] plain = {Blocks.STONE.defaultBlockState(), Blocks.GLASS.defaultBlockState(), Blocks.OAK_SLAB.defaultBlockState(), Blocks.SLIME_BLOCK.defaultBlockState()};

		// The top and bottom of the world, and the middle.
		int[] layers = {level.getMinY(), 0, level.getMaxY() - 15};
		int checked = 0, powered = 0;
		int[] seen = new int[16];
		RedstoneWireBlock wire = (RedstoneWireBlock) Blocks.REDSTONE_WIRE;
		DefaultRedstoneWireEvaluator evaluator = new DefaultRedstoneWireEvaluator(wire);
		Method calculate = DefaultRedstoneWireEvaluator.class.getDeclaredMethod("calculateTargetStrength", Level.class, BlockPos.class);
		calculate.setAccessible(true);
		boolean before = Kestrel.CONFIG.fastRedstone;
		try {
			for (int bottom : layers) {
				BlockPos from = new BlockPos(100, bottom, -20), to = new BlockPos(139, bottom + 15, 19);
				for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
					// Sources get rarer from west to east, so that weak wires matter too.
					int roll = random.nextInt(100), sourceShare = 24 - (pos.getX() - 100) * 24 / 39;
					BlockState state = Blocks.AIR.defaultBlockState();
					if (roll < 30) state = wire.defaultBlockState().setValue(RedstoneWireBlock.POWER, random.nextInt(16));
					else if (roll < 55) state = plain[random.nextInt(plain.length)];
					else if (roll < 58) state = anything.get(random.nextInt(anything.size()));
					else if (roll < 58 + sourceShare) {
						List<BlockState> states = sources.get(random.nextInt(sources.size())).getStateDefinition().getPossibleStates();
						state = states.get(random.nextInt(states.size()));
					}
					level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
					if (level.getBlockEntity(pos) instanceof ComparatorBlockEntity comparator) comparator.setOutputSignal(random.nextInt(16));
				}
				for (BlockPos mutable : BlockPos.betweenClosed(from, to)) {
					BlockPos pos = mutable.immutable();
					Kestrel.CONFIG.fastRedstone = false;
					int vanilla = (int) calculate.invoke(evaluator, level, pos);
					Kestrel.CONFIG.fastRedstone = true;
					int kestrel = (int) calculate.invoke(evaluator, level, pos);
					if (vanilla != kestrel) throw new AssertionError("wire power differs at " + pos + ": vanilla " + vanilla + ", kestrel " + kestrel);
					checked++;
					seen[vanilla]++;
					if (vanilla > 0 && vanilla < 15) powered++;
				}
			}
		} finally {
			Kestrel.CONFIG.fastRedstone = before;
			for (int bottom : layers) {
				for (BlockPos pos : BlockPos.betweenClosed(100, bottom, -20, 139, bottom + 15, 19)) {
					level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
				}
			}
		}
		Kestrel.LOGGER.info("[FUZZ] {} wire powers are equal, {} of them between 1 and 14, {} kinds of sources, by power: {}", checked, powered, sources.size(), seen);
		for (int count : seen) if (count < 50) throw new AssertionError("some power levels are too rare");
		helper.succeed();
	}
}
