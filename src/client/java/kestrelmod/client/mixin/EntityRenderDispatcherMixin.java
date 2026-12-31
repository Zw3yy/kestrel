package kestrelmod.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import kestrelmod.client.OcclusionCuller;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderDispatcher.class)
abstract class EntityRenderDispatcherMixin {
	@ModifyReturnValue(method = "shouldRender", at = @At("RETURN"))
	private boolean kestrel$skipHidden(boolean visible, Entity entity, Frustum culler, double camX, double camY, double camZ, float partialTicks) {
		return visible && !OcclusionCuller.isHidden(entity, camX, camY, camZ);
	}
}
