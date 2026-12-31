package kestrelmod.mixin.ai;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.Optional;
import kestrelmod.ai.SectionColumn;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.storage.SectionStorage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Keeps the columns up to date at every place where vanilla stores a section. Sections are never removed. */
@Mixin(SectionStorage.class)
abstract class SectionStorageMixin implements SectionColumn.Storage {
	@Shadow
	@Final
	protected LevelHeightAccessor levelHeightAccessor;

	@Unique
	private final Long2ObjectOpenHashMap<SectionColumn> kestrel$columns = new Long2ObjectOpenHashMap<>();

	@WrapOperation(
			method = {"getOrCreate", "unpackChunk(Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/world/level/chunk/storage/SectionStorage$PackedChunk;)V"},
			at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/longs/Long2ObjectMap;put(JLjava/lang/Object;)Ljava/lang/Object;"),
			require = 3
	)
	private Object kestrel$put(Long2ObjectMap<?> storage, long key, Object section, Operation<Object> original) {
		Object previous = original.call(storage, key, section);
		long chunk = ChunkPos.pack(SectionPos.x(key), SectionPos.z(key));
		SectionColumn column = kestrel$columns.get(chunk);
		if (column == null) kestrel$columns.put(chunk, column = new SectionColumn());
		int index = SectionPos.y(key) - levelHeightAccessor.getMinSectionY();
		column.set(index, levelHeightAccessor.getSectionsCount(), (Optional<?>) section, previous == null);
		return previous;
	}

	@Override
	public SectionColumn kestrel$column(long chunk) {
		return kestrel$columns.get(chunk);
	}
}
