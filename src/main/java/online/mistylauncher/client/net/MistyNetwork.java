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

package online.mistylauncher.client.net;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.exceptions.AuthenticationException;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.achievements.Achievements;
import online.mistylauncher.client.config.LauncherLink;
import online.mistylauncher.client.cosmetics.Cosmetic;
import online.mistylauncher.client.cosmetics.Outfit;

/**
 * The Misty network ({@code mistly.cc/api/client}): tells the other Misty players
 * you are one of them and what you wear, and asks the same about the players around.
 *
 * <p>The account is proven the way a Minecraft server does it: the game "joins" a random server
 * id at Mojang's session service and the Misty site checks it there, so nobody can pose as someone
 * else and the Minecraft token never leaves the game. Offline accounts cannot be proven this way:
 * the launcher proves them with their Mist ID and leaves the token for the game ({@link #restore}).
 *
 * <p>Everything runs on one background thread; the game thread only hands over the list of
 * players around ({@link #tick}).
 */
public final class MistyNetwork {
	private static final String API = System.getProperty("misty.api", "https://mistly.cc/api/client");
	private static final Duration TIMEOUT = Duration.ofSeconds(10);
	/** A sign of life at least this often (the site forgets a player after 3 minutes). */
	private static final long PRESENCE_EVERY_MS = 60_000;
	/** A player around is asked about again after this long. */
	private static final long LOOKUP_FRESH_MS = 60_000;
	private static final int LOOKUP_BATCH = 100;
	private static final long LOGIN_RETRY_MIN_MS = 60_000;
	private static final long LOGIN_RETRY_MAX_MS = 1_800_000;
	/**
	 * Proving the account costs a "join" at Mojang's session service, which also serves the game
	 * when it joins a server, and Mojang answers 429 (too many requests) when an account joins too
	 * often. So the Misty token is kept between game sessions (one proof, not one per start), the
	 * first proof waits a little after the game starts, and none is made just after a server join
	 * began.
	 */
	private static final long FIRST_LOGIN_DELAY_MS = 20_000;
	private static final long QUIET_AFTER_CONNECT_MS = 30_000;
	/** A token refused this soon after the proof means something is wrong: back off, do not loop. */
	private static final long FRESH_TOKEN_MS = 300_000;

	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
	private static final SecureRandom RANDOM = new SecureRandom();

	private static ScheduledExecutorService worker;
	/**
	 * The conversations have their own thread: on the network thread they waited behind the
	 * presence, the players around and the emotes (up to a minute with a slow site or a modpack
	 * full of players), and the window looked like it never loaded.
	 */
	private static java.util.concurrent.ExecutorService chat;
	private static Minecraft minecraft;
	/** Players in the player list of the current server (written by the game thread). */
	private static volatile List<UUID> around = List.of();
	/**
	 * The players around with an offline id (an offline-mode server makes it from the name) and
	 * the id of the Minecraft account of their name: a Mistly player is known by the latter.
	 */
	private static volatile Map<UUID, UUID> accounts = Map.of();
	private static int ticks;
	/** When the game last started joining a server (game thread). */
	private static volatile long connectedAt;
	private static boolean connected;

	// state of the background thread
	private static volatile String token;
	private static long loggedInAt;
	private static volatile long nextLogin;
	/** No proof tried yet: only the wait after the start holds it back. */
	private static volatile boolean firstWait = true;
	private static long loginDelay = LOGIN_RETRY_MIN_MS;
	private static long lastPresence;
	/** What the last sign of life said is worn (null: to send again). */
	private static String sentLook;
	/** The Misty site counts this account among the first Misty players (early player cape). */
	private static volatile boolean early;

	private MistyNetwork() {
	}

	public static void start(final Minecraft client) {
		minecraft = client;
		nextLogin = System.currentTimeMillis() + FIRST_LOGIN_DELAY_MS;
		worker = Executors.newSingleThreadScheduledExecutor(runnable -> {
			Thread thread = new Thread(runnable, "Misty network");
			thread.setDaemon(true);
			return thread;
		});
		chat = Executors.newSingleThreadExecutor(runnable -> {
			Thread thread = new Thread(runnable, "Misty chat");
			thread.setDaemon(true);
			return thread;
		});
		worker.scheduleWithFixedDelay(MistyNetwork::step, 2, 3, TimeUnit.SECONDS);
		// the emotes: yours sent as soon as they start or end, the others' asked each second
		worker.scheduleWithFixedDelay(MistyNetwork::emotes, 3, 1, TimeUnit.SECONDS);
	}

	/** Game thread, every tick: once a second, notes who is in the player list. */
	public static void tick(final Minecraft client) {
		boolean nowConnected = client.getConnection() != null;
		// the game "joins" at Mojang while the connecting screen shows, before it has a connection:
		// our own join must not come in between, or the server finds our server id instead of its
		// own and refuses the player
		if (Versions.screen() instanceof ConnectScreen) {
			connectedAt = System.currentTimeMillis();
		} else if (nowConnected && !connected) {
			connectedAt = System.currentTimeMillis();
		}
		connected = nowConnected;
		playingOn = playingOn(client);
		activity = activity(client);
		if (++ticks < 20) {
			return;
		}
		ticks = 0;
		ClientPacketListener connection = client.getConnection();
		if (connection == null || client.player == null) {
			if (!around.isEmpty()) {
				around = List.of();
				MistyPlayers.clear();
			}
			return;
		}
		List<UUID> ids = new ArrayList<>();
		Map<UUID, UUID> named = new java.util.HashMap<>();
		for (PlayerInfo info : connection.getOnlinePlayers()) {
			UUID id = Versions.id(info.getProfile());
			// real accounts (version 4) and offline accounts (version 3, those linked to a Mist ID); NPC ids are other versions
			if (!MistyPlayers.isSelf(id) && (id.version() == 4 || id.version() == 3)) {
				ids.add(id);
				UUID account = id.version() == 3 ? online.mistylauncher.client.cosmetics.SkinsByName.id(Versions.name(info.getProfile())) : null;
				if (account != null) {
					named.put(id, account);
				}
			}
		}
		around = ids;
		accounts = named;
	}

	/** When the game closes: the other players stop seeing you right away. */
	public static void stop() {
		if (worker == null) {
			return;
		}
		worker.shutdownNow();
		chat.shutdownNow();
		if (token != null) {
			JsonObject body = new JsonObject();
			body.addProperty("bye", true);
			try {
				post("/presence", body, Duration.ofSeconds(2));
			} catch (IOException | InterruptedException | RuntimeException e) {
				// closing anyway: the site forgets the player by itself after a few minutes
			}
		}
	}

	private static void step() {
		try {
			if (!MistyClient.config().network) {
				if (token != null) {
					JsonObject body = new JsonObject();
					body.addProperty("bye", true);
					post("/presence", body, TIMEOUT);
					token = null;
				}
				MistyPlayers.clear();
				Friends.reset();
				return;
			}
			long now = System.currentTimeMillis();
			if (token == null) {
				restore();
			}
			if (token == null) {
				if (now < nextLogin || now - connectedAt < QUIET_AFTER_CONNECT_MS) {
					return;
				}
				login();
				if (token == null) {
					return;
				}
			}
			// each part on its own: a mod of a modpack that breaks one (the outfit read by look(),
			// say) must not keep the friends and the conversations from loading
			part("presence", () -> {
				JsonObject look = look();
				if (now - lastPresence >= PRESENCE_EVERY_MS || !look.toString().equals(sentLook)) {
					presence(look);
				}
			});
			part("players", MistyNetwork::lookup);
			part("friends", () -> friends(now));
			part("outfit", () -> outfit(now));
			part("achievements", () -> achievements(now));
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		} catch (IOException | RuntimeException e) {
			// site unreachable: the next step tries again
			MistyClient.LOG.debug("Misty network", e);
		}
	}

	private interface Part {
		void run() throws IOException, InterruptedException;
	}

	private static void part(final String name, final Part part) throws InterruptedException {
		if (token == null) {
			return;
		}
		try {
			part.run();
		} catch (IOException | RuntimeException e) {
			MistyClient.LOG.debug("Misty network: {}", name, e);
		}
	}

	/** Whether this account may wear the early player cape (the Misty site says so at sign-in). */
	public static boolean early() {
		return early;
	}

	// ── the outfit, kept by the Misty site for the account (found again on another PC) ──

	/** The outfit and the cosmetics allowed are asked again this often (and right after signing in). */
	private static final long OUTFIT_EVERY_MS = 300_000;
	/** A save that failed is tried again after this. */
	private static final long OUTFIT_RETRY_MS = 30_000;
	private static long lastOutfit;
	/** The server of the last sign of life: joining a partner's one can unlock a cape. */
	private static String sentServer = "";
	private static long nextOutfitSave;

	/**
	 * Asks the site which cosmetics this account may wear and the outfit it keeps for it: a newer
	 * one (chosen on another PC) is worn here. Saves the outfit chosen here (or in the launcher)
	 * that the site does not have yet.
	 */
	private static void outfit(final long now) throws IOException, InterruptedException {
		boolean ask = now - lastOutfit >= OUTFIT_EVERY_MS;
		boolean save = LauncherLink.pending() && now >= nextOutfitSave;
		if (ask) {
			lastOutfit = now;
			HttpResponse<String> allowed = get("/cosmetics/" + minecraft.getUser().getProfileId());
			if (allowed.statusCode() == 200) {
				JsonObject lists = JsonParser.parseString(allowed.body()).getAsJsonObject();
				java.util.Set<String> ids = new java.util.HashSet<>();
				for (var id : lists.getAsJsonArray("cosmetics")) {
					ids.add(id.getAsString());
				}
				java.util.Set<String> off = new java.util.HashSet<>();
				if (lists.has("disabled")) {
					for (var id : lists.getAsJsonArray("disabled")) {
						off.add(id.getAsString());
					}
				}
				boolean unlocked = online.mistylauncher.client.cosmetics.Allowed.refused(Cosmetic.SHATTERED_CAPE) && ids.contains(Cosmetic.SHATTERED_CAPE.id());
				online.mistylauncher.client.cosmetics.Allowed.set(ids, off);
				if (unlocked) {
					minecraft.execute(() -> online.mistylauncher.client.ui.Toasts.show(
						net.minecraft.network.chat.Component.translatable("misty.cosmetic.unlocked"),
						net.minecraft.network.chat.Component.translatable("misty.cosmetic.unlocked.shattered")));
				}
			}
			HttpResponse<String> kept = get("/outfit");
			if (expired(kept)) {
				return;
			}
			if (kept.statusCode() == 200 && !LauncherLink.pending()) {
				var saved = JsonParser.parseString(kept.body()).getAsJsonObject().get("outfit");
				if (saved != null && saved.isJsonObject()) {
					JsonObject outfit = saved.getAsJsonObject();
					if (outfit.has("at") && outfit.get("at").getAsLong() > LauncherLink.at()) {
						minecraft.execute(() -> LauncherLink.apply(outfit));
					}
				} else {
					// the site keeps none for this account yet: the one here becomes it
					save = now >= nextOutfitSave;
				}
			}
		}
		if (!save) {
			return;
		}
		String sent = LauncherLink.body().toString();
		HttpResponse<String> response = post("/outfit", LauncherLink.body(), TIMEOUT);
		if (expired(response)) {
			return;
		}
		if (response.statusCode() != 200) {
			nextOutfitSave = now + OUTFIT_RETRY_MS;
			return;
		}
		JsonObject saved = JsonParser.parseString(response.body()).getAsJsonObject().getAsJsonObject("outfit");
		long at = saved.get("at").getAsLong();
		minecraft.execute(() -> LauncherLink.saved(at, sent));
	}

	private static volatile boolean proofFailed;

	private static void loginFailed() {
		proofFailed = true;
		nextLogin = System.currentTimeMillis() + loginDelay;
		loginDelay = Math.min(loginDelay * 2, LOGIN_RETRY_MAX_MS);
	}

	private static void login() throws IOException, InterruptedException {
		if (Versions.screen() instanceof ConnectScreen) {
			return;
		}
		firstWait = false;
		User user = minecraft.getUser();
		byte[] random = new byte[20];
		RANDOM.nextBytes(random);
		String serverId = HexFormat.of().formatHex(random);
		// logged, to see how often Mistly uses a join of the account (Mojang limits them)
		MistyClient.LOG.info("Mistly network: proving the account to Mojang (join)");
		try {
			//? if >=1.21.9 {
			minecraft.services().sessionService().joinServer(user.getProfileId(), user.getAccessToken(), serverId);
			//?} else {
			/*minecraft.getMinecraftSessionService().joinServer(user.getProfileId(), user.getAccessToken(), serverId);
			*///?}
		} catch (AuthenticationException e) {
			// offline account, or Mojang unreachable
			loginFailed();
			return;
		}
		JsonObject body = new JsonObject();
		body.addProperty("name", user.getName());
		body.addProperty("serverId", serverId);
		HttpResponse<String> response = post("/login", body, TIMEOUT);
		if (response.statusCode() != 200) {
			loginFailed();
			return;
		}
		JsonObject answer = JsonParser.parseString(response.body()).getAsJsonObject();
		token = answer.get("token").getAsString();
		early = answer.has("early") && answer.get("early").getAsBoolean();
		lastOutfit = 0;
		loggedInAt = System.currentTimeMillis();
		save(user.getProfileId());
		lastPresence = 0;
		sentLook = null;
	}

	/**
	 * What you wear, for the others: the back and the hat (the bunny ears too), the wings and
	 * their colour, the Minime and its shoulder. Nothing when the cosmetics are turned off.
	 */
	private static JsonObject look() {
		JsonObject body = new JsonObject();
		boolean shown = MistyClient.config().cosmetics;
		Outfit outfit = online.mistylauncher.client.cosmetics.Extras.outfit();
		String tint = online.mistylauncher.client.cosmetics.Extras.wings();
		int side = online.mistylauncher.client.cosmetics.Extras.minime();
		body.addProperty("cosmetic", shown ? outfit.back().id() : "");
		body.addProperty("hat", shown ? outfit.hat().id() : "");
		body.addProperty("wings", tint != null ? online.mistylauncher.client.cosmetics.Extras.wingsId(tint) : "");
		body.addProperty("wingsTint", tint != null && online.mistylauncher.client.cosmetics.Extras.tinted(tint) ? tint : "");
		body.addProperty("pet", side != 0 ? Cosmetic.MINIME.id() : "");
		body.addProperty("petSide", side < 0 ? "right" : side > 0 ? "left" : "");
		body.addProperty("petSkin", side != 0 ? online.mistylauncher.client.cosmetics.MinimeSkin.clean(MistyClient.config().minimeSkin) : "");
		// where you play, for your friends and the Mistly players of the same server ("" : hidden)
		body.addProperty("server", playingOn);
		body.addProperty("activity", activity);
		body.addProperty("nearby", MistyClient.config().appearNearby);
		return body;
	}

	/** The server you play on as you typed it; "" in single player, on LAN, or when you hide it (game thread writes it). */
	private static volatile String playingOn = "";
	/** Where you are: "menu", "singleplayer", "lan", "server" or "hidden" (on a server you hide). */
	private static volatile String activity = "menu";

	private static String activity(final Minecraft client) {
		if (client.level == null) {
			return "menu";
		}
		if (client.getSingleplayerServer() != null) {
			return "singleplayer";
		}
		net.minecraft.client.multiplayer.ServerData server = client.getCurrentServer();
		if (server == null) {
			return "menu";
		}
		if (server.isLan()) {
			return "lan";
		}
		return MistyClient.config().shareServer ? "server" : "hidden";
	}

	/** The server to share: "" in single player, on LAN, or when it is hidden in the settings. */
	private static String playingOn(final Minecraft client) {
		if (!MistyClient.config().shareServer || client.getSingleplayerServer() != null) {
			return "";
		}
		net.minecraft.client.multiplayer.ServerData server = client.getCurrentServer();
		return server == null || server.isLan() ? "" : server.ip.trim().toLowerCase(java.util.Locale.ROOT);
	}

	// ── the Mistly players of the same server, and the profiles ──

	/** A Mistly player on the same server network as you: a friend already, or a request on the way ("sent", "received", ""). */
	public record Nearby(String uuid, String name, boolean friend, String pending) {
	}

	/**
	 * A player's profile: in game ("game", with how long and, for a friend who shows it, the
	 * server), in the launcher ("launcher", with its page) or "offline"; and your friends in common.
	 */
	public record Profile(String uuid, String name, boolean staff, boolean offline, boolean friend, String pending, String status, long since,
		String activity, String page, String server, List<String> mutual) {
	}

	/** The Mistly players on the same server network as you ({@code GET /nearby}); an empty list when unknown. */
	public static void nearby(final java.util.function.Consumer<List<Nearby>> done) {
		ask(() -> {
			HttpResponse<String> response = get("/nearby");
			if (expired(response) || response.statusCode() != 200) {
				return List.<Nearby>of();
			}
			List<Nearby> players = new ArrayList<>();
			for (JsonElement element : JsonParser.parseString(response.body()).getAsJsonObject().getAsJsonArray("players")) {
				JsonObject p = element.getAsJsonObject();
				String name = text(p, "name");
				if (!name.isEmpty()) {
					players.add(new Nearby(text(p, "uuid"), name, p.has("friend") && p.get("friend").getAsBoolean(), text(p, "pending")));
				}
			}
			return players;
		}, List.of(), done);
	}

	/** A player's profile ({@code GET /profile/<uuid>}); null when it cannot be read. */
	public static void profile(final String uuid, final java.util.function.Consumer<Profile> done) {
		if (!FRIEND_UUID.matcher(uuid).matches()) {
			done.accept(null);
			return;
		}
		ask(() -> {
			HttpResponse<String> response = get("/profile/" + uuid);
			if (expired(response) || response.statusCode() != 200) {
				return null;
			}
			JsonObject p = JsonParser.parseString(response.body()).getAsJsonObject();
			List<String> mutual = new ArrayList<>();
			if (p.has("mutual") && p.get("mutual").isJsonArray()) {
				p.getAsJsonArray("mutual").forEach(u -> mutual.add(u.getAsString()));
			}
			return new Profile(text(p, "uuid"), text(p, "name"), p.has("staff") && p.get("staff").getAsBoolean(), p.has("offline") && p.get("offline").getAsBoolean(),
				p.has("friend") && p.get("friend").getAsBoolean(), text(p, "pending"), text(p, "status"), p.has("since") ? p.get("since").getAsLong() : 0L,
				text(p, "activity"), text(p, "page"), text(p, "server"), mutual);
		}, null, done);
	}

	/** Asks {@code uuid} to be your friend ({@code POST /friends/request}): "sent", "accepted", "friends", or null when it failed. */
	public static void requestFriend(final String uuid, final java.util.function.Consumer<String> done) {
		if (!FRIEND_UUID.matcher(uuid).matches()) {
			done.accept(null);
			return;
		}
		ask(() -> {
			JsonObject body = new JsonObject();
			body.addProperty("uuid", uuid);
			HttpResponse<String> response = post("/friends/request", body, TIMEOUT);
			if (expired(response) || response.statusCode() != 200) {
				return null;
			}
			refreshFriends();
			return text(JsonParser.parseString(response.body()).getAsJsonObject(), "status");
		}, null, done);
	}

	/** A request to the site, the way the conversations ask: on the network thread, the answer on the game thread. */
	private interface Request<T> {
		T send() throws IOException, InterruptedException;
	}

	private static <T> void ask(final Request<T> request, final T failed, final java.util.function.Consumer<T> done) {
		if (worker == null) {
			done.accept(failed);
			return;
		}
		chat.execute(() -> {
			T answer = failed;
			try {
				if (token != null && MistyClient.config().network) {
					answer = request.send();
				}
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			} catch (IOException | RuntimeException e) {
				MistyClient.LOG.debug("Misty network: request failed", e);
			}
			T read = answer;
			minecraft.execute(() -> done.accept(read));
		});
	}

	private static void presence(final JsonObject body) throws IOException, InterruptedException {
		HttpResponse<String> response = post("/presence", body, TIMEOUT);
		if (expired(response)) {
			return;
		}
		lastPresence = System.currentTimeMillis();
		// the token works: the next failed proof starts from the shortest wait again
		if (lastPresence - loggedInAt > FRESH_TOKEN_MS) {
			loginDelay = LOGIN_RETRY_MIN_MS;
		}
		sentLook = body.toString();
		String server = body.get("server").getAsString();
		if (!server.equals(sentServer)) {
			sentServer = server;
			if (!server.isEmpty()) {
				// the site just learnt where you play: what you may wear is read again now
				lastOutfit = 0;
			}
		}
	}

	private static void lookup() throws IOException, InterruptedException {
		long now = System.currentTimeMillis();
		List<UUID> ask = new ArrayList<>();
		Map<UUID, UUID> named = accounts;
		int sent = 0;
		for (UUID id : around) {
			MistyPlayers.Entry entry = MistyPlayers.get(id);
			if (entry == null || now - entry.fetchedAt() >= LOOKUP_FRESH_MS) {
				// an offline player is asked by two ids (see asked)
				int cost = named.containsKey(id) ? 2 : 1;
				if (sent + cost > LOOKUP_BATCH) {
					break;
				}
				ask.add(id);
				sent += cost;
			}
		}
		if (ask.isEmpty()) {
			return;
		}
		Map<String, UUID> asked = asked(ask);
		JsonArray uuids = new JsonArray();
		asked.keySet().forEach(uuids::add);
		JsonObject body = new JsonObject();
		body.add("uuids", uuids);
		HttpResponse<String> response = post("/players", body, TIMEOUT);
		if (expired(response) || response.statusCode() != 200) {
			return;
		}
		JsonObject players = JsonParser.parseString(response.body()).getAsJsonObject().getAsJsonObject("players");
		for (UUID id : ask) {
			MistyPlayers.put(id, false, Outfit.NONE, null, 0, "");
		}
		for (Map.Entry<String, JsonElement> player : players.entrySet()) {
			JsonObject data = player.getValue().getAsJsonObject();
			String cosmetic = data.has("cosmetic") ? data.get("cosmetic").getAsString() : "";
			String hat = data.has("hat") ? data.get("hat").getAsString() : "";
			// the wings (and their colour) and the Minime (and its shoulder)
			String wings = online.mistylauncher.client.cosmetics.Extras.wingsOf(text(data, "wings"), text(data, "wingsTint"));
			int minime = text(data, "pet").equals(Cosmetic.MINIME.id()) ? "right".equals(text(data, "petSide")) ? -1 : 1 : 0;
			String minimeSkin = minime != 0 ? online.mistylauncher.client.cosmetics.MinimeSkin.clean(text(data, "petSkin")) : "";
			UUID local = asked.get(player.getKey());
			MistyPlayers.put(local != null ? local : UUID.fromString(player.getKey()), true, Outfit.of(cosmetic, hat), wings, minime, minimeSkin);
		}
	}

	/**
	 * The ids to send for these players, each with the player it is for: their own, and for an
	 * offline player also the id of the account of their name (a Mistly player on an offline-mode
	 * server is known by it).
	 */
	private static Map<String, UUID> asked(final List<UUID> players) {
		Map<UUID, UUID> named = accounts;
		Map<String, UUID> asked = new java.util.LinkedHashMap<>();
		for (UUID id : players) {
			asked.put(id.toString(), id);
			UUID account = named.get(id);
			if (account != null) {
				asked.putIfAbsent(account.toString(), id);
			}
		}
		return asked;
	}

	private static long lastFriends;

	/**
	 * Every 20 seconds: your friends, their unread messages and requests ({@code GET /friends}),
	 * then which of them are online ({@code POST /players}), for the notifications of {@link Friends}.
	 */
	private static void friends(final long now) throws IOException, InterruptedException {
		if (now - lastFriends < Friends.EVERY_MS) {
			return;
		}
		lastFriends = now;
		HttpResponse<String> response = get("/friends");
		if (expired(response) || response.statusCode() != 200) {
			return;
		}
		JsonObject list = JsonParser.parseString(response.body()).getAsJsonObject();
		java.util.Set<String> online = new java.util.HashSet<>();
		JsonArray uuids = Friends.uuids(list, LOOKUP_BATCH);
		if (uuids.size() > 0) {
			JsonObject body = new JsonObject();
			body.add("uuids", uuids);
			HttpResponse<String> players = post("/players", body, TIMEOUT);
			if (expired(players) || players.statusCode() != 200) {
				return;
			}
			JsonObject answer = JsonParser.parseString(players.body()).getAsJsonObject();
			for (String key : List.of("players", "launcher")) {
				if (answer.has(key) && answer.get(key).isJsonObject()) {
					answer.getAsJsonObject(key).entrySet().forEach(entry -> online.add(entry.getKey()));
				}
			}
		}
		Friends.update(list, online, now);
	}

	/** The achievements are read again this often (and right after one is got, or their list opened). */
	private static final long ACHIEVEMENTS_EVERY_MS = 600_000;
	private static long lastAchievements;
	private static volatile boolean achievementsWanted = true;

	/**
	 * The advancements got in every version ({@code /achievements}): what waits is sent, and the
	 * site answers with the whole list, kept by {@link Achievements}.
	 */
	private static void achievements(final long now) throws IOException, InterruptedException {
		UUID self = minecraft.getUser().getProfileId();
		if (self == null) {
			return;
		}
		JsonObject send = Achievements.toSend(self.toString());
		if (send == null && !achievementsWanted && now - lastAchievements < ACHIEVEMENTS_EVERY_MS) {
			return;
		}
		lastAchievements = now;
		achievementsWanted = false;
		HttpResponse<String> response = send == null ? get("/achievements") : post("/achievements", send, TIMEOUT);
		if (expired(response) || response.statusCode() != 200) {
			return;
		}
		Achievements.answered(self.toString(), JsonParser.parseString(response.body()).getAsJsonObject(), send);
	}

	/** The achievements are sent or read again at the next step (one was got, or their list opened). */
	public static void refreshAchievements() {
		achievementsWanted = true;
	}

	/** The emote you play in a world, as sent last ("" none; null: not sent yet). */
	private static String sentEmote;

	/**
	 * Each second: the emote you play goes to the site when it changed, and the emotes of the
	 * Mistly players around are asked (only when there are some).
	 */
	private static void emotes() {
		try {
			if (token == null || !MistyClient.config().network) {
				sentEmote = null;
				return;
			}
			String playing = online.mistylauncher.client.features.Emotes.inWorld();
			// an emote for two (piggyback) names the other player
			String with = online.mistylauncher.client.features.Emotes.withInWorld();
			String sending = with.isEmpty() ? playing : playing + "|" + with;
			if (!sending.equals(sentEmote)) {
				JsonObject body = new JsonObject();
				body.addProperty("emote", playing);
				if (!with.isEmpty()) {
					body.addProperty("with", with);
				}
				HttpResponse<String> response = post("/emote", body, TIMEOUT);
				if (!expired(response) && response.statusCode() / 100 == 2) {
					sentEmote = sending;
				}
			}
			List<UUID> ask = MistyPlayers.mistyAround(around);
			if (ask.isEmpty()) {
				return;
			}
			Map<String, UUID> asked = asked(ask);
			JsonArray uuids = new JsonArray();
			asked.keySet().forEach(uuids::add);
			JsonObject body = new JsonObject();
			body.add("uuids", uuids);
			HttpResponse<String> response = post("/emotes", body, TIMEOUT);
			if (expired(response) || response.statusCode() != 200) {
				return;
			}
			long now = System.currentTimeMillis();
			Map<UUID, MistyPlayers.Emote> found = new java.util.HashMap<>();
			JsonObject emotes = JsonParser.parseString(response.body()).getAsJsonObject().getAsJsonObject("emotes");
			for (Map.Entry<String, JsonElement> entry : emotes.entrySet()) {
				JsonObject data = entry.getValue().getAsJsonObject();
				String id = text(data, "emote");
				long age = data.has("age") ? data.get("age").getAsLong() : 0L;
				if (online.mistylauncher.client.features.Emotes.find(id) == null) {
					continue;
				}
				UUID partner = null;
				String other = text(data, "with");
				if (!other.isEmpty()) {
					try {
						partner = UUID.fromString(other);
					} catch (IllegalArgumentException e) {
						continue;
					}
				}
				UUID local = asked.get(entry.getKey());
				found.put(local != null ? local : UUID.fromString(entry.getKey()), new MistyPlayers.Emote(id, now - Math.max(0L, age), partner));
			}
			MistyPlayers.emotes(ask, found);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		} catch (IOException | RuntimeException e) {
			MistyClient.LOG.debug("Misty network emotes", e);
		}
	}

	private static String text(final JsonObject data, final String key) {
		JsonElement value = data.get(key);
		return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
	}

	// ── replying to a friend ──

	/** The longest message the site takes (the same as the launcher's Friends page). */
	public static final int MAX_MESSAGE = 500;
	/** A friend's uuid as the site gives it: nothing else may go in the address. */
	private static final java.util.regex.Pattern FRIEND_UUID = java.util.regex.Pattern.compile("[0-9a-fA-F-]{32,36}");

	/** The read receipts of the launcher: turned off, the friends do not see what you read, nor that you write. */
	private static final boolean RECEIPTS = !"false".equals(System.getProperty("misty.receipts"));

	/** What came of a message sent to a friend. */
	public enum Sent {
		SENT,
		/** Not signed in to the Mistly network (offline account, network off), or no longer friends. */
		REFUSED,
		/** Written too fast: the site asks to wait (the seconds go with it). */
		TOO_FAST,
		/** The site could not be reached. */
		FAILED
	}

	/** The last message a Mistly friend wrote to you (the conversations key opens it), null when none came. */
	public static FriendMessage lastFriendMessage() {
		return Friends.lastMessage();
	}

	/** Your Mistly friends as last read (every 20 seconds), unread first, then online. */
	public static List<Chat.Friend> friends() {
		return Friends.roster();
	}

	/** A Mistly friend wrote to you and you have not read it yet (the red dot of the Messages buttons). */
	public static boolean hasUnread() {
		return Friends.roster().stream().anyMatch(Chat.Friend::unread);
	}

	/** The friends list is read again at the next step (the conversations window just opened). */
	public static void refreshFriends() {
		if (worker != null) {
			// the conversations were opened: no need to wait the end of the delay after the start
			// (a failed proof keeps its longer wait, and a server join keeps its quiet time)
			if (firstWait) {
				nextLogin = 0;
			}
			worker.execute(() -> lastFriends = 0);
		}
	}

	/**
	 * The game plays with another account now (changed in game): the Mistly network says goodbye
	 * for the old one, forgets its token and its friends, and proves the new one.
	 */
	public static void accountChanged() {
		if (worker == null) {
			return;
		}
		worker.execute(() -> {
			if (token != null) {
				JsonObject body = new JsonObject();
				body.addProperty("bye", true);
				try {
					post("/presence", body, Duration.ofSeconds(2));
				} catch (IOException | RuntimeException e) {
					// the site forgets it by itself after a few minutes
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
				}
			}
			token = null;
			early = false;
			online.mistylauncher.client.cosmetics.Allowed.forget();
			restored = false;
			proofFailed = false;
			firstWait = false;
			loginDelay = LOGIN_RETRY_MIN_MS;
			nextLogin = 0;
			lastFriends = 0;
			lastPresence = 0;
			lastOutfit = 0;
			achievementsWanted = true;
			sentLook = null;
			sentEmote = null;
			Friends.reset();
			MistyPlayers.clear();
		});
	}

	/** Signed in to the Mistly network (the conversations can be read). */
	public static boolean signedIn() {
		return token != null;
	}

	/**
	 * Not signed in yet, but it is coming: the network is on and no proof failed (an offline
	 * account, or Mojang refusing, is not "coming").
	 */
	public static boolean signingIn() {
		return token == null && !proofFailed && MistyClient.config().network;
	}

	/**
	 * The messages with the friend {@code uuid} after the message {@code after} (0: the last ones),
	 * read on the network thread as the launcher's Friends page reads them ({@code GET
	 * /messages/<uuid>}: reading them marks them as read). {@code done} gets them on the game thread,
	 * or null when they can't be read (not signed in to the Mistly network, no longer friends, site
	 * unreachable).
	 */
	public static void messages(final String uuid, final long after, final java.util.function.Consumer<Chat.Conversation> done) {
		if (worker == null || !FRIEND_UUID.matcher(uuid).matches()) {
			done.accept(null);
			return;
		}
		chat.execute(() -> {
			Chat.Conversation conversation = null;
			try {
				if (token != null && MistyClient.config().network) {
					HttpResponse<String> response = get("/messages/" + uuid + "?after=" + Math.max(0L, after) + (RECEIPTS ? "&receipts=1" : "&receipts=0"));
					if (!expired(response) && response.statusCode() == 200) {
						conversation = conversation(JsonParser.parseString(response.body()).getAsJsonObject());
					}
				}
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			} catch (IOException | RuntimeException e) {
				MistyClient.LOG.debug("Misty network: messages not read", e);
			}
			Chat.Conversation read = conversation;
			minecraft.execute(() -> done.accept(read));
		});
	}

	/** One answer of {@code GET /messages/<uuid>}: messages, the last one the friend read, the deleted ones. */
	private static Chat.Conversation conversation(final JsonObject answer) {
		List<Chat.Message> messages = new ArrayList<>();
		if (answer.has("messages") && answer.get("messages").isJsonArray()) {
			for (JsonElement element : answer.getAsJsonArray("messages")) {
				if (!element.isJsonObject()) {
					continue;
				}
				JsonObject m = element.getAsJsonObject();
				String from = text(m, "from");
				// its lines stay lines
				String said = text(m, "text").replaceAll("[^\\P{Cntrl}\\n]|§", " ").trim();
				if (m.has("id") && !from.isEmpty()) {
					long date = m.has("date") ? m.get("date").getAsLong() : 0L;
					messages.add(new Chat.Message(m.get("id").getAsLong(), Chat.plain(from), said, date));
				}
			}
		}
		List<Long> deleted = new ArrayList<>();
		if (answer.has("deleted") && answer.get("deleted").isJsonArray()) {
			answer.getAsJsonArray("deleted").forEach(id -> deleted.add(id.getAsLong()));
		}
		long seen = answer.has("seen") && answer.get("seen").isJsonPrimitive() ? answer.get("seen").getAsLong() : 0L;
		boolean typing = answer.has("typing") && answer.get("typing").isJsonPrimitive() && answer.get("typing").getAsBoolean();
		return new Chat.Conversation(messages, seen, deleted, typing);
	}

	/** Tells the friend {@code uuid} that you are writing to them ({@code POST /messages/<uuid>/typing}): they see it for a few seconds. */
	public static void tellTyping(final String uuid) {
		if (!RECEIPTS || worker == null || !FRIEND_UUID.matcher(uuid).matches()) {
			return;
		}
		chat.execute(() -> {
			try {
				if (token != null && MistyClient.config().network) {
					expired(post("/messages/" + uuid + "/typing", new JsonObject(), TIMEOUT));
				}
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			} catch (IOException | RuntimeException e) {
				MistyClient.LOG.debug("Misty network: typing not told", e);
			}
		});
	}

	/**
	 * Sends {@code text} to the friend {@code uuid} ({@code POST /messages/<uuid>}, as the launcher's
	 * Friends page), on the network thread. {@code done} is then told on the game thread how it went,
	 * with the seconds to wait when it was too fast.
	 */
	public static void sendMessage(final String uuid, final String text, final java.util.function.BiConsumer<Sent, Integer> done) {
		String message = text.strip();
		String body = message.length() > MAX_MESSAGE ? message.substring(0, MAX_MESSAGE) : message;
		if (worker == null || body.isEmpty() || !FRIEND_UUID.matcher(uuid).matches()) {
			done.accept(Sent.FAILED, 0);
			return;
		}
		chat.execute(() -> {
			Sent result = Sent.FAILED;
			int wait = 0;
			try {
				if (token == null || !MistyClient.config().network) {
					result = Sent.REFUSED;
				} else {
					JsonObject json = new JsonObject();
					json.addProperty("text", body);
					HttpResponse<String> response = post("/messages/" + uuid, json, TIMEOUT);
					int status = response.statusCode();
					if (expired(response) || status == 403) {
						result = Sent.REFUSED;
					} else if (status == 429) {
						result = Sent.TOO_FAST;
						wait = retryAfter(response);
					} else if (status / 100 == 2) {
						result = Sent.SENT;
					}
				}
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			} catch (IOException | RuntimeException e) {
				MistyClient.LOG.debug("Misty network: message not sent", e);
			}
			Sent sent = result;
			int seconds = wait;
			minecraft.execute(() -> done.accept(sent, seconds));
		});
	}

	/** The seconds the site asks to wait: its Retry-After header, else {@code retry_after}, else 10. */
	private static int retryAfter(final HttpResponse<String> response) {
		try {
			String header = response.headers().firstValue("Retry-After").orElse("").strip();
			if (!header.isEmpty()) {
				return Math.max(1, Math.min(600, Integer.parseInt(header)));
			}
			JsonObject answer = JsonParser.parseString(response.body()).getAsJsonObject();
			if (answer.has("retry_after")) {
				return Math.max(1, Math.min(600, answer.get("retry_after").getAsInt()));
			}
		} catch (RuntimeException e) {
			// neither: the default
		}
		return 10;
	}

	/** The site no longer knows our token (it restarted, or we were away too long): sign in again. */
	private static boolean expired(final HttpResponse<String> response) {
		if (response.statusCode() == 401) {
			token = null;
			forget();
			if (System.currentTimeMillis() - loggedInAt < FRESH_TOKEN_MS) {
				// refused right after a proof: wait longer each time instead of proving again and again
				loginFailed();
			} else {
				// an old token (kept from an earlier session): prove the account once more
				nextLogin = 0;
				loginDelay = LOGIN_RETRY_MIN_MS;
			}
			return true;
		}
		return false;
	}

	// ── the token, kept between game sessions (shared by the profiles when the launcher started the game) ──

	private static boolean restored;

	private static Path tokenFile() {
		String dir = System.getProperty("misty.launcher.dir");
		Path folder = dir == null || dir.isBlank() ? online.mistylauncher.client.compat.Platform.configDir() : Path.of(dir);
		return folder.resolve("misty-network.json");
	}

	/** Once per game: the token of an earlier session, if it is for this account. */
	private static void restore() {
		if (restored) {
			return;
		}
		restored = true;
		try {
			Path file = tokenFile();
			if (!Files.isRegularFile(file)) {
				return;
			}
			JsonObject saved = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
			UUID self = minecraft.getUser().getProfileId();
			if (saved.has("uuid") && saved.has("token") && self != null && self.toString().equals(saved.get("uuid").getAsString())) {
				token = saved.get("token").getAsString();
				early = saved.has("early") && saved.get("early").getAsBoolean();
				// a refusal of this token is not a reason to back off
				loggedInAt = 0;
				lastPresence = 0;
				sentLook = null;
			}
		} catch (IOException | RuntimeException e) {
			MistyClient.LOG.debug("Misty network: saved token unreadable", e);
		}
	}

	private static void save(final UUID self) {
		try {
			JsonObject saved = new JsonObject();
			saved.addProperty("uuid", self.toString());
			saved.addProperty("token", token);
			saved.addProperty("early", early);
			Path file = tokenFile();
			Files.createDirectories(file.getParent());
			Files.writeString(file, saved.toString(), StandardCharsets.UTF_8);
		} catch (IOException | RuntimeException e) {
			MistyClient.LOG.debug("Misty network: token not saved", e);
		}
	}

	private static void forget() {
		try {
			Files.deleteIfExists(tokenFile());
		} catch (IOException e) {
			MistyClient.LOG.debug("Misty network: token not deleted", e);
		}
	}

	// ── the hosted worlds (package world) ──

	/** What the site signs to open one's world, or to join a player's: it is good for a minute, and for one connection. */
	public record WorldTicket(String ticket, String relay) {
		public URI socket(final String path) {
			return URI.create("ws" + this.relay.substring("http".length()) + path);
		}
	}

	/** The site said no: 401 not signed in to the network, 404 nobody of that name, 503 no hosted worlds. */
	public static final class WorldRefused extends Exception {
		public final int status;

		public WorldRefused(final int status) {
			super("refused: " + status);
			this.status = status;
		}
	}

	/** The site, without its API. */
	public static String site() {
		return API.endsWith("/api/client") ? API.substring(0, API.length() - "/api/client".length()) : API;
	}

	/** Never on the render thread. {@code host}: the player whose world is asked for; null: one's own. */
	public static WorldTicket worldTicket(final @org.jspecify.annotations.Nullable String host) throws WorldRefused {
		if (worker == null || token == null || !MistyClient.config().network) {
			throw new WorldRefused(401);
		}
		JsonObject body = new JsonObject();
		if (host != null) {
			body.addProperty("world", host);
		}
		try {
			HttpResponse<String> response = post("/world", body, TIMEOUT);
			if (response.statusCode() == 401) {
				// the network thread sees it too, and signs in again at its own pace
				throw new WorldRefused(401);
			}
			if (response.statusCode() != 200) {
				throw new WorldRefused(response.statusCode());
			}
			JsonObject answer = JsonParser.parseString(response.body()).getAsJsonObject();
			String relay = answer.get("relay").getAsString();
			// in clear only with a site of one's own (misty.api)
			if (!relay.startsWith("https://") && (API.startsWith("https://") || !relay.startsWith("http://"))) {
				throw new WorldRefused(0);
			}
			return new WorldTicket(answer.get("ticket").getAsString(), relay);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new WorldRefused(0);
		} catch (IOException | RuntimeException e) {
			MistyClient.LOG.debug("Misty network: no ticket for a world", e);
			throw new WorldRefused(0);
		}
	}

	private static HttpResponse<String> get(final String path) throws IOException, InterruptedException {
		HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(API + path))
			.timeout(TIMEOUT)
			.header("User-Agent", "MistyClient/" + MistyClient.version())
			.GET();
		if (token != null) {
			request.header("Authorization", "Bearer " + token);
		}
		HttpResponse<String> response = HTTP.send(request.build(), Limits.text(1024 * 1024));
		Limits.body(response);
		return response;
	}

	private static HttpResponse<String> post(final String path, final JsonObject body, final Duration timeout) throws IOException, InterruptedException {
		HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(API + path))
			.timeout(timeout)
			.header("Content-Type", "application/json")
			.header("User-Agent", "MistyClient/" + MistyClient.version())
			.POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8));
		if (token != null) {
			request.header("Authorization", "Bearer " + token);
		}
		HttpResponse<String> response = HTTP.send(request.build(), Limits.text(1024 * 1024));
		Limits.body(response);
		return response;
	}
}
