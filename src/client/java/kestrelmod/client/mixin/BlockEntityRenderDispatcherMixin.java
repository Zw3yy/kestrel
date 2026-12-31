package kestrelmod.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import kestrelmod.client.OcclusionCuller;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockEntityRenderDispatcher.class)
abstract class BlockEntityRenderDispatcherMixin {
	@Shadow
	private Vec3 cameraPos;

	/** Globally rendered block entities, such as beacons with their beams, are left alone. */
	@ModifyExpressionValue(method = "tryExtractRenderState", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;shouldRender(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/phys/Vec3;)Z"))
	private boolean kestrel$skipHidden(boolean visible, @Local(argsOnly = true) BlockEntity blockEntity, @Local(argsOnly = true) boolean isGloballyRendered) {
		return visible && (isGloballyRendered || !OcclusionCuller.isHidden(blockEntity, cameraPos.x, cameraPos.y, cameraPos.z));
	}
}
