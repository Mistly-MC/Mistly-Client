//  ███╗   ███╗██╗███████╗████████╗██╗     ██╗   ██╗
//  ████╗ ████║██║██╔════╝╚══██╔══╝██║     ╚██╗ ██╔╝
//  ██╔████╔██║██║███████╗   ██║   ██║      ╚████╔╝
//  ██║╚██╔╝██║██║╚════██║   ██║   ██║       ╚██╔╝
//  ██║ ╚═╝ ██║██║███████║   ██║   ███████╗   ██║
//  ╚═╝     ╚═╝╚═╝╚══════╝   ╚═╝   ╚══════╝   ╚═╝
//
//  Mistly Client · https://mistly.cc
//  Code : https://github.com/Mistly-MC/Mistly-Client
//  Discord : https://discord.mistly.cc
//  Contact : hi@mistly.cc
//  Misty License 1.0 : free to use, modify and share, not to sell (LICENSE.txt)

package online.mistylauncher.client.world;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.HttpUtil;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.net.MistyNetwork;
import org.jspecify.annotations.Nullable;

/**
 * One's single player world, open to other Mistly players. It runs here, in this game: the relay
 * only takes the guests to it. Its port is on 127.0.0.1, so nobody else reaches it, and each guest
 * must be the account the relay announced ({@link #refuses}), which the game checks with Mojang as
 * on any server. Offline accounts are unknown to Mojang: the site checked their Mist ID before it
 * signed their ticket ({@link #proven}).
 */
public final class HostedWorld {
	public enum State {
		CLOSED, OPENING, OPEN, FAILED
	}

	public enum Access {
		FRIENDS, MISTLY, INVITED
	}

	public record Guest(UUID id, String name) {
	}

	/** Between two tries when the relay is lost: the guests are out, the world stays. */
	private static final int[] AGAIN_S = { 3, 6, 12, 25, 60 };

	private static volatile State state = State.CLOSED;
	private static volatile int failure;
	private static volatile Access access = Access.FRIENDS;
	private static final Set<UUID> INVITED = ConcurrentHashMap.newKeySet();
	private static final Set<UUID> BLOCKED = ConcurrentHashMap.newKeySet();
	/** Who comes through each connection of ours to the game, by its port on this side. */
	private static final Map<Integer, Guest> COMING = new ConcurrentHashMap<>();
	private static volatile @Nullable RelayLink relay;
	/** Changes when it is opened or closed: what an older one started stops. */
	private static volatile int opening;

	/** The world whose port was opened by us (it can stay so once closed: nobody gets in). */
	private static volatile @Nullable IntegratedServer ours;
	/** The game opens its port now, for us. */
	private static volatile boolean publishing;
	/** The world that is open. */
	private static @Nullable IntegratedServer server;

	private HostedWorld() {
	}

	/** Minecraft 1.20 and later: the versions it was made for. */
	public static boolean available(final Minecraft minecraft) {
		//? if >=1.20 {
		return MistyClient.config().network && minecraft.getSingleplayerServer() != null;
		//?} else {
		/*return false;
		*///?}
	}

	public static State state() {
		return state;
	}

	/** Why it did not open: the status of the site or of the relay. */
	public static int failure() {
		return failure;
	}

	public static Access access() {
		return access;
	}

	public static String address() {
		return WorldAddress.of(Minecraft.getInstance().getUser().getName());
	}

	/** The guests in the world now, on the render thread. */
	public static List<Guest> guests() {
		List<Guest> guests = new ArrayList<>();
		IntegratedServer world = server;
		if (world != null) {
			for (Guest guest : COMING.values()) {
				if (world.getPlayerList().getPlayer(guest.id()) != null && !guests.contains(guest)) {
					guests.add(guest);
				}
			}
			guests.sort(java.util.Comparator.comparing(guest -> guest.name().toLowerCase(Locale.ROOT)));
		}
		return guests;
	}

	public static boolean invited(final UUID player) {
		return INVITED.contains(player);
	}

	// ── opening, on the render thread ──

	public static void open() {
		Minecraft minecraft = Minecraft.getInstance();
		IntegratedServer world = minecraft.getSingleplayerServer();
		if (world == null || state == State.OPENING || state == State.OPEN) {
			return;
		}
		if (!world.isPublished()) {
			ours = world;
			publishing = true;
			boolean published;
			try {
				//? if >=26.2 {
				published = world.publishServer(net.minecraft.server.MinecraftServer.MultiplayerScope.LAN, HttpUtil.getAvailablePort());
				//?} else {
				/*published = world.publishServer(null, false, HttpUtil.getAvailablePort());
				*///?}
			} finally {
				publishing = false;
			}
			if (!published) {
				failed(0);
				return;
			}
		}
		if (server != world) {
			// another world: who was out of the last one is not out of this one
			BLOCKED.clear();
		}
		server = world;
		state = State.OPENING;
		int mine = ++opening;
		int port = world.getPort();
		WorldBridge.thread("Mistly world", () -> hold(mine, port));
	}

	public static void close() {
		opening++;
		state = State.CLOSED;
		RelayLink link = relay;
		relay = null;
		if (link != null) {
			// the guests first read why they are out
			java.util.concurrent.CompletableFuture.delayedExecutor(1, TimeUnit.SECONDS).execute(link::close);
		}
		IntegratedServer world = server;
		server = null;
		if (world != null) {
			List<Guest> guests = List.copyOf(COMING.values());
			world.execute(() -> {
				for (Guest guest : guests) {
					kick(world, guest.id(), "misty.world.ended");
				}
				//? if >=26.2 {
				if (ours == world && world.isPublished()) {
					world.unpublishServer();
				}
				//?}
			});
		}
		COMING.clear();
	}

	private static void failed(final int status) {
		failure = status;
		state = State.FAILED;
	}

	/** Each tick: the world is left, or the network turned off. */
	public static void tick(final Minecraft minecraft) {
		if (server != null && (minecraft.getSingleplayerServer() != server || !MistyClient.config().network)) {
			close();
			state = State.CLOSED;
		}
		if (ours != null && minecraft.getSingleplayerServer() == null) {
			ours = null;
			state = State.CLOSED;
		}
	}

	// ── who can come ──

	public static void access(final Access wanted) {
		access = wanted;
		tell();
	}

	public static void invite(final UUID player) {
		INVITED.add(player);
		BLOCKED.remove(player);
		tell();
	}

	/** Out, until the world is opened again another time or they are invited. */
	public static void exclude(final Guest guest) {
		BLOCKED.add(guest.id());
		INVITED.remove(guest.id());
		tell();
		IntegratedServer world = server;
		if (world != null) {
			world.execute(() -> kick(world, guest.id(), "misty.world.excluded"));
		}
	}

	private static void kick(final IntegratedServer world, final UUID player, final String why) {
		net.minecraft.server.level.ServerPlayer there = world.getPlayerList().getPlayer(player);
		if (there != null) {
			there.connection.disconnect(Component.literal(Component.translatable(why).getString()));
		}
	}

	/** The relay is told of a change, away from the render thread. */
	private static void tell() {
		RelayLink link = relay;
		if (link != null) {
			WorldBridge.thread("Mistly world: settings", () -> {
				try {
					link.send(settings());
				} catch (IOException e) {
					// lost: they are sent again with the next connection
				}
			});
		}
	}

	private static String settings() {
		JsonObject settings = new JsonObject();
		settings.addProperty("mode", access.name().toLowerCase(Locale.ROOT));
		settings.add("invited", ids(INVITED));
		settings.add("blocked", ids(BLOCKED));
		settings.addProperty("version", Versions.minecraftVersion());
		settings.addProperty("protocol", SharedConstants.getProtocolVersion());
		return settings.toString();
	}

	private static JsonArray ids(final Set<UUID> players) {
		JsonArray ids = new JsonArray();
		players.stream().limit(200).forEach(id -> ids.add(id.toString().replace("-", "")));
		return ids;
	}

	/**
	 * Asked by the game for each player who logs in: whether this one must stay out. Only the
	 * connections of the relay lead to a world opened by us, each for the account it announced.
	 */
	public static boolean refuses(final SocketAddress from, final UUID player) {
		if (!(from instanceof InetSocketAddress address)) {
			return false;
		}
		Guest guest = COMING.get(address.getPort());
		// a world the player opened to the local network by themselves: its other players come straight to it
		return guest == null ? ours != null : !guest.id().equals(player) || BLOCKED.contains(player);
	}

	/**
	 * Asked by the game before it checks a player with Mojang: an offline account (its id is of
	 * version 3) that the relay announced was proven by its Mist ID. {@link #refuses} still wants
	 * the id of its name, so nobody takes another one, nor a premium account, this way.
	 */
	public static boolean proven(final SocketAddress from) {
		Guest guest = from instanceof InetSocketAddress address ? COMING.get(address.getPort()) : null;
		return guest != null && guest.id().version() == 3;
	}

	/** The game opens the port of a world: ours is for this computer only. */
	public static @Nullable InetAddress door(final @Nullable InetAddress wanted) {
		return publishing ? InetAddress.getLoopbackAddress() : wanted;
	}

	/** The game announces the world on the local network: not ours. */
	public static boolean quiet() {
		return publishing;
	}

	// ── the relay, on a thread of its own ──

	private static void hold(final int mine, final int port) {
		int tries = 0;
		while (mine == opening) {
			long since = System.currentTimeMillis();
			int no = once(mine, port);
			if (mine != opening) {
				return;
			}
			if (System.currentTimeMillis() - since > 60_000) {
				tries = 0;
			}
			// said no, or opened elsewhere: trying again changes nothing
			if (no >= 400 && no < 500 && no != 429 || tries == AGAIN_S.length) {
				failed(no);
				return;
			}
			state = State.OPENING;
			try {
				Thread.sleep(AGAIN_S[tries++] * 1000L);
			} catch (InterruptedException e) {
				return;
			}
		}
	}

	/** Holds the world open as long as the relay does; then why it ended. */
	private static int once(final int mine, final int port) {
		CountDownLatch over = new CountDownLatch(1);
		int[] why = { 0 };
		RelayLink link;
		try {
			MistyNetwork.WorldTicket ticket = MistyNetwork.worldTicket(null);
			link = RelayLink.messages(ticket.socket("/v1/host"), ticket.ticket(), message -> {
				String type = heard(mine, port, ticket, message);
				if ("replaced".equals(type)) {
					why[0] = 409;
				}
			}, over::countDown);
			link.send(settings());
		} catch (MistyNetwork.WorldRefused e) {
			return e.status;
		} catch (RelayLink.Refused e) {
			return e.status;
		} catch (IOException e) {
			return 0;
		}
		relay = link;
		try {
			while (!over.await(1, TimeUnit.SECONDS)) {
				if (mine != opening) {
					break;
				}
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
		if (relay == link) {
			relay = null;
			link.close();
		}
		return why[0];
	}

	private static String heard(final int mine, final int port, final MistyNetwork.WorldTicket ticket, final String message) {
		try {
			JsonObject said = JsonParser.parseString(message).getAsJsonObject();
			String type = said.get("type").getAsString();
			if (mine != opening) {
				return type;
			}
			if ("open".equals(type)) {
				state = State.OPEN;
				MistyClient.LOG.info("Mistly world: open");
			} else if ("guest".equals(type)) {
				String hex = said.get("uuid").getAsString();
				Guest guest = new Guest(new UUID(Long.parseUnsignedLong(hex.substring(0, 16), 16), Long.parseUnsignedLong(hex.substring(16, 32), 16)),
					said.get("name").getAsString().replaceAll("[^A-Za-z0-9_]", ""));
				String id = said.get("id").getAsString();
				if (id.matches("[A-Za-z0-9_-]{16,64}")) {
					WorldBridge.thread("Mistly world: " + guest.name(), () -> welcome(guest, ticket, id, port));
				}
			}
			return type;
		} catch (RuntimeException e) {
			MistyClient.LOG.debug("Mistly world: message not understood", e);
			return "";
		}
	}

	/** Takes a guest from the relay to the game. */
	private static void welcome(final Guest guest, final MistyNetwork.WorldTicket ticket, final String id, final int port) {
		int from = 0;
		try (Socket game = new Socket()) {
			// who comes is known before the game sees the connection
			game.bind(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0));
			from = game.getLocalPort();
			COMING.put(from, guest);
			game.setTcpNoDelay(true);
			game.connect(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 5_000);
			RelayLink.join(ticket.socket("/v1/host/" + id), null, game, new byte[0]);
		} catch (IOException e) {
			MistyClient.LOG.debug("Mistly world: {} did not get in", guest.name(), e);
		} finally {
			COMING.remove(from);
		}
	}
}
