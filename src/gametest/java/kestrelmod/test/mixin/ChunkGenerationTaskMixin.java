package kestrelmod.test.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.concurrent.CompletableFuture;
import kestrelmod.test.terrain.TerrainStats;
import net.minecraft.server.level.ChunkGenerationTask;
import org.spongepowered.asm.mixin.Mixin;

/** Measures the part of terrain generation that only one thread at a time may do. */
@Mixin(ChunkGenerationTask.class)
abstract class ChunkGenerationTaskMixin {
	@WrapMethod(method = "runUntilWait")
	private CompletableFuture<?> timed(Operation<CompletableFuture<?>> original) {
		long start = System.nanoTime();
		TerrainStats.RUNNING.put(Thread.currentThread(), start);
		try {
			return original.call();
		} finally {
			TerrainStats.RUNNING.remove(Thread.currentThread());
			TerrainStats.SINGLE_THREAD_NANOS.add(System.nanoTime() - start);
		}
	}
}
