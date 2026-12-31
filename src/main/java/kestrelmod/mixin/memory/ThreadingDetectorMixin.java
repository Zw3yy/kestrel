package kestrelmod.mixin.memory;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.concurrent.Semaphore;
import java.util.concurrent.locks.ReentrantLock;
import net.minecraft.ReportedException;
import net.minecraft.util.ThreadingDetector;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Every chunk section has two detectors, each with its own semaphore and lock. This uses the
 * detector's built-in monitor instead. Access from two threads still throws on both of them.
 */
@Mixin(ThreadingDetector.class)
abstract class ThreadingDetectorMixin {
	@Shadow
	@Final
	private String name;
	@Shadow
	private volatile Thread threadThatFailedToAcquire;
	@Shadow
	private volatile ReportedException fullException;
	@Unique
	private boolean kestrel$held;

	@Shadow
	public static ReportedException makeThreadingException(String name, Thread threadThatFailedToAcquire) {
		throw new AssertionError();
	}

	@WrapOperation(method = "<init>", at = @At(value = "NEW", target = "(I)Ljava/util/concurrent/Semaphore;"))
	private Semaphore kestrel$noSemaphore(int permits, Operation<Semaphore> original) {
		return null;
	}

	@WrapOperation(method = "<init>", at = @At(value = "NEW", target = "()Ljava/util/concurrent/locks/ReentrantLock;"))
	private ReentrantLock kestrel$noLock(Operation<ReentrantLock> original) {
		return null;
	}

	@Inject(method = "checkAndLock", at = @At("HEAD"), cancellable = true)
	private void kestrel$lock(CallbackInfo ci) {
		ci.cancel();
		synchronized (this) {
			if (!kestrel$held) {
				kestrel$held = true;
				return;
			}

			// Wait for the holder to notice, so its stack trace is in the report as well.
			threadThatFailedToAcquire = Thread.currentThread();
			boolean interrupted = false;
			while (fullException == null) {
				try {
					wait();
				} catch (InterruptedException e) {
					interrupted = true;
					break;
				}
			}
			if (interrupted) Thread.currentThread().interrupt();
			throw fullException != null ? fullException : makeThreadingException(name, Thread.currentThread());
		}
	}

	@Inject(method = "checkAndUnlock", at = @At("HEAD"), cancellable = true)
	private void kestrel$unlock(CallbackInfo ci) {
		ci.cancel();
		synchronized (this) {
			kestrel$held = false;
			if (threadThatFailedToAcquire != null) {
				fullException = makeThreadingException(name, threadThatFailedToAcquire);
				notifyAll();
				throw fullException;
			}
		}
	}
}
