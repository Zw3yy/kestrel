package kestrelmod.test.join;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** What the server and the joining game have in common. Uses nothing of Kestrel, because it may be missing on either side. */
final class JoinCheck {
	static final Logger LOGGER = LoggerFactory.getLogger("join-check");
	static final int JOINS = 2;
	/** Ticks after joining. */
	static final int EVENTS = 40, FAR_AWAY = 120, COMPARE = 260, LEAVE = 280;
	static final int FAR_X = 1500, FAR_Z = -900;

	private JoinCheck() {
	}

	/** Deep blocks of 9 chunks, where nothing happens in this test. */
	static String deepBlocks(Level level) {
		int hash = 1, solid = 0;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = FAR_X - 24; x < FAR_X + 24; x++) {
			for (int z = FAR_Z - 24; z < FAR_Z + 24; z++) {
				for (int y = -64; y < -56; y++) {
					int id = Block.getId(level.getBlockState(pos.set(x, y, z)));
					hash = hash * 31 + id;
					if (id != 0) solid++;
				}
			}
		}
		return Integer.toHexString(hash) + " (" + solid + " solid)";
	}
}
