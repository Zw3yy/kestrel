package kestrelmod.culling;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class OcclusionRaycasterTest {
	/** A mob-sized box centred on x=0.5, y=0.5 at the given z. */
	private static boolean seesMob(OcclusionRaycaster.OpaqueBlocks blocks, double z) {
		return OcclusionRaycaster.canSee(blocks, 0.5, 0.5, 0.5, 0, 0, z, 1, 2, z + 1);
	}

	@Test
	void openAirIsVisible() {
		assertTrue(seesMob((x, y, z) -> false, 20));
		assertTrue(seesMob((x, y, z) -> false, -20));
	}

	@Test
	void fullWallHides() {
		assertFalse(seesMob((x, y, z) -> z == 10, 20));
		assertFalse(seesMob((x, y, z) -> z == -10, -20));
	}

	@Test
	void wallBehindTargetDoesNotHide() {
		assertTrue(seesMob((x, y, z) -> z == 25, 20));
	}

	@Test
	void blocksTouchingTheTargetDoNotHide() {
		assertTrue(seesMob((x, y, z) -> z == 19, 20));
	}

	@Test
	void cameraInsideBlockSeesEverything() {
		assertTrue(seesMob((x, y, z) -> true, 20));
	}

	@Test
	void oneBlockWindowIsEnough() {
		assertTrue(seesMob((x, y, z) -> z == 10 && !(x == 0 && y == 0), 20));
	}

	/** Random clutter, compared with a much denser brute-force check of the mob without its margin. */
	@Test
	void hiddenMobsAreAtMostSlivers() {
		Random random = new Random(42);
		int hidden = 0, wrong = 0;
		double worst = 0;
		for (int i = 0; i < 6_000; i++) {
			long seed = random.nextLong();
			int density = 5 + random.nextInt(30);
			OcclusionRaycaster.OpaqueBlocks blocks = (x, y, z) -> (x | y | z) != 0
					&& new Random(seed ^ (x * 73856093L) ^ (y * 19349663L) ^ (z * 83492791L)).nextInt(100) < density;
			double cx = random.nextDouble(-15, 15), cy = random.nextDouble(-15, 15), cz = random.nextDouble(-15, 15);
			if (blocks.isOpaque((int) Math.floor(cx), (int) Math.floor(cy), (int) Math.floor(cz))) continue;
			if (OcclusionRaycaster.canSee(blocks, .5, .5, .5, cx - .8, cy - 1.4, cz - .8, cx + .8, cy + 1.4, cz + .8)) {
				continue;
			}
			hidden++;
			double seen = visibleFraction(blocks, cx, cy, cz);
			if (seen > 0) wrong++;
			worst = Math.max(worst, seen);
		}
		System.out.printf("clutter: hidden=%d, partly visible=%d, worst visible fraction=%.3f%n", hidden, wrong, worst);
		assertTrue(hidden > 300, "too few useful cases: " + hidden);
		assertTrue(worst < 0.10, "a hidden mob was " + worst + " visible");
	}

	/** Cost of the worst case, a mob behind a solid wall where every ray must be tried. Printed, not asserted. */
	@Test
	void reportHiddenCost() {
		OcclusionRaycaster.OpaqueBlocks wall = (x, y, z) -> z == 10;
		int rounds = 100_000, seen = 0;
		long start = 0;
		for (int i = -rounds; i < rounds; i++) {
			if (i == 0) start = System.nanoTime();
			if (OcclusionRaycaster.canSee(wall, .5, .5, .5, i % 7, 0, 20, i % 7 + 1.6, 2.8, 21.6)) seen++;
		}
		System.out.printf("cost: %d ns per hidden mob%n", (System.nanoTime() - start) / rounds);
		assertTrue(seen == 0);
	}

	/** Fraction of an evenly spaced 5x9x5 grid through a 0.6 x 1.8 x 0.6 mob that has a clear line to the camera. */
	private static double visibleFraction(OcclusionRaycaster.OpaqueBlocks blocks, double cx, double cy, double cz) {
		int seen = 0;
		for (int ix = -2; ix <= 2; ix++) for (int iy = -4; iy <= 4; iy++) for (int iz = -2; iz <= 2; iz++) {
			if (lineIsClear(blocks, cx + ix * .15, cy + iy * .225, cz + iz * .15)) seen++;
		}
		return seen / 225.0;
	}

	private static boolean lineIsClear(OcclusionRaycaster.OpaqueBlocks blocks, double tx, double ty, double tz) {
		// Coarse first for speed, then fine enough not to step over a clipped block corner.
		return lineIsClear(blocks, tx, ty, tz, 400) && lineIsClear(blocks, tx, ty, tz, 8_000);
	}

	private static boolean lineIsClear(OcclusionRaycaster.OpaqueBlocks blocks, double tx, double ty, double tz, int samples) {
		for (int i = 0; i <= samples; i++) {
			double t = i / (double) samples;
			if (blocks.isOpaque((int) Math.floor(.5 + (tx - .5) * t), (int) Math.floor(.5 + (ty - .5) * t), (int) Math.floor(.5 + (tz - .5) * t))) return false;
		}
		return true;
	}
}
