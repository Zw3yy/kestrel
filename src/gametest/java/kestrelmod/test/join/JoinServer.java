package kestrelmod.test.join;

import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Makes things happen around the player who joins. gradlew runJoinServer, then gradlew runJoinClient */
public final class JoinServer implements DedicatedServerModInitializer {
	private ServerPlayer player;
	private int ticks, left;

	@Override
	public void onInitializeServer() {
		if (!Boolean.getBoolean("kestrel.joinCheck")) return;
		JoinCheck.LOGGER.info("[JOIN] server, with Kestrel: {}", FabricLoader.getInstance().isModLoaded("kestrel"));
		ServerTickEvents.END_SERVER_TICK.register(this::tick);
	}

	private void tick(MinecraftServer server) {
		var players = server.getPlayerList().getPlayers();
		if (players.isEmpty()) {
			if (player != null && ++left == JoinCheck.JOINS) server.halt(false);
			player = null;
			return;
		}
		if (player == null) {
			player = players.getFirst();
			ticks = 0;
		}
		switch (++ticks) {
			case JoinCheck.EVENTS -> {
				for (int i = 0; i < 20; i++) run(server, "summon experience_orb ~" + (i % 5 + 2) + " ~1 ~3 {Value:5s}");
				for (int i = 0; i < 10; i++) run(server, "summon cow ~" + (i - 5) + " ~1 ~6");
				run(server, "fill ~-4 ~-1 ~-4 ~4 ~-1 ~-4 stone");
				run(server, "fill ~-4 ~ ~-4 ~4 ~ ~-4 redstone_wire");
				run(server, "setblock ~-5 ~ ~-4 redstone_block");
				run(server, "summon tnt ~10 ~1 ~10 {fuse:20}");
			}
			case JoinCheck.FAR_AWAY -> run(server, "tp @s " + JoinCheck.FAR_X + " 200 " + JoinCheck.FAR_Z);
			case JoinCheck.COMPARE -> JoinCheck.LOGGER.info("[JOIN] server sees {}", JoinCheck.deepBlocks(player.level()));
			default -> {
			}
		}
	}

	private void run(MinecraftServer server, String command) {
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withEntity(player).withLevel(player.level()).withPosition(player.position()).withSuppressedOutput(), command);
	}
}
