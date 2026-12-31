package kestrelmod.mixin.collision;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import kestrelmod.Kestrel;
import kestrelmod.collision.EntityTraits;
import kestrelmod.collision.SolidEntities;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Only looks at entities that can block movement. Vanilla asks every single one nearby, on every move. */
@Mixin(Level.class)
abstract class LevelMixin implements LevelAccessor {
	@Shadow
	protected abstract LevelEntityGetter<Entity> getEntities();

	@Shadow
	public abstract Collection<EnderDragonPart> dragonParts();

	@Override
	public List<VoxelShape> getEntityCollisions(Entity source, AABB area) {
		if (!Kestrel.CONFIG.fastCollisions || source != null && EntityTraits.isSpecialMover(source) || !dragonParts().isEmpty()
				|| !(getEntities() instanceof LevelEntityGetterAdapterAccessor getter)) {
			return LevelAccessor.super.getEntityCollisions(source, area);
		}
		if (area.getSize() < 1.0E-7) return List.of();

		List<Object> found = new ArrayList<>(0);
		((SolidEntities) getter.kestrel$sectionStorage()).kestrel$addSolid(area.inflate(1.0E-7), found);
		if (found.isEmpty()) return List.of();

		List<VoxelShape> shapes = new ArrayList<>(found.size());
		for (Object object : found) {
			Entity entity = (Entity) object;
			if (entity == source || !EntitySelector.NO_SPECTATORS.test(entity)) continue;
			if (source == null ? entity.canBeCollidedWith(null) : source.canCollideWith(entity)) shapes.add(Shapes.create(entity.getBoundingBox()));
		}
		return shapes;
	}
}
