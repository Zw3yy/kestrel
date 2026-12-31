package kestrelmod.test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import kestrelmod.Kestrel;
import net.minecraft.ReportedException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ThreadingDetector;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Checks that sharing memory does not change behaviour. */
final class MemoryTest {
	private MemoryTest() {
	}

	/** Logged so runs with and without -PnoMemorySavings can be compared. */
	static void logShapeFingerprint() {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			int states = 0;
			for (BlockState state : Block.BLOCK_STATE_REGISTRY) {
				StringBuilder text = new StringBuilder(state.toString());
				if (!state.getBlock().hasDynamicShape()) {
					describe(text, state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
					describe(text, state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
				}
				describe(text, state.getOcclusionShape());
				for (Direction direction : Direction.values()) {
					describe(text, state.getFaceOcclusionShape(direction));
					for (SupportType type : SupportType.values()) {
						text.append(state.isFaceSturdy(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, direction, type));
					}
				}
				digest.update(text.toString().getBytes(StandardCharsets.UTF_8));
				states++;
			}
			Kestrel.LOGGER.info("[TEST] shapes of {} block states: {}", states, HexFormat.of().formatHex(digest.digest(), 0, 12));
		} catch (java.security.NoSuchAlgorithmException e) {
			throw new AssertionError(e);
		}
	}

	private static void describe(StringBuilder text, VoxelShape shape) {
		text.append('|').append(shape.isEmpty());
		for (Direction.Axis axis : Direction.Axis.values()) {
			text.append(',').append(shape.min(axis)).append(',').append(shape.max(axis)).append(shape.getCoords(axis));
		}
		text.append(shape.toAabbs());
	}

	static void checkThreadingDetector() {
		ThreadingDetector detector = new ThreadingDetector("test");
		for (int i = 0; i < 3; i++) {
			detector.checkAndLock();
			detector.checkAndUnlock();
		}

		detector.checkAndLock();
		CompletableFuture<Boolean> intruder = new CompletableFuture<>();
		Thread thread = new Thread(() -> intruder.complete(throwsReport(detector::checkAndLock)), "Intruder");
		thread.setDaemon(true);
		thread.start();
		long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
		while (thread.getState() != Thread.State.WAITING) {
			if (System.nanoTime() > deadline) throw new AssertionError("second thread was not blocked");
			Thread.onSpinWait();
		}
		if (!throwsReport(detector::checkAndUnlock)) throw new AssertionError("holder was not told about the second thread");
		if (!intruder.orTimeout(10, TimeUnit.SECONDS).join()) throw new AssertionError("second thread was not told");
		Kestrel.LOGGER.info("[TEST] thread checks still catch misuse");
	}

	private static boolean throwsReport(Runnable action) {
		try {
			action.run();
			return false;
		} catch (ReportedException e) {
			return true;
		}
	}
}
