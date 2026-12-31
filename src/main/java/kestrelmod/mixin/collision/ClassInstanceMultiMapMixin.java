package kestrelmod.mixin.collision;

import java.util.List;
import java.util.Map;
import kestrelmod.collision.IndexedEntities;
import net.minecraft.util.ClassInstanceMultiMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ClassInstanceMultiMap.class)
abstract class ClassInstanceMultiMapMixin<T> implements IndexedEntities<T> {
	@Shadow
	@Final
	private Map<Class<?>, List<T>> byClass;
	@Shadow
	@Final
	private List<T> allInstances;

	@Override
	public List<T> kestrel$all() {
		return allInstances;
	}

	@Override
	public List<T> kestrel$existing(Class<?> type) {
		return byClass.get(type);
	}
}
