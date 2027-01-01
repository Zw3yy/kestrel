package kestrelmod.client.mixin.start;

import kestrelmod.Kestrel;
import net.minecraft.client.server.IntegratedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(IntegratedServer.class)
abstract class IntegratedServerMixin {
	/**
	 * A world is saved right after it was loaded, and the player waits until every file is on the disk.
	 * This saves it like the regular autosave instead, which writes in the background. Leaving the world still waits for everything.
	 */
	@ModifyArg(method = "initServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/server/IntegratedServer;saveEverything(ZZZ)Z"), index = 1)
	private boolean kestrel$saveInBackground(boolean flush) {
		return flush && !Kestrel.CONFIG.fastWorldStart;
	}
}
