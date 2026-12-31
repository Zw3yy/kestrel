package kestrelmod.client.mixin.hud;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import kestrelmod.client.hud.SharedFact;
import net.minecraft.client.gui.components.debug.DebugFact;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(DebugFact.class)
abstract class DebugFactMixin implements SharedFact {
	@Unique
	private Component kestrel$result;

	@Override
	public void kestrel$setResult(Component result) {
		kestrel$result = result;
	}

	@ModifyReturnValue(method = "result", at = @At("RETURN"))
	private Component kestrel$sharedResult(Component built) {
		return kestrel$result != null ? kestrel$result : built;
	}
}
