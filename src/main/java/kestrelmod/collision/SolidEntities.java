package kestrelmod.collision;

import java.util.List;
import net.minecraft.world.phys.AABB;

/** Finds the entities in a box that might block movement, in vanilla's order. */
public interface SolidEntities {
	void kestrel$addSolid(AABB box, List<Object> output);
}
