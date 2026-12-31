package kestrelmod.client.mixin;

import kestrelmod.client.CullState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin({Entity.class, BlockEntity.class})
abstract class CullStateMixin implements CullState {
	@Unique
	private boolean kestrel$hidden;
	@Unique
	private long kestrel$checkedAt = Long.MIN_VALUE / 2;
	@Unique
	private long kestrel$key;
	/** Volatile, and always written last, so it also publishes the fields above. */
	@Unique
	private volatile boolean kestrel$checking;

	@Override
	public boolean kestrel$isHidden() {
		return kestrel$hidden;
	}

	@Override
	public long kestrel$checkedAtMs() {
		return kestrel$checkedAt;
	}

	@Override
	public long kestrel$positionKey() {
		return kestrel$key;
	}

	@Override
	public boolean kestrel$beginCheck() {
		if (kestrel$checking) return false;
		kestrel$checking = true;
		return true;
	}

	@Override
	public void kestrel$finishCheck(boolean hidden, long checkedAtMs, long positionKey) {
		kestrel$hidden = hidden;
		kestrel$checkedAt = checkedAtMs;
		kestrel$key = positionKey;
		kestrel$checking = false;
	}
}
