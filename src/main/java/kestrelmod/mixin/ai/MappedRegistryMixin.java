package kestrelmod.mixin.ai;

import kestrelmod.ai.PathTypes;
import net.minecraft.core.MappedRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MappedRegistry.class)
abstract class MappedRegistryMixin {
	@Inject(method = "refreshTagsInHolders", at = @At("RETURN"))
	private void kestrel$tagsChanged(CallbackInfo ci) {
		PathTypes.forget();
	}
}
