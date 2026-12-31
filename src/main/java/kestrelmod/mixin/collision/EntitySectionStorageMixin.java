package kestrelmod.mixin.collision;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.List;
import kestrelmod.Kestrel;
import kestrelmod.collision.SolidEntities;
import net.minecraft.core.SectionPos;
import net.minecraft.util.AbortableIterationConsumer;
import net.minecraft.util.Continuation;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Looks up the few sections around a small box directly, instead of walking a sorted tree of all of them. */
@Mixin(EntitySectionStorage.class)
abstract class EntitySectionStorageMixin<T extends EntityAccess> implements SolidEntities {
	@Shadow
	@Final
	private Long2ObjectMap<EntitySection<T>> sections;

	@Shadow
	public abstract void forEachAccessibleNonEmptySection(AABB box, AbortableIterationConsumer<EntitySection<T>> output);

	@Override
	public void kestrel$addSolid(AABB box, List<Object> output) {
		forEachAccessibleNonEmptySection(box, section -> {
			((SolidEntities) section).kestrel$addSolid(box, output);
			return Continuation.CONTINUE;
		});
	}

	@WrapMethod(method = "forEachAccessibleNonEmptySection")
	private void kestrel$lookUp(AABB box, AbortableIterationConsumer<EntitySection<T>> output, Operation<Void> original) {
		int minX = SectionPos.posToSectionCoord(box.minX - 2.0), maxX = SectionPos.posToSectionCoord(box.maxX + 2.0);
		int minY = SectionPos.posToSectionCoord(box.minY - 4.0), maxY = SectionPos.posToSectionCoord(box.maxY);
		int minZ = SectionPos.posToSectionCoord(box.minZ - 2.0), maxZ = SectionPos.posToSectionCoord(box.maxZ + 2.0);
		if (!Kestrel.CONFIG.fastCollisions || (long) maxX - minX > 3 || (long) maxY - minY > 3 || (long) maxZ - minZ > 3) {
			original.call(box, output);
			return;
		}

		// The tree sorts by the packed position, in which negative y and z come after positive ones.
		for (int x = minX; x <= maxX; x++) {
			if (minZ < 0 && maxZ >= 0) {
				if (kestrel$column(x, 0, maxZ, minY, maxY, output)) return;
				if (kestrel$column(x, minZ, -1, minY, maxY, output)) return;
			} else if (kestrel$column(x, minZ, maxZ, minY, maxY, output)) return;
		}
	}

	@Unique
	private boolean kestrel$column(int x, int minZ, int maxZ, int minY, int maxY, AbortableIterationConsumer<EntitySection<T>> output) {
		for (int z = minZ; z <= maxZ; z++) {
			if (minY < 0 && maxY >= 0) {
				if (kestrel$visit(x, z, 0, maxY, output) || kestrel$visit(x, z, minY, -1, output)) return true;
			} else if (kestrel$visit(x, z, minY, maxY, output)) return true;
		}
		return false;
	}

	@Unique
	private boolean kestrel$visit(int x, int z, int minY, int maxY, AbortableIterationConsumer<EntitySection<T>> output) {
		for (int y = minY; y <= maxY; y++) {
			EntitySection<T> section = sections.get(SectionPos.asLong(x, y, z));
			if (section != null && !section.isEmpty() && section.getStatus().isAccessible() && output.accept(section).shouldAbort()) return true;
		}
		return false;
	}
}
