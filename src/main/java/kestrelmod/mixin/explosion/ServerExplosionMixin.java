package kestrelmod.mixin.explosion;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import java.util.Set;
import kestrelmod.Kestrel;
import kestrelmod.explosion.BlastRays;
import kestrelmod.explosion.Exposure;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ServerExplosion.class)
abstract class ServerExplosionMixin {
	@Shadow
	@Final
	private Entity source;
	@Shadow
	@Final
	private ExplosionDamageCalculator damageCalculator;

	@WrapMethod(method = "calculateExplodedPositions")
	private List<BlockPos> kestrel$calculate(Operation<List<BlockPos>> original) {
		Set<BlockPos> blocks = Kestrel.CONFIG.fastExplosions ? BlastRays.calculate((ServerExplosion) (Object) this, damageCalculator, source) : null;
		return blocks == null ? original.call() : new ObjectArrayList<>(blocks);
	}

	@WrapMethod(method = "getSeenPercent")
	private static float kestrel$exposure(Vec3 center, Entity entity, Operation<Float> original) {
		return Kestrel.CONFIG.fastExplosions ? Exposure.of(center, entity) : original.call(center, entity);
	}
}
