package kestrelmod.ai;

import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.schedule.Activity;

/** The behaviours of one activity with the same priority. */
public record BehaviorGroup(Activity activity, BehaviorControl<?>[] behaviors) {
}
