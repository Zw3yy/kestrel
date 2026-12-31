package kestrelmod.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;
import kestrelmod.mixin.ai.PoiSectionAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.ChunkPos;

/** Finds beds, workstations, portals and so on, in the same order as vanilla, without visiting empty sections. */
public final class PoiSearch {
	private PoiSearch() {
	}

	/** Null if a chunk is not loaded yet. Vanilla then loads only as many as it needs. */
	public static Stream<PoiRecord> inSquare(SectionColumn.Storage storage, int height, Predicate<Holder<PoiType>> type, BlockPos center, int radius, PoiManager.Occupancy occupancy) {
		int chunkRadius = Math.floorDiv(radius, 16) + 1;
		if (chunkRadius < 0) return null;
		int centerX = center.getX() >> 4, centerZ = center.getZ() >> 4;
		List<PoiRecord> found = null;
		for (int z = centerZ - chunkRadius; z <= centerZ + chunkRadius; z++) {
			for (int x = centerX - chunkRadius; x <= centerX + chunkRadius; x++) {
				SectionColumn column = storage.kestrel$column(ChunkPos.pack(x, z));
				if (column == null || !column.isLoaded(height)) return null;
				for (Object section : column.sections()) {
					if (section == null) continue;
					for (Map.Entry<Holder<PoiType>, Set<PoiRecord>> entry : ((PoiSectionAccessor) section).kestrel$byType().entrySet()) {
						if (entry.getValue().isEmpty() || !type.test(entry.getKey())) continue;
						for (PoiRecord record : entry.getValue()) {
							BlockPos pos = record.getPos();
							if (Math.abs(pos.getX() - center.getX()) > radius || Math.abs(pos.getZ() - center.getZ()) > radius) continue;
							if (!occupancy.getTest().test(record)) continue;
							if (found == null) found = new ArrayList<>();
							found.add(record);
						}
					}
				}
			}
		}
		return found == null ? Stream.empty() : found.stream();
	}
}
