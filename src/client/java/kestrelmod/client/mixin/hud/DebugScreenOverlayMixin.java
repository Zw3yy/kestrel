package kestrelmod.client.mixin.hud;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import kestrelmod.Kestrel;
import kestrelmod.client.hud.DebugLines;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(DebugScreenOverlay.class)
abstract class DebugScreenOverlayMixin {
	@WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/components/debug/DebugScreenEntry;display(Lnet/minecraft/client/gui/components/debug/DebugScreenDisplayer;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/chunk/LevelChunk;Lnet/minecraft/world/level/chunk/LevelChunk;)V"))
	private void kestrel$gatherLessOften(DebugScreenEntry entry, DebugScreenDisplayer output, Level level, LevelChunk clientChunk, LevelChunk serverChunk,
			Operation<Void> original) {
		if (Kestrel.CONFIG.fastHud) DebugLines.display(entry, output, level, recorder -> original.call(entry, recorder, level, clientChunk, serverChunk));
		else original.call(entry, output, level, clientChunk, serverChunk);
	}
}
