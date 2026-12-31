package kestrelmod.mixin.ai;

import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.storage.SectionStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SectionStorage.class)
public interface SectionStorageAccessor {
	@Accessor("levelHeightAccessor")
	LevelHeightAccessor kestrel$heightAccessor();
}
