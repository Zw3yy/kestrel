package kestrelmod.mixin.redstone;

import kestrelmod.redstone.WirePower;
import kestrelmod.redstone.WireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RedstoneWireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(RedstoneWireBlock.class)
abstract class RedstoneWireBlockMixin implements WireSignal {
	@Shadow
	private boolean shouldSignal;

	@Override
	public int kestrel$targetPower(Level level, BlockPos pos) {
		shouldSignal = false;
		int power = WirePower.at(level, pos, (Block) (Object) this);
		shouldSignal = true;
		return power;
	}
}
