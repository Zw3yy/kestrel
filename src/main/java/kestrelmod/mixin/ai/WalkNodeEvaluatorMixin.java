package kestrelmod.mixin.ai;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import kestrelmod.Kestrel;
import kestrelmod.ai.PathTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WalkNodeEvaluator.class)
abstract class WalkNodeEvaluatorMixin {
	/** After Fabric's hook for path types that mods register, because those can depend on the position. The rest only depends on the state. */
	@Inject(method = "getPathTypeFromState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/pathfinder/PathType;values()[Lnet/minecraft/world/level/pathfinder/PathType;"), cancellable = true)
	private static void kestrel$remembered(BlockGetter level, BlockPos pos, CallbackInfoReturnable<PathType> cir, @Local BlockState state,
			@Share("holder") LocalRef<PathTypes.Holder> holder, @Share("table") LocalRef<PathTypes.Table> table) {
		if (!Kestrel.CONFIG.fastMobAi) return;
		PathTypes.Holder remembered = (PathTypes.Holder) (Object) state;
		PathTypes.Table current = PathTypes.table();
		PathTypes.Entry entry = remembered.kestrel$pathType();
		if (entry != null && entry.table() == current) {
			cir.setReturnValue(entry.type());
		} else {
			holder.set(remembered);
			table.set(current);
		}
	}

	@Inject(method = "getPathTypeFromState", at = @At("RETURN"))
	private static void kestrel$remember(BlockGetter level, BlockPos pos, CallbackInfoReturnable<PathType> cir,
			@Share("holder") LocalRef<PathTypes.Holder> holder, @Share("table") LocalRef<PathTypes.Table> table) {
		if (holder.get() != null) holder.get().kestrel$setPathType(table.get().entry(cir.getReturnValue()));
	}
}
