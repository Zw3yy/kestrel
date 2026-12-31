package kestrelmod.mixin.collision;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.ArrayList;
import java.util.List;
import kestrelmod.Kestrel;
import kestrelmod.collision.EntityTraits;
import kestrelmod.collision.IndexedEntities;
import kestrelmod.collision.SolidEntities;
import net.minecraft.util.AbortableIterationConsumer;
import net.minecraft.util.Continuation;
import net.minecraft.util.ClassInstanceMultiMap;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps a short list of the few entities that can block movement, and searches without iterator wrappers. */
@Mixin(EntitySection.class)
abstract class EntitySectionMixin<T extends EntityAccess> implements SolidEntities {
	@Shadow
	@Final
	private ClassInstanceMultiMap<T> storage;
	/** Null while there are none, which is nearly always. */
	@Unique
	private List<EntityAccess> kestrel$solid;

	@Inject(method = "add", at = @At("RETURN"))
	private void kestrel$add(T entity, CallbackInfo ci) {
		if (!EntityTraits.canBlock(entity)) return;
		if (kestrel$solid == null) kestrel$solid = new ArrayList<>(2);
		kestrel$solid.add(entity);
	}

	@Inject(method = "remove", at = @At("RETURN"))
	private void kestrel$remove(T entity, CallbackInfoReturnable<Boolean> cir) {
		if (kestrel$solid != null && kestrel$solid.remove(entity) && kestrel$solid.isEmpty()) kestrel$solid = null;
	}

	@Override
	public void kestrel$addSolid(AABB box, List<Object> output) {
		List<EntityAccess> solid = kestrel$solid;
		if (solid == null) return;
		for (int i = 0; i < solid.size(); i++) {
			EntityAccess entity = solid.get(i);
			if (entity.getBoundingBox().intersects(box)) output.add(entity);
		}
	}

	@WrapMethod(method = "getEntities(Lnet/minecraft/world/phys/AABB;Lnet/minecraft/util/AbortableIterationConsumer;)Lnet/minecraft/util/Continuation;")
	private Continuation kestrel$all(AABB box, AbortableIterationConsumer<T> consumer,
			Operation<Continuation> original) {
		if (!Kestrel.CONFIG.fastCollisions) return original.call(box, consumer);
		@SuppressWarnings("unchecked")
		List<T> entities = ((IndexedEntities<T>) storage).kestrel$all();
		for (int i = 0; i < entities.size(); i++) {
			T entity = entities.get(i);
			if (entity.getBoundingBox().intersects(box) && consumer.accept(entity).shouldAbort()) return Continuation.ABORT;
		}
		return Continuation.CONTINUE;
	}

	@WrapMethod(method = "getEntities(Lnet/minecraft/world/level/entity/EntityTypeTest;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/util/AbortableIterationConsumer;)Lnet/minecraft/util/Continuation;")
	private <U extends T> Continuation kestrel$ofType(EntityTypeTest<T, U> type, AABB box,
			AbortableIterationConsumer<? super U> consumer, Operation<Continuation> original) {
		@SuppressWarnings("unchecked")
		List<T> entities = Kestrel.CONFIG.fastCollisions ? ((IndexedEntities<T>) storage).kestrel$existing(type.getBaseClass()) : null;
		if (entities == null) return original.call(type, box, consumer);
		for (int i = 0; i < entities.size(); i++) {
			T entity = entities.get(i);
			U match = type.tryCast(entity);
			if (match != null && entity.getBoundingBox().intersects(box) && consumer.accept(match).shouldAbort()) return Continuation.ABORT;
		}
		return Continuation.CONTINUE;
	}
}
