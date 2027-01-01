package kestrelmod.test;

import kestrelmod.Kestrel;
import kestrelmod.client.settings.SettingsPage;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.phys.Vec3;

/** Takes the pictures for the mod page: KESTREL_ONLY=gallery gradlew runClientGameTest -PwithSettingsPage */
final class Gallery {
	private static final String[] ANIMALS = {"cow", "sheep", "pig", "sheep", "chicken"};

	static void run(ClientGameTestContext context) {
		context.getInput().resizeWindow(1920, 1080);
		context.waitTicks(5);
		context.setScreen(() -> SettingsPage.create(null));
		context.getInput().setCursorPos(1919, 1079);
		context.waitTicks(10);
		context.takeScreenshot("gallery-settings");
		context.setScreen(() -> null);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			var server = world.getServer();
			server.runCommand("gamemode spectator @a");
			server.runCommand("gamerule minecraft:spawn_mobs false");
			server.runCommand("time set 1000");
			context.getInput().pressKey(options -> options.keyToggleGui);

			server.runCommand("fill -12 -61 -40 12 -61 -18 polished_deepslate");
			server.runCommand("tp @a 0.5 -58.6 -22.2 180 32");
			context.waitTicks(40);
			orbs(context, world, false);
			orbs(context, world, true);

			server.runCommand("tp @a 0.5 -56.5 3 0 14");
			server.runCommand("fill -30 -61 10 30 -52 10 stone_bricks");
			for (int i = 0; i < 300; i++) {
				server.runCommand("summon " + ANIMALS[i * 7 % 11 % ANIMALS.length] + " " + (i % 20 * 1.2 - 11) + " -60 " + (13 + i / 20 * 1.3)
						+ " {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f],Color:" + i % 16 + "b}");
			}
			context.waitTicks(40);
			world.getConnection().waitForChunksRender();
			context.takeScreenshot("gallery-wall");
			server.runCommand("fill -30 -60 10 30 -52 10 air");
			context.waitTicks(30);
			context.takeScreenshot("gallery-behind");
			context.getInput().pressKey(options -> options.keyToggleGui);
		}
	}

	private static void orbs(ClientGameTestContext context, TestSingleplayerContext world, boolean merge) {
		boolean before = Kestrel.CONFIG.mergeXpOrbs;
		Kestrel.CONFIG.mergeXpOrbs = merge;
		world.getServer().runOnServer(server -> {
			for (int i = 0; i < 200; i++) ExperienceOrb.award(server.overworld(), new Vec3(0.5, -59, -26.5), 37);
		});
		context.waitTicks(25);
		int orbs = world.getServer().computeOnServer(server -> {
			int count = 0;
			for (Entity entity : server.overworld().getAllEntities()) if (entity instanceof ExperienceOrb) count++;
			return count;
		});
		Kestrel.LOGGER.info("[KESTREL-TEST] 200 rewards of 37 XP, merging {}: {} orbs", merge, orbs);
		context.takeScreenshot("gallery-orbs-" + (merge ? "kestrel" : "vanilla"));
		world.getServer().runCommand("kill @e[type=experience_orb]");
		context.waitTicks(10);
		Kestrel.CONFIG.mergeXpOrbs = before;
	}
}
