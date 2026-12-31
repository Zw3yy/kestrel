package kestrelmod.mixin.ai;

import kestrelmod.ai.PathTypes;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(BlockState.class)
abstract class BlockStateMixin implements PathTypes.Holder {
	@Unique
	private PathTypes.Entry kestrel$pathType;

	@Override
	public PathTypes.Entry kestrel$pathType() {
		return kestrel$pathType;
	}

	@Override
	public void kestrel$setPathType(PathTypes.Entry entry) {
		kestrel$pathType = entry;
	}
}
