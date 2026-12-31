package kestrelmod.redstone;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * Works out the power of one wire. Same rules as vanilla, but every block is read once instead of up to
 * three times, and straight from the chunk. The wire must have its own signal turned off meanwhile.
 */
public final class WirePower {
	private static final Direction[] ALL = Direction.values();
	private static final Direction[] SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

	private final Level level;
	private final Block wire;
	private final int x, y, z;
	private final LevelChunk chunk;
	/** The blocks diagonally below, in the order of SIDES. Read when first needed. */
	private final BlockState[] belowSides = new BlockState[4];
	private BlockState own;

	private WirePower(Level level, BlockPos pos, Block wire) {
		this.level = level;
		this.wire = wire;
		x = pos.getX();
		y = pos.getY();
		z = pos.getZ();
		LevelChunk chunk = level.getChunk(x >> 4, z >> 4);
		this.chunk = chunk.getClass() == LevelChunk.class && level.isInValidBounds(pos) ? chunk : null;
	}

	public static int at(Level level, BlockPos pos, Block wire) {
		return new WirePower(level, pos, wire).calculate();
	}

	private int calculate() {
		BlockState below = read(x, y - 1, z), above = read(x, y + 1, z);
		int best = Math.max(signalFrom(below, Direction.DOWN), signalFrom(above, Direction.UP));
		if (best >= 15) return 15;

		BlockState[] sides = new BlockState[4];
		for (int i = 0; i < 4; i++) {
			Direction side = SIDES[i];
			sides[i] = read(x + side.getStepX(), y, z + side.getStepZ());
			best = Math.max(best, signalFrom(sides[i], side));
			if (best >= 15) return 15;
		}

		int wirePower = 0;
		boolean openAbove = !conducts(above, x, y + 1, z);
		for (int i = 0; i < 4; i++) {
			Direction side = SIDES[i];
			int sideX = x + side.getStepX(), sideZ = z + side.getStepZ();
			wirePower = Math.max(wirePower, wirePower(sides[i]));
			if (!conducts(sides[i], sideX, y, sideZ)) wirePower = Math.max(wirePower, wirePower(belowSide(i)));
			else if (openAbove) wirePower = Math.max(wirePower, wirePower(read(sideX, y + 1, sideZ)));
		}
		return Math.max(best, wirePower - 1);
	}

	/** What the neighbor in this direction gives, including power that passes through it. */
	private int signalFrom(BlockState state, Direction direction) {
		if (isSilent(state)) return 0;
		int nx = x + direction.getStepX(), ny = y + direction.getStepY(), nz = z + direction.getStepZ();
		BlockPos pos = new BlockPos(nx, ny, nz);
		int signal = state.getSignal(level, pos, direction);
		if (signal >= 15 || !state.isRedstoneConductor(level, pos)) return signal;

		for (Direction next : ALL) {
			int sx = nx + next.getStepX(), sy = ny + next.getStepY(), sz = nz + next.getStepZ();
			BlockState source;
			if (next == direction.getOpposite()) source = own();
			else if (direction == Direction.DOWN && next.getAxis().isHorizontal()) source = belowSide(indexOf(next));
			else source = read(sx, sy, sz);
			if (isSilent(source)) continue;
			signal = Math.max(signal, source.getDirectSignal(level, new BlockPos(sx, sy, sz), next));
			if (signal >= 15) return signal;
		}
		return signal;
	}

	private boolean isSilent(BlockState state) {
		return state.isAir() || state.getBlock() == wire;
	}

	private boolean conducts(BlockState state, int x, int y, int z) {
		return !isSilent(state) && state.isRedstoneConductor(level, new BlockPos(x, y, z));
	}

	private int wirePower(BlockState state) {
		return state.getBlock() == wire ? state.getValue(RedstoneWireBlock.POWER) : 0;
	}

	/** Usually the wire, but when a wire was just replaced, vanilla looks at whatever took its place. */
	private BlockState own() {
		if (own == null) own = read(x, y, z);
		return own;
	}

	private BlockState belowSide(int index) {
		BlockState state = belowSides[index];
		if (state == null) {
			belowSides[index] = state = read(x + SIDES[index].getStepX(), y - 1, z + SIDES[index].getStepZ());
		}
		return state;
	}

	private static int indexOf(Direction side) {
		return switch (side) {
			case NORTH -> 0;
			case EAST -> 1;
			case SOUTH -> 2;
			default -> 3;
		};
	}

	private BlockState read(int x, int y, int z) {
		if (chunk != null && x >> 4 == this.x >> 4 && z >> 4 == this.z >> 4) {
			LevelChunkSection[] sections = chunk.getSections();
			int index = chunk.getSectionIndex(y);
			if (index >= 0 && index < sections.length) return sections[index].getBlockState(x & 15, y & 15, z & 15);
		}
		return level.getBlockState(new BlockPos(x, y, z));
	}
}
