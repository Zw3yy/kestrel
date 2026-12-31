package kestrelmod.collision;

import net.minecraft.world.entity.Entity;

/** Which entity classes, modded ones included, change the default rule that entities never block movement. */
public final class EntityTraits {
	private static final ClassValue<Boolean> CAN_BLOCK = overrides("canBeCollidedWith");
	private static final ClassValue<Boolean> SPECIAL_MOVER = overrides("canCollideWith");

	private EntityTraits() {
	}

	/** False if no entity can ever bump into this one. */
	public static boolean canBlock(Object entity) {
		return CAN_BLOCK.get(entity.getClass());
	}

	/** True if this entity has its own idea of what it bumps into, like boats. */
	public static boolean isSpecialMover(Entity entity) {
		return SPECIAL_MOVER.get(entity.getClass());
	}

	private static ClassValue<Boolean> overrides(String method) {
		return new ClassValue<>() {
			@Override
			protected Boolean computeValue(Class<?> type) {
				if (!Entity.class.isAssignableFrom(type)) return true;
				try {
					return type.getMethod(method, Entity.class).getDeclaringClass() != Entity.class;
				} catch (NoSuchMethodException | LinkageError e) {
					return true; // Unknown, so take the slow and safe way.
				}
			}
		};
	}
}
