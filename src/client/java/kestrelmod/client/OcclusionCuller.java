package kestrelmod.client;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import kestrelmod.Kestrel;
import kestrelmod.culling.OcclusionRaycaster;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Finds entities and block entities that are completely behind solid blocks.
 *
 * <p>The ray checks cost more than drawing a simple mob, so they run on their own thread. The render
 * thread only queues checks and reads the latest answer, which is usually one or two frames old.
 */
public final class OcclusionCuller {
	private static final double ALWAYS_VISIBLE_DISTANCE = 4.0;
	private static final double MAX_BOX_SIZE = 4.0;
	private static final double ENTITY_MARGIN = 0.5;
	/** Covers models that stick out of their block, such as banners and open chest lids. */
	private static final double BLOCK_ENTITY_MARGIN = 1.0;
	private static final long MOVED_RECHECK_MS = 50;
	/** Nothing moved, but blocks in between may have changed. */
	private static final long STILL_RECHECK_MS = 250;
	/** Older "hidden" answers are ignored, for example after looking away for a while. */
	private static final long MAX_ANSWER_AGE_MS = 500;

	private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(task -> {
		Thread thread = new Thread(task, "Kestrel culling");
		thread.setDaemon(true);
		thread.setPriority(Thread.NORM_PRIORITY - 1);
		return thread;
	});

	private OcclusionCuller() {
	}

	public static boolean isHidden(Entity entity, double camX, double camY, double camZ) {
		if (!Kestrel.CONFIG.occlusionCulling || !canCull(entity)) return false;
		return isHidden((CullState) entity, entity.level(), entity.getBoundingBox().inflate(ENTITY_MARGIN), camX, camY, camZ);
	}

	public static boolean isHidden(BlockEntity blockEntity, double camX, double camY, double camZ) {
		if (!Kestrel.CONFIG.occlusionCulling || blockEntity.getLevel() == null) return false;
		AABB box = new AABB(blockEntity.getBlockPos()).inflate(BLOCK_ENTITY_MARGIN);
		return isHidden((CullState) blockEntity, blockEntity.getLevel(), box, camX, camY, camZ);
	}

	/** An allowlist, because beams, leashes, outlines and name tags can be seen when their owner is not. */
	private static boolean canCull(Entity entity) {
		boolean supported = entity instanceof Mob
				? !(entity instanceof Guardian || entity instanceof EnderDragon || entity instanceof WitherBoss)
				: entity instanceof ItemEntity || entity instanceof ExperienceOrb || entity instanceof ItemFrame || entity instanceof ArmorStand;
		return supported
				&& !entity.hasCustomName()
				&& !(entity instanceof Leashable leashable && leashable.getLeashHolder() != null)
				&& !Minecraft.getInstance().shouldEntityAppearGlowing(entity);
	}

	private static boolean isHidden(CullState state, Level level, AABB box, double camX, double camY, double camZ) {
		if (box.getXsize() > MAX_BOX_SIZE || box.getYsize() > MAX_BOX_SIZE || box.getZsize() > MAX_BOX_SIZE) return false;
		if (box.distanceToSqr(new Vec3(camX, camY, camZ)) < ALWAYS_VISIBLE_DISTANCE * ALWAYS_VISIBLE_DISTANCE) return false;

		long now = System.nanoTime() / 1_000_000L;
		long key = positionKey(box, camX, camY, camZ);
		long age = now - state.kestrel$checkedAtMs();
		long recheckAfter = key == state.kestrel$positionKey() ? STILL_RECHECK_MS : MOVED_RECHECK_MS;

		if (age >= recheckAfter && state.kestrel$beginCheck()) {
			WORKER.execute(() -> check(state, level, box, camX, camY, camZ, key));
		}

		return age < MAX_ANSWER_AGE_MS && state.kestrel$isHidden();
	}

	private static void check(CullState state, Level level, AABB box, double camX, double camY, double camZ, long key) {
		boolean hidden = false;
		try {
			hidden = !OcclusionRaycaster.canSee(new BlockLookup(level), camX, camY, camZ,
					box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
		} catch (RuntimeException e) {
			// A chunk may change while it is being read. Draw the target and try again later.
			Kestrel.LOGGER.debug("Visibility check failed", e);
		} finally {
			state.kestrel$finishCheck(hidden, System.nanoTime() / 1_000_000L, key);
		}
	}

	/** Positions rounded to 1/16 block, mixed into one number. */
	private static long positionKey(AABB box, double camX, double camY, double camZ) {
		long key = 17;
		for (double value : new double[] {box.minX, box.minY, box.minZ, camX, camY, camZ}) {
			key = key * 0x9E3779B97F4A7C15L + (long) Math.floor(value * 16);
		}
		return key;
	}

	/** Remembers the last chunk, since consecutive blocks along a ray are usually in the same one. */
	private static final class BlockLookup implements OcclusionRaycaster.OpaqueBlocks {
		private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		private final Level level;
		private ChunkAccess chunk;
		private int chunkX;
		private int chunkZ;
		private boolean chunkKnown;

		BlockLookup(Level level) {
			this.level = level;
		}

		@Override
		public boolean isOpaque(int x, int y, int z) {
			if (level.isOutsideBuildHeight(y)) return false;
			int cx = SectionPos.blockToSectionCoord(x), cz = SectionPos.blockToSectionCoord(z);
			if (!chunkKnown || cx != chunkX || cz != chunkZ) {
				chunk = level.getChunk(cx, cz, ChunkStatus.FULL, false);
				chunkX = cx;
				chunkZ = cz;
				chunkKnown = true;
			}
			return chunk != null && chunk.getBlockState(pos.set(x, y, z)).isSolidRender();
		}
	}
}
