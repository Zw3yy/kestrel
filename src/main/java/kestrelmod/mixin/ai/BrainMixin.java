package kestrelmod.mixin.ai;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import kestrelmod.Kestrel;
import kestrelmod.ai.BehaviorGroup;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.schedule.Activity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Brain.class)
abstract class BrainMixin<E extends LivingEntity> {
	@Shadow
	@Final
	private Map<Integer, Map<Activity, Set<BehaviorControl<? super E>>>> availableBehaviorsByPriority;
	@Shadow
	@Final
	private Set<Activity> activeActivities;

	/** All behaviours in vanilla's order. Null when they have to be collected again. */
	@Unique
	private BehaviorGroup[] kestrel$groups;

	@Inject(method = {"addActivity", "removeAllBehaviors"}, at = @At("RETURN"))
	private void kestrel$changed(CallbackInfo ci) {
		kestrel$groups = null;
	}

	@Unique
	private BehaviorGroup[] kestrel$groups() {
		BehaviorGroup[] groups = kestrel$groups;
		if (groups == null) {
			List<BehaviorGroup> list = new ArrayList<>();
			for (Map<Activity, Set<BehaviorControl<? super E>>> byActivity : availableBehaviorsByPriority.values()) {
				byActivity.forEach((activity, behaviors) -> list.add(new BehaviorGroup(activity, behaviors.toArray(BehaviorControl[]::new))));
			}
			kestrel$groups = groups = list.toArray(BehaviorGroup[]::new);
		}
		return groups;
	}

	@WrapMethod(method = "startEachNonRunningBehavior")
	@SuppressWarnings("unchecked")
	private void kestrel$start(ServerLevel level, E body, Operation<Void> original) {
		if (!Kestrel.CONFIG.fastMobAi) {
			original.call(level, body);
			return;
		}
		long time = level.getGameTime();
		for (BehaviorGroup group : kestrel$groups()) {
			// Behaviours can change the activity, so this has to be asked every time.
			if (!activeActivities.contains(group.activity())) continue;
			for (BehaviorControl<?> behavior : group.behaviors()) {
				if (behavior.getStatus() == Behavior.Status.STOPPED) ((BehaviorControl<E>) behavior).tryStart(level, body, time);
			}
		}
	}

	@WrapMethod(method = "getRunningBehaviors")
	@SuppressWarnings("unchecked")
	private List<BehaviorControl<? super E>> kestrel$running(Operation<List<BehaviorControl<? super E>>> original) {
		if (!Kestrel.CONFIG.fastMobAi) return original.call();
		List<BehaviorControl<? super E>> running = new ObjectArrayList<>();
		for (BehaviorGroup group : kestrel$groups()) {
			for (BehaviorControl<?> behavior : group.behaviors()) {
				if (behavior.getStatus() == Behavior.Status.RUNNING) running.add((BehaviorControl<E>) behavior);
			}
		}
		return running;
	}
}
