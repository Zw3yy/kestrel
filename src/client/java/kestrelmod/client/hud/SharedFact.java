package kestrelmod.client.hud;

import net.minecraft.network.chat.Component;

public interface SharedFact {
	/** Makes the fact return this finished text, so its layout can be reused. */
	void kestrel$setResult(Component result);
}
