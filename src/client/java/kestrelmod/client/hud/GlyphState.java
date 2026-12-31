package kestrelmod.client.hud;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.gui.render.TextureSetup;
import org.joml.Matrix3x2fc;
import org.joml.Matrix4f;

/** Values shared by consecutive letters of the same text. Render thread only. */
public final class GlyphState {
	private static Matrix3x2fc pose;
	private static Matrix4f matrix;
	private static GpuTextureView texture;
	private static TextureSetup setup;

	private GlyphState() {
	}

	public static Matrix4f matrix(Matrix3x2fc forPose) {
		// By identity: every text element has its own copy of the pose, which never changes.
		if (forPose != pose) {
			matrix = new Matrix4f().mul(forPose);
			pose = forPose;
		}
		return matrix;
	}

	public static TextureSetup cachedSetup(GpuTextureView forTexture) {
		return forTexture == texture ? setup : null;
	}

	public static void cacheSetup(GpuTextureView forTexture, TextureSetup newSetup) {
		texture = forTexture;
		setup = newSetup;
	}

	public static void clear() {
		pose = null;
		matrix = null;
		texture = null;
		setup = null;
	}
}
