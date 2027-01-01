package kestrelmod.test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import kestrelmod.Kestrel;
import kestrelmod.client.CullState;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

public class KestrelClientTest implements FabricClientGameTest {
	private static final BlockPos HIDDEN_CHEST = new BlockPos(3, -60, 30);

	@Override
	public void runTest(ClientGameTestContext context) {
		if ("gallery".equals(System.getenv("KESTREL_ONLY"))) {
			Gallery.run(context);
			return;
		}
		if (FabricLoader.getInstance().isModLoaded("cloth-config") && FabricLoader.getInstance().isModLoaded("modmenu")) SettingsPageTest.run(context);
		if ("settings".equals(System.getenv("KESTREL_ONLY"))) return;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			if (String.valueOf(System.getenv("KESTREL_BENCH")).startsWith("hud")) {
				HudPixelTest.run(context);
				HudBenchmark.run(context, world);
				return;
			}
			MemoryTest.logShapeFingerprint();
			MemoryTest.checkThreadingDetector();
			HeapReport.write("heap");
			if ("dump".equals(System.getenv("KESTREL_HEAP"))) {
				HeapReport.dump("heap");
				return; // Only the dump was asked for.
			}
			if ("only".equals(System.getenv("KESTREL_HEAP"))) return;
			testUnfocusedFps(context);
			testXpOrbs(world);
			HudPixelTest.run(context);
			testCulling(context, world);
		}
	}

	private static void testUnfocusedFps(ClientGameTestContext context) {
		context.runOnClient(mc -> {
			int previous = Kestrel.CONFIG.unfocusedFps;
			Kestrel.CONFIG.unfocusedFps = 0;
			int vanilla = mc.getFramerateLimitTracker().getFramerateLimit();
			Kestrel.CONFIG.unfocusedFps = 7;
			int limited = mc.getFramerateLimitTracker().getFramerateLimit();
			Kestrel.CONFIG.unfocusedFps = previous;
			check(limited == vanilla, "limited to " + limited + " while focused");
			setFocused(mc, false);
			Kestrel.CONFIG.unfocusedFps = 7;
			int unfocused = mc.getFramerateLimitTracker().getFramerateLimit();
			Kestrel.CONFIG.unfocusedFps = previous;
			setFocused(mc, true);
			check(unfocused == 7, "limit was " + unfocused + " while unfocused");
			report("fps limit: focused=" + limited + " unfocused=" + unfocused);
		});
	}

	private static void setFocused(Minecraft mc, boolean focused) {
		try {
			Field field = mc.getWindow().getClass().getDeclaredField("focused");
			field.setAccessible(true);
			field.setBoolean(mc.getWindow(), focused);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static void testXpOrbs(TestSingleplayerContext world) {
		int[] off = awardXp(world, false);
		int[] on = awardXp(world, true);
		report("xp orbs: vanilla=" + off[0] + " kestrel=" + on[0] + ", total xp " + off[1] + " and " + on[1]);
		check(off[1] == 500 && on[1] == 500, "XP was lost or created");
		check(on[0] < off[0], "merging did not reduce orbs");
	}

	/** Returns the orb count and the total XP they hold. */
	private static int[] awardXp(TestSingleplayerContext world, boolean merge) {
		return world.getServer().computeOnServer(server -> {
			Kestrel.CONFIG.mergeXpOrbs = merge;
			Vec3 pos = new Vec3(0.5, -50, -30.5);
			for (int i = 0; i < 100; i++) ExperienceOrb.award(server.overworld(), pos, 5);
			int orbs = 0, xp = 0;
			for (Entity entity : server.overworld().getAllEntities()) {
				if (entity instanceof ExperienceOrb orb && !orb.isRemoved()) {
					orbs++;
					xp += orb.getValue() * countOf(orb);
				}
			}
			server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "kill @e[type=experience_orb]");
			return new int[] {orbs, xp};
		});
	}

	private static int countOf(ExperienceOrb orb) {
		try {
			Field count = ExperienceOrb.class.getDeclaredField("count");
			count.setAccessible(true);
			return count.getInt(orb);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static void testCulling(ClientGameTestContext context, TestSingleplayerContext world) {
		var server = world.getServer();
		server.runCommand("gamemode creative @a");
		server.runCommand("tp @a 0.5 -60 0.5 0 0");
		// Low enough that vanilla still draws the chunk sections behind it, as with a house or a hill.
		server.runCommand("fill -30 -61 10 30 -54 10 stone");
		server.runCommand("setblock 3 -60 30 chest");
		server.runCommand("summon pig 2.5 -60 7.5 {NoAI:1b,Tags:[\"front\"]}");
		server.runCommand("summon pig 0.5 -60 20.5 {NoAI:1b,CustomName:\"named\"}");
		for (int i = 0; i < 300; i++) {
			server.runCommand("summon husk " + (i % 20 - 9.5) + " -60 " + (18.5 + i / 20) + " {NoAI:1b,Silent:1b,PersistenceRequired:1b}");
		}
		context.waitTicks(40);
		world.getConnection().waitForChunksRender();

		context.runOnClient(mc -> {
			int hiddenHusks = 0, husks = 0;
			for (Mob mob : mobs(mc)) {
				boolean hidden = hidden(mob);
				if (mob.hasCustomName()) check(!hidden, "named mob was hidden");
				else if (mob.getZ() < 10) check(!hidden, "mob in front of the wall was hidden");
				else {
					husks++;
					if (hidden) hiddenHusks++;
				}
			}
			report("behind wall: " + hiddenHusks + "/" + husks + " mobs hidden");
			check(husks == 300, "expected 300 husks, client has " + husks);
			check(hiddenHusks == husks, "some mobs behind the wall are still drawn");
			check(chestHidden(mc), "chest behind the wall is still drawn");
		});
		context.takeScreenshot("wall");

		frameTimes(context, true, 100); // warm up both paths before measuring
		frameTimes(context, false, 100);
		StringBuilder times = new StringBuilder();
		long drawnOn = 0, drawnOff = 0;
		for (int round = 0; round < 4; round++) {
			long[] on = frameTimes(context, true, 60);
			long[] off = frameTimes(context, false, 60);
			times.append(' ').append(on[0]).append('/').append(off[0]);
			drawnOn = on[1];
			drawnOff = off[1];
			check(context.computeOnClient(mc -> mobs(mc).size()) == 302, "some test mobs died");
			check(drawnOff >= 300, "scene does not test culling, vanilla draws only " + drawnOff);
			check(drawnOn <= 3, "too many entities drawn with culling: " + drawnOn);
		}
		Kestrel.CONFIG.occlusionCulling = true;
		context.waitTicks(20);
		report("frame time median us, culling on/off:" + times);
		report("drawn entities, culling on/off: " + drawnOn + " / " + drawnOff);

		server.runCommand("fill -30 -60 10 30 -54 10 air");
		context.waitTicks(20);
		context.runOnClient(mc -> {
			for (Mob mob : mobs(mc)) check(!hidden(mob), "mob still hidden after the wall was removed");
			check(!chestHidden(mc), "chest still hidden after the wall was removed");
			report("wall removed: everything visible");
		});
		context.takeScreenshot("no-wall");
	}

	/** Median frame time in microseconds, and entities drawn in the last frame. */
	private static long[] frameTimes(ClientGameTestContext context, boolean culling, int ticks) {
		Kestrel.CONFIG.occlusionCulling = culling;
		context.waitTicks(20);
		List<Long> samples = new ArrayList<>();
		for (int i = 0; i < ticks; i++) {
			context.waitTick();
			samples.add(context.computeOnClient(Minecraft::getFrameTimeNs));
		}
		Collections.sort(samples);
		long drawn = context.computeOnClient(mc -> (long) mc.gameRenderer.gameRenderState().levelRenderState.lastEntityRenderStateCount);
		return new long[] {samples.get(samples.size() / 2) / 1000, drawn};
	}

	private static List<Mob> mobs(Minecraft mc) {
		List<Mob> mobs = new ArrayList<>();
		for (Entity entity : mc.level.entitiesForRendering()) if (entity instanceof Mob mob) mobs.add(mob);
		return mobs;
	}

	/** What the renderer itself last decided, not a fresh calculation. */
	private static boolean hidden(Entity entity) {
		return ((CullState) entity).kestrel$isHidden();
	}

	private static boolean chestHidden(Minecraft mc) {
		BlockEntity chest = mc.level.getBlockEntity(HIDDEN_CHEST);
		check(chest != null, "chest missing on client");
		return ((CullState) chest).kestrel$isHidden();
	}

	private static void report(String message) {
		Kestrel.LOGGER.info("[TEST] {}", message);
	}

	private static void check(boolean condition, String message) {
		if (!condition) throw new AssertionError(message);
	}
}
