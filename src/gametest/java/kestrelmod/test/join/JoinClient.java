package kestrelmod.test.join;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.animal.cow.Cow;

public final class JoinClient implements ClientModInitializer {
	private int joins, ticks, cows, orbs;
	private long clicked;
	private boolean busy;

	@Override
	public void onInitializeClient() {
		if (!Boolean.getBoolean("kestrel.joinCheck")) return;
		JoinCheck.LOGGER.info("[JOIN] game, with Kestrel: {}", FabricLoader.getInstance().isModLoaded("kestrel"));
		ClientTickEvents.END_CLIENT_TICK.register(this::tick);
	}

	private void tick(Minecraft mc) {
		if (mc.gui.screen() instanceof DisconnectedScreen) {
			JoinCheck.LOGGER.error("[JOIN] FAILED, thrown out of the server after {} joins and {} ticks", joins, ticks);
			mc.stop();
			return;
		}
		if (mc.level == null) {
			if (busy || mc.gui.overlay() != null || !(mc.gui.screen() instanceof TitleScreen)) return;
			if (joins == JoinCheck.JOINS) {
				JoinCheck.LOGGER.info("[JOIN] PASSED");
				mc.stop();
				return;
			}
			busy = true;
			ticks = cows = orbs = 0;
			clicked = System.nanoTime();
			String address = "127.0.0.1:25599";
			mc.schedule(() -> ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(address),
					new ServerData("join check", address, ServerData.Type.OTHER), false, null));
			return;
		}
		if (mc.player == null || !busy || ticks == 0 && !mc.getConnection().hasClientLoaded()) return;
		if (ticks++ == 0) JoinCheck.LOGGER.info("[JOIN] in the world after {} ms", (System.nanoTime() - clicked) / 1_000_000);
		if (ticks < JoinCheck.FAR_AWAY) {
			int cowsNow = 0, orbsNow = 0;
			for (Entity entity : mc.level.entitiesForRendering()) {
				if (entity instanceof Cow) cowsNow++;
				if (entity instanceof ExperienceOrb) orbsNow++;
			}
			cows = Math.max(cows, cowsNow);
			orbs = Math.max(orbs, orbsNow);
		}
		if (ticks == JoinCheck.COMPARE) {
			int chunks = 0;
			for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
				if (mc.level.getChunkSource().hasChunk(mc.player.chunkPosition().x() + x, mc.player.chunkPosition().z() + z)) chunks++;
			}
			JoinCheck.LOGGER.info("[JOIN] game sees {}", JoinCheck.deepBlocks(mc.level));
			JoinCheck.LOGGER.info("[JOIN] most cows {}, most XP orbs {}, {} of 121 chunks around the player", cows, orbs, chunks);
		}
		if (ticks == JoinCheck.LEAVE) {
			joins++;
			mc.schedule(() -> {
				mc.disconnectFromWorld(Component.literal("done"));
				mc.gui.setScreen(new TitleScreen());
				busy = false;
			});
		}
	}
}
