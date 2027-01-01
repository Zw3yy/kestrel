package kestrelmod.test.terrain;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import kestrelmod.Kestrel;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;

/** A player arrives somewhere new, waits for the view to fill up, and flies on. Everything at normal game speed. */
final class FlightTest {
	private static final int VIEW = 16, MAX_FILL_TICKS = 400, REST_TICKS = 30;
	private static final int FLY_TICKS = Integer.parseInt(System.getenv().getOrDefault("KESTREL_FLY_TICKS", "1"));
	private static final double SPEED = Double.parseDouble(System.getenv().getOrDefault("KESTREL_FLY_SPEED", "40"));
	/** What to compare: Kestrel's chunk loading off or on, and how many chunks may be on their way to a player at once. */
	private static final String[] WAYS = System.getenv().getOrDefault("KESTREL_FLY", "off/0,on/0").split(",");
	private static final String[] WORLDS = {"overworld_vanilla", "overworld"};
	/** Three places in both ways, taking turns in who goes first. The first two are the warm-up, somewhere else. */
	private static final int[] ORDER, PLACE;

	static {
		if ("true".equals(System.getenv("KESTREL_FLY_RETURN"))) {
			// Come back to both places, which are saved by then.
			ORDER = new int[] {1, 0, 1, 0, 0, 1, 1, 0, 0, 1};
			PLACE = new int[] {0, 0, 1, 1, 2, 2, 1, 1, 2, 2};
		} else {
			ORDER = new int[] {1, 0, 0, 1, 1, 0, 0, 1};
			PLACE = new int[] {0, 0, 1, 1, 2, 2, 3, 3};
		}
	}

	private final MinecraftServer server;
	private final ServerPlayer player;
	private final EmbeddedChannel channel;
	private final int startX = 200_000 + (int) (System.currentTimeMillis() / 1000 % 30_000) * 800;
	private int run, tick, filledAt, half, rest;
	private long reads, lastTick, collecting, singleBefore;
	private final List<Integer> tasks = new ArrayList<>(), holders = new ArrayList<>(), generated = new ArrayList<>();
	private final List<Integer> tickMillis = new ArrayList<>(), sight = new ArrayList<>(), second = new ArrayList<>(), missing = new ArrayList<>();

	FlightTest(MinecraftServer server) {
		this.server = server;
		server.getPlayerList().setViewDistance(VIEW);
		server.getPlayerList().setSimulationDistance(12);
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-pilot"), false);
		ClientInformation usual = cookie.clientInformation();
		ClientInformation information = new ClientInformation(usual.language(), VIEW, usual.chatVisibility(), usual.chatColors(), usual.modelCustomisation(),
				usual.mainHand(), usual.textFilteringEnabled(), usual.allowsListing(), usual.particleStatus());
		player = new ServerPlayer(server, server.overworld(), cookie.gameProfile(), information);
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		channel = new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, new CommonListenerCookie(cookie.gameProfile(), cookie.latency(), information, cookie.transferred(), cookie.debugInfo()));
		player.setGameMode(GameType.CREATIVE);
		try {
			// As in singleplayer, where the client is in the same process.
			var field = player.connection.chunkSender.getClass().getDeclaredField("memoryConnection");
			field.setAccessible(true);
			field.set(player.connection.chunkSender, true);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
		arrive();
	}

	private ServerLevel level(String world) {
		for (ServerLevel each : server.getAllLevels()) if (each.dimension().identifier().getPath().equals(world)) return each;
		throw new AssertionError("no world " + world);
	}

	private void arrive() {
		String[] way = WAYS[ORDER[run]].split("/");
		Kestrel.CONFIG.fastChunkLoading = way[0].equals("on");
		TerrainStats.ticketLimit = Integer.parseInt(way[1]);
		tick = 0;
		collecting = collectingMillis();
		reads = TerrainStats.CHUNKS_READ.sum();
		filledAt = half = -1;
		tickMillis.clear();
		sight.clear();
		second.clear();
		tasks.clear();
		holders.clear();
		generated.clear();
		singleBefore = TerrainStats.SINGLE_THREAD_NANOS.sum() / 1_000_000;
		missing.clear();
		player.teleportTo(level(WORLDS[ORDER[run]]), startX, 200, PLACE[run] * 5000, Set.of(), 0, 0, true);
		lastTick = System.nanoTime();
	}

	/** True when everything is done. */
	boolean tick() {
		long now = System.nanoTime();
		int millis = (int) ((now - lastTick) / 1_000_000);
		lastTick = now;
		channel.outboundMessages().clear();
		player.connection.chunkSender.onChunkBatchReceivedByClient(64);
		if (rest > 0) {
			// Nothing may be left from the last run.
			boolean busy = false;
			for (ServerLevel level : server.getAllLevels()) busy |= level.getChunkSource().getPendingTasksCount() > 0;
			if (busy) rest = REST_TICKS;
			else if (--rest == 0) arrive();
			return false;
		}
		tickMillis.add(millis);
		TerrainStats.RUNNING.forEach((thread, since) -> {
			if (now - since < 300_000_000 || tick % 5 != 0) return;
			StringBuilder stack = new StringBuilder();
			for (StackTraceElement frame : thread.getStackTrace()) {
				String type = frame.getClassName();
				stack.append(' ').append(type.substring(type.lastIndexOf('.') + 1)).append('.').append(frame.getMethodName()).append(':').append(frame.getLineNumber());
			}
			Kestrel.LOGGER.info("[SLOW] flight {} tick {} busy for {} ms:{}", run - 1, tick, (now - since) / 1_000_000, stack);
		});

		ChunkMap chunks = player.level().getChunkSource().chunkMap;
		ChunkPos center = player.chunkPosition();
		int[] count = {0, 0, VIEW + 1};
		player.getChunkTrackingView().forEach(pos -> {
			count[0]++;
			if (chunks.getChunkToSend(pos.pack()) != null && !player.connection.chunkSender.isPending(pos.pack())) return;
			count[1]++;
			count[2] = Math.min(count[2], Math.max(Math.abs(pos.x() - center.x()), Math.abs(pos.z() - center.z())));
		});
		if (filledAt < 0) {
			if (tick % 20 == 0) {
				second.add(count[0] - count[1]);
				tasks.add(player.level().getChunkSource().getPendingTasksCount());
				holders.add(chunks.size());
				generated.add((int) (TerrainStats.SINGLE_THREAD_NANOS.sum() / 1_000_000 - singleBefore));
			}
			if (half < 0 && count[1] < count[0] / 2) half = tick;
			if (count[1] == 0 || tick == MAX_FILL_TICKS) filledAt = tick;
		} else {
			missing.add(count[1] * 100 / count[0]);
			sight.add(count[2] - 1);
			player.setPos(player.getX() + SPEED / 20, 200, player.getZ());
			player.level().getChunkSource().move(player);
		}
		tick++;
		if (filledAt < 0 || tick < filledAt + (PLACE[run] == 0 ? 1 : FLY_TICKS)) return false;

		if (PLACE[run] > 0) {
			List<Integer> sorted = tickMillis.stream().sorted().toList();
			Kestrel.LOGGER.info(String.format(Locale.ROOT, "[TERRAIN] flight %d, %s: half of the view after %.1f s, all after %.1f s; at %.0f blocks/s %.0f%% missing, sight %.1f chunks (worst %d); ticks: 95%% under %d ms, longest %d ms; %d ms of garbage collection",
					run - 1, WAYS[ORDER[run]], half / 20.0, filledAt / 20.0, SPEED, average(missing), average(sight), sight.stream().min(Integer::compare).orElse(0),
					sorted.get(sorted.size() * 95 / 100), sorted.getLast(), collectingMillis() - collecting));
			Kestrel.LOGGER.info("[TERRAIN]   flight {} each second: at the player {}, loading or loaded {}, waiting for the main thread {}, single thread ms {}; {} chunks read from disk", run - 1, second, holders, tasks, generated, TerrainStats.CHUNKS_READ.sum() - reads);
		} else {
			Kestrel.LOGGER.info("[TERRAIN] warm-up, {}: {} ticks", WAYS[ORDER[run]], filledAt);
		}
		if (++run == ORDER.length) return true;
		// A small, quiet place, so that the worlds under test can finish and unload.
		player.teleportTo(level("the_end_vanilla_again"), 100, 200, 0, Set.of(), 0, 0, true);
		rest = REST_TICKS;
		return false;
	}

	private static long collectingMillis() {
		return java.lang.management.ManagementFactory.getGarbageCollectorMXBeans().stream().mapToLong(bean -> bean.getCollectionTime()).sum();
	}

	private static double average(List<Integer> values) {
		return values.stream().mapToInt(i -> i).average().orElse(0);
	}
}
