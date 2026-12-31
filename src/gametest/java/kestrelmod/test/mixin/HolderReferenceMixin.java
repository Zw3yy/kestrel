package kestrelmod.test.mixin;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Vanilla keeps these in hash sets, for example the beds that a villager considers. Their order then depends on
 * memory addresses, so vanilla itself plays out differently on every launch. Names give the same order every time.
 */
@Mixin(Holder.Reference.class)
abstract class HolderReferenceMixin {
	@Shadow
	private ResourceKey<?> key;
	@Unique
	private int kestrelTest$hash;

	@Override
	public int hashCode() {
		// Before it has a name, it keeps the usual hash for good, because it could already be in a set.
		if (kestrelTest$hash == 0) kestrelTest$hash = key == null ? System.identityHashCode(this) : key.toString().hashCode() | 1;
		return kestrelTest$hash;
	}
}
