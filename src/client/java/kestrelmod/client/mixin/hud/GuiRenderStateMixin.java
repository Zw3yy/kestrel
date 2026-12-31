package kestrelmod.client.mixin.hud;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.List;
import kestrelmod.Kestrel;
import kestrelmod.client.hud.LayerBounds;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(GuiRenderState.class)
abstract class GuiRenderStateMixin {
	@Shadow
	@Final
	private List<GuiRenderState.Node> strata;
	@Shadow
	private GuiRenderState.Node current;

	@Shadow
	public abstract void up();

	/** Vanilla's search for the topmost layer that overlaps, using packed bounds instead of four object lists. */
	@WrapMethod(method = "navigateToAboveHighestElementWithIntersectingBounds")
	private void kestrel$findLayer(ScreenRectangle bounds, Operation<Void> original) {
		if (!Kestrel.CONFIG.fastHud) {
			original.call(bounds);
			return;
		}

		GuiRenderState.Node node = strata.getLast();
		while (node.up != null) node = node.up;
		boolean found = ((LayerBounds) node).kestrel$bounds().intersects(bounds);
		while (!found && node.parent != null) {
			node = node.parent;
			found = ((LayerBounds) node).kestrel$bounds().intersects(bounds);
		}
		current = node;
		if (found) up();
	}
}
