package kestrelmod.mixin.memory;

import kestrelmod.memory.ShapeInterner;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase$Cache")
abstract class BlockStateCacheMixin {
	@Shadow
	@Final
	@Mutable
	private boolean[] faceSturdy;

	@Inject(method = "<init>", at = @At("RETURN"))
	private void kestrel$shareFlags(CallbackInfo ci) {
		faceSturdy = ShapeInterner.intern(faceSturdy);
	}
}
