package kestrelmod.mixin.ai;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.function.Predicate;
import java.util.stream.Stream;
import kestrelmod.Kestrel;
import kestrelmod.ai.PoiSearch;
import kestrelmod.ai.SectionColumn;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(PoiManager.class)
abstract class PoiManagerMixin {
	@WrapMethod(method = "getInSquare")
	private Stream<PoiRecord> kestrel$inSquare(Predicate<Holder<PoiType>> type, BlockPos center, int radius, PoiManager.Occupancy occupancy, Operation<Stream<PoiRecord>> original) {
		if (Kestrel.CONFIG.fastMobAi) {
			int height = ((SectionStorageAccessor) this).kestrel$heightAccessor().getSectionsCount();
			Stream<PoiRecord> found = PoiSearch.inSquare((SectionColumn.Storage) this, height, type, center, radius, occupancy);
			if (found != null) return found;
		}
		return original.call(type, center, radius, occupancy);
	}
}
