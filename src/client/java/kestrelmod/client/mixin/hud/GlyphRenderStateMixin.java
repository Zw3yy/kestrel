package kestrelmod.client.mixin.hud;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexConsumer;
import kestrelmod.Kestrel;
import kestrelmod.client.hud.GlyphState;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GlyphRenderState;
import org.joml.Matrix3x2fc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(GlyphRenderState.class)
abstract class GlyphRenderStateMixin {
	@Shadow
	@Final
	private Matrix3x2fc pose;
	@Shadow
	@Final
	private TextRenderable renderable;

	@WrapMethod(method = "buildVertices")
	private void kestrel$sharedMatrix(VertexConsumer consumer, Operation<Void> original) {
		if (Kestrel.CONFIG.fastHud) renderable.render(GlyphState.matrix(pose), consumer, 15728880, true);
		else original.call(consumer);
	}

	@WrapMethod(method = "textureSetup")
	private TextureSetup kestrel$sharedSetup(Operation<TextureSetup> original) {
		if (!Kestrel.CONFIG.fastHud) return original.call();
		GpuTextureView texture = renderable.textureView();
		TextureSetup setup = GlyphState.cachedSetup(texture);
		if (setup == null) {
			setup = original.call();
			GlyphState.cacheSetup(texture, setup);
		}
		return setup;
	}
}
