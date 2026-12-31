package kestrelmod.redstone;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public interface WireSignal {
	/** The power this wire should have, without other wires counting as power sources. */
	int kestrel$targetPower(Level level, BlockPos pos);
}
