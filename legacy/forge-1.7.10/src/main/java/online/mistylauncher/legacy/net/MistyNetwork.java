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

package online.mistylauncher.legacy.net;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.exceptions.AuthenticationException;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.GuiConnecting;
import net.minecraft.client.network.NetHandlerPlayClient;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.MistlyClient;
import online.mistylauncher.legacy.features.Extras;
import online.mistylauncher.legacy.features.Outfit;

/**
 * The Mistly network ({@code mistly.cc/api/client}), as in the Fabric versions: tells the other
 * Mistly players you are one of them and what you wear, and asks the same about the players around.
 *
 * <p>The account is proven the way a Minecraft server does it: the game "joins" a random server id
 * at Mojang's session service and the Mistly site checks it there, so nobody can pose as someone
 * else and the Minecraft token never leaves the game (it only goes to Mojang, as for a server).
 * Offline accounts cannot be proven: they see no badges and are not shown to others.
 *
 * <p>Everything runs on one background thread; the game thread only hands over the list of
 * players around ({@link #tick}).
 */
public final class MistyNetwork {
	private static final String API = System.getProperty("misty.api", "https://mistly.cc/api/client");
	private static final int TIMEOUT_MS = 10_000;
	/** A sign of life at least this often (the site forgets a player after 3 minutes). */
	private static final long PRESENCE_EVERY_MS = 60_000;
	/** A player around is asked about again after this long. */
	private static final long LOOKUP_FRESH_MS = 60_000;
	private static final int LOOKUP_BATCH = 100;
	private static final long LOGIN_RETRY_MIN_MS = 60_000;
	private static final long LOGIN_RETRY_MAX_MS = 1_800_000;
	/**
	 * Proving the account costs a "join" at Mojang's session service, which also serves the game
	 * when it joins a server, and Mojang answers 429 when an account joins too often. So the token
	 * is kept between game sessions, the first proof waits a little after the game starts, and none
	 * is made just after a server join began.
	 */
	private static final long FIRST_LOGIN_DELAY_MS = 20_000;
	private static final long QUIET_AFTER_CONNECT_MS = 30_000;
	/** A token refused this soon after the proof means something is wrong: back off, do not loop. */
	private static final long FRESH_TOKEN_MS = 300_000;

	private static final SecureRandom RANDOM = new SecureRandom();

	private static ScheduledExecutorService worker;
	/** The conversations have their own thread: behind the network's steps, they waited for them. */
	private static java.util.concurrent.ExecutorService chat;
	/** What the threads give back to the game thread (its next tick runs it). */
	private static final java.util.concurrent.ConcurrentLinkedQueue<Runnable> GAME = new java.util.concurrent.ConcurrentLinkedQueue<Runnable>();
	private static Minecraft minecraft;
	/** Players in the player list of the current server (written by the game thread). */
	private static volatile List<UUID> around = Collections.emptyList();
	private static int ticks;
	/** When the game last started joining a server (game thread). */
	private static volatile long connectedAt;
	private static volatile boolean connecting;
	private static boolean connected;

	// state of the background thread
	private static volatile String token;
	private static long loggedInAt;
	private static long nextLogin;
	private static long loginDelay = LOGIN_RETRY_MIN_MS;
	private static long lastPresence;
	private static String sentOutfit;
	/** The Mistly site counts this account among the first Mistly players (early player cape). */
	private static volatile boolean early;
	private static boolean restored;

	private MistyNetwork() {
	}

	public static void start(final Minecraft client) {
		minecraft = client;
		nextLogin = System.currentTimeMillis() + FIRST_LOGIN_DELAY_MS;
		worker = Executors.newSingleThreadScheduledExecutor(new ThreadFactory() {
			@Override
			public Thread newThread(final Runnable runnable) {
				Thread thread = new Thread(runnable, "Mistly network");
				thread.setDaemon(true);
				return thread;
			}
		});
		worker.scheduleWithFixedDelay(new Runnable() {
			@Override
			public void run() {
				step();
			}
		}, 2, 3, TimeUnit.SECONDS);
		chat = Executors.newSingleThreadExecutor(new ThreadFactory() {
			@Override
			public Thread newThread(final Runnable runnable) {
				Thread thread = new Thread(runnable, "Mistly conversations");
				thread.setDaemon(true);
				return thread;
			}
		});
		// the emotes: yours sent as soon as they start or end, the others' asked each second
		worker.scheduleWithFixedDelay(new Runnable() {
			@Override
			public void run() {
				emotes();
			}
		}, 3, 1, TimeUnit.SECONDS);
		// when the game closes: the other players stop seeing you right away
		Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
			@Override
			public void run() {
				stop();
			}
		}, "Mistly network bye"));
	}

	/** Game thread, every tick: once a second, notes who is in the player list. */
	public static void tick(final Minecraft client) {
		for (Runnable task = GAME.poll(); task != null; task = GAME.poll()) {
			task.run();
		}
		NetHandlerPlayClient connection = client.getNetHandler();
		boolean nowConnected = connection != null;
		// the game "joins" at Mojang while the connecting screen shows: our own join must not come
		// in between, or the server finds our server id instead of its own and refuses the player
		connecting = client.currentScreen instanceof GuiConnecting;
		if (connecting || nowConnected && !connected) {
			connectedAt = System.currentTimeMillis();
		}
		connected = nowConnected;
		place(client);
		if (++ticks < 20) {
			return;
		}
		ticks = 0;
		if (connection == null || client.thePlayer == null) {
			if (!around.isEmpty()) {
				around = Collections.emptyList();
				MistyPlayers.clear();
			}
			return;
		}
		UUID self = MistyPlayers.own();
		List<UUID> ids = new ArrayList<UUID>();
		// the players loaded around (1.7.10's player list has no ids)
		for (com.mojang.authlib.GameProfile profile : online.mistylauncher.legacy.compat.Players.loaded()) {
			UUID id = profile.getId();
			// real accounts (version 4) and offline accounts (version 3, those linked to a Mist ID); NPC ids are other versions
			if (id != null && !id.equals(self) && (id.version() == 4 || id.version() == 3)) {
				ids.add(id);
			}
		}
		around = ids;
	}

	private static void stop() {
		if (worker != null) {
			worker.shutdownNow();
		}
		if (chat != null) {
			chat.shutdownNow();
		}
		if (token != null) {
			JsonObject body = new JsonObject();
			body.addProperty("bye", true);
			try {
				post("/presence", body, 2_000);
			} catch (IOException | RuntimeException e) {
				// closing anyway: the site forgets the player by itself after a few minutes
			}
		}
	}

	/** Whether this account may wear the early player cape (the Mistly site says so at sign-in). */
	public static boolean early() {
		return early;
	}

	private static void step() {
		try {
			if (!Config.get().network) {
				if (token != null) {
					JsonObject body = new JsonObject();
					body.addProperty("bye", true);
					post("/presence", body, TIMEOUT_MS);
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
			String outfit = shownBack() + "|" + shownHat() + "|" + Extras.wings() + "|" + Extras.minime() + "|" + Config.get().minimeSkin
				+ "|" + playingOn + "|" + activity + "|" + Config.get().appearNearby;
			if (now - lastPresence >= PRESENCE_EVERY_MS || !outfit.equals(sentOutfit)) {
				presence(outfit);
			}
			lookup();
			cosmetics(now);
			achievements(now);
			friends(now);
		} catch (IOException | RuntimeException e) {
			// site unreachable: the next step tries again
		}
	}

	private static String shownBack() {
		return Config.get().cape ? online.mistylauncher.legacy.features.Allowed.filter(Outfit.back()) : Outfit.NONE;
	}

	private static String shownHat() {
		return Config.get().cape ? online.mistylauncher.legacy.features.Allowed.filter(Outfit.hat()) : Outfit.NONE;
	}

	/** The cosmetics this account may wear are read again this often. */
	private static final long COSMETICS_EVERY_MS = 600_000;
	private static long lastCosmetics;
	/** The server of the last reading: joining a partner's one can unlock a cape. */
	private static String cosmeticsServer = "";

	/** The cosmetics this account may wear, and those the Misty team disabled (see features.Allowed). */
	private static void cosmetics(final long now) throws IOException {
		String self = online.mistylauncher.legacy.achievements.Game.account();
		String server = playingOn;
		boolean joined = !server.isEmpty() && !server.equals(cosmeticsServer);
		if (self == null || !joined && now - lastCosmetics < COSMETICS_EVERY_MS) {
			return;
		}
		cosmeticsServer = server;
		lastCosmetics = now;
		Response response = request("GET", "/cosmetics/" + self, null, TIMEOUT_MS);
		if (response.status != 200) {
			return;
		}
		JsonObject lists = new com.google.gson.JsonParser().parse(response.body).getAsJsonObject();
		java.util.Set<String> ids = new java.util.HashSet<String>();
		for (com.google.gson.JsonElement id : lists.getAsJsonArray("cosmetics")) {
			ids.add(id.getAsString());
		}
		java.util.Set<String> off = new java.util.HashSet<String>();
		if (lists.has("disabled")) {
			for (com.google.gson.JsonElement id : lists.getAsJsonArray("disabled")) {
				off.add(id.getAsString());
			}
		}
		online.mistylauncher.legacy.features.Allowed.set(ids, off);
	}

	// ── the achievements got in every version (see achievements.Achievements) ──

	/** The achievements are read again this often (and right after one is got, or their list opened). */
	private static final long ACHIEVEMENTS_EVERY_MS = 600_000;
	private static long lastAchievements;
	private static volatile boolean achievementsWanted = true;
	/** The account of the last list asked: another one asks again right away. */
	private static String achievementsOf;

	private static void achievements(final long now) throws IOException {
		String self = online.mistylauncher.legacy.achievements.Game.account();
		if (self == null) {
			return;
		}
		if (!self.equals(achievementsOf)) {
			achievementsOf = self;
			achievementsWanted = true;
		}
		JsonObject send = online.mistylauncher.legacy.achievements.Achievements.toSend(self);
		if (send == null && !achievementsWanted && now - lastAchievements < ACHIEVEMENTS_EVERY_MS) {
			return;
		}
		lastAchievements = now;
		achievementsWanted = false;
		Response response = send == null ? request("GET", "/achievements", null, TIMEOUT_MS) : post("/achievements", send, TIMEOUT_MS);
		if (expired(response) || response.status != 200) {
			return;
		}
		online.mistylauncher.legacy.achievements.Achievements.answered(self, response.body, send != null);
	}

	/** The achievements are sent or read again at the next step (one was got, or their list opened). */
	public static void refreshAchievements() {
		achievementsWanted = true;
	}

	/** Signed in to the Mistly network. */
	public static boolean signedIn() {
		return token != null;
	}

	/** Not signed in yet, but it may come: the network is on and no proof failed (an offline account can't be proven). */
	public static boolean signingIn() {
		return token == null && loginDelay == LOGIN_RETRY_MIN_MS && Config.get().network;
	}

	private static void loginFailed() {
		nextLogin = System.currentTimeMillis() + loginDelay;
		loginDelay = Math.min(loginDelay * 2, LOGIN_RETRY_MAX_MS);
	}

	private static void login() throws IOException {
		if (connecting) {
			return;
		}
		GameProfile profile = minecraft.getSession().func_148256_e();
		if (profile.getId() == null) {
			loginFailed();
			return;
		}
		byte[] random = new byte[20];
		RANDOM.nextBytes(random);
		StringBuilder serverId = new StringBuilder();
		for (byte b : random) {
			serverId.append(String.format("%02x", b & 0xFF));
		}
		System.out.println("[Mistly Client] Mistly network: proving the account to Mojang (join)");
		try {
			online.mistylauncher.legacy.features.JoinRetry.original().joinServer(profile, minecraft.getSession().getToken(), serverId.toString());
		} catch (AuthenticationException e) {
			// offline account, or Mojang unreachable
			loginFailed();
			return;
		}
		JsonObject body = new JsonObject();
		body.addProperty("name", profile.getName());
		body.addProperty("serverId", serverId.toString());
		Response response = post("/login", body, TIMEOUT_MS);
		if (response.status != 200) {
			loginFailed();
			return;
		}
		JsonObject answer = new JsonParser().parse(response.body).getAsJsonObject();
		token = answer.get("token").getAsString();
		early = answer.has("early") && answer.get("early").getAsBoolean();
		loggedInAt = System.currentTimeMillis();
		save(profile.getId());
		lastPresence = 0;
		sentOutfit = null;
	}

	private static void presence(final String outfit) throws IOException {
		JsonObject body = new JsonObject();
		body.addProperty("cosmetic", shownBack());
		body.addProperty("hat", shownHat());
		// the wings (and their colour) and the Minime (its shoulder and skin), as the newer versions send them
		String tint = Extras.wings();
		int side = Extras.minime();
		body.addProperty("wings", tint != null ? Extras.wingsId(tint) : "");
		body.addProperty("wingsTint", tint != null && Extras.tinted(tint) ? tint : "");
		body.addProperty("pet", side != 0 ? Extras.MINIME : "");
		body.addProperty("petSide", side < 0 ? "right" : side > 0 ? "left" : "");
		body.addProperty("petSkin", side != 0 ? online.mistylauncher.legacy.features.MinimeSkin.clean(Config.get().minimeSkin) : "");
		// where you play, for your friends and the Mistly players of the same server
		body.addProperty("server", playingOn);
		body.addProperty("activity", activity);
		body.addProperty("nearby", Config.get().appearNearby);
		Response response = post("/presence", body, TIMEOUT_MS);
		if (expired(response)) {
			return;
		}
		lastPresence = System.currentTimeMillis();
		// the token works: the next failed proof starts from the shortest wait again
		if (lastPresence - loggedInAt > FRESH_TOKEN_MS) {
			loginDelay = LOGIN_RETRY_MIN_MS;
		}
		sentOutfit = outfit;
	}

	private static void lookup() throws IOException {
		long now = System.currentTimeMillis();
		List<UUID> ask = new ArrayList<UUID>();
		for (UUID id : around) {
			MistyPlayers.Entry entry = MistyPlayers.get(id);
			if (entry == null || now - entry.fetchedAt >= LOOKUP_FRESH_MS) {
				ask.add(id);
				if (ask.size() == LOOKUP_BATCH) {
					break;
				}
			}
		}
		if (ask.isEmpty()) {
			return;
		}
		JsonArray uuids = new JsonArray();
		for (UUID id : ask) {
			uuids.add(new com.google.gson.JsonPrimitive(id.toString()));
		}
		JsonObject body = new JsonObject();
		body.add("uuids", uuids);
		Response response = post("/players", body, TIMEOUT_MS);
		if (expired(response) || response.status != 200) {
			return;
		}
		JsonObject players = new JsonParser().parse(response.body).getAsJsonObject().getAsJsonObject("players");
		java.util.Set<UUID> found = new java.util.HashSet<UUID>();
		for (Map.Entry<String, JsonElement> player : players.entrySet()) {
			JsonObject data = player.getValue().getAsJsonObject();
			String cosmetic = data.has("cosmetic") ? data.get("cosmetic").getAsString() : "";
			String hat = data.has("hat") ? data.get("hat").getAsString() : "";
			// the wings (and their colour) and the Minime (its shoulder and skin)
			String wings = Extras.wingsOf(text(data, "wings"), text(data, "wingsTint"));
			int minime = text(data, "pet").equals(Extras.MINIME) ? "right".equals(text(data, "petSide")) ? -1 : 1 : 0;
			String minimeSkin = minime != 0 ? online.mistylauncher.legacy.features.MinimeSkin.clean(text(data, "petSkin")) : "";
			UUID id = UUID.fromString(player.getKey());
			found.add(id);
			MistyPlayers.put(id, true, cosmetic, hat, wings, minime, minimeSkin);
		}
		for (UUID id : ask) {
			if (!found.contains(id)) {
				MistyPlayers.put(id, false, Outfit.NONE, Outfit.NONE, null, 0, "");
			}
		}
	}

	/** The emote you play in a world, as sent last ("" none; null: not sent yet). */
	private static String sentEmote;

	/**
	 * Each second: the emote you play goes to the site when it changed, and the emotes of the
	 * Mistly players around are asked (only when there are some), so that they see yours and you theirs.
	 */
	private static void emotes() {
		try {
			if (token == null || !Config.get().network) {
				sentEmote = null;
				return;
			}
			String playing = online.mistylauncher.legacy.features.Emotes.inWorld();
			if (!playing.equals(sentEmote)) {
				JsonObject body = new JsonObject();
				body.addProperty("emote", playing);
				Response response = post("/emote", body, TIMEOUT_MS);
				if (!expired(response) && response.status / 100 == 2) {
					sentEmote = playing;
				}
			}
			List<UUID> ask = MistyPlayers.mistyAround(around);
			if (ask.isEmpty()) {
				return;
			}
			JsonArray uuids = new JsonArray();
			for (UUID id : ask) {
				uuids.add(new com.google.gson.JsonPrimitive(id.toString()));
			}
			JsonObject body = new JsonObject();
			body.add("uuids", uuids);
			Response response = post("/emotes", body, TIMEOUT_MS);
			if (expired(response) || response.status != 200) {
				return;
			}
			long now = System.currentTimeMillis();
			Map<UUID, MistyPlayers.Emote> found = new java.util.HashMap<UUID, MistyPlayers.Emote>();
			JsonObject emotes = new JsonParser().parse(response.body).getAsJsonObject().getAsJsonObject("emotes");
			for (Map.Entry<String, JsonElement> entry : emotes.entrySet()) {
				JsonObject data = entry.getValue().getAsJsonObject();
				String id = text(data, "emote");
				long age = data.has("age") ? data.get("age").getAsLong() : 0L;
				// only the emotes this version has (an emote for two is played alone)
				if (online.mistylauncher.legacy.features.Emotes.find(id) < 0) {
					continue;
				}
				found.put(UUID.fromString(entry.getKey()), new MistyPlayers.Emote(id, now - Math.max(0L, age)));
			}
			MistyPlayers.emotes(ask, found);
		} catch (IOException | RuntimeException e) {
			// site unreachable: asked again in a second
		}
	}

	// ── the Mistly friends and their conversations ──

	private static long lastFriends;

	/**
	 * Every 20 seconds: your friends, their unread messages and requests ({@code GET /friends}),
	 * then which of them are online ({@code POST /players}), for the notifications of {@link Friends}.
	 */
	private static void friends(final long now) throws IOException {
		if (now - lastFriends < Friends.EVERY_MS) {
			return;
		}
		lastFriends = now;
		Response response = request("GET", "/friends", null, TIMEOUT_MS);
		if (expired(response) || response.status != 200) {
			return;
		}
		JsonObject list = new JsonParser().parse(response.body).getAsJsonObject();
		java.util.Set<String> online = new java.util.HashSet<String>();
		JsonArray uuids = Friends.uuids(list, LOOKUP_BATCH);
		if (uuids.size() > 0) {
			JsonObject body = new JsonObject();
			body.add("uuids", uuids);
			Response players = post("/players", body, TIMEOUT_MS);
			if (expired(players) || players.status != 200) {
				return;
			}
			JsonObject answer = new JsonParser().parse(players.body).getAsJsonObject();
			for (String key : new String[] {"players", "launcher"}) {
				if (answer.has(key) && answer.get(key).isJsonObject()) {
					for (Map.Entry<String, JsonElement> entry : answer.getAsJsonObject(key).entrySet()) {
						online.add(entry.getKey());
					}
				}
			}
		}
		Friends.update(list, online, now);
	}

	/** The server you play on as you typed it; "" in single player, on LAN, or when you hide it (game thread writes it). */
	private static volatile String playingOn = "";
	/** Where you are: "menu", "singleplayer", "lan", "server" or "hidden" (on a server you hide). */
	private static volatile String activity = "menu";

	/** Notes where you play (game thread). */
	private static void place(final Minecraft client) {
		net.minecraft.client.multiplayer.ServerData server = client.func_147104_D();
		String now;
		if (client.theWorld == null) {
			now = "menu";
		} else if (client.isIntegratedServerRunning()) {
			now = "singleplayer";
		} else if (server == null) {
			now = "menu";
		} else if (server.func_152585_d()) {
			now = "lan";
		} else {
			now = Config.get().shareServer ? "server" : "hidden";
		}
		activity = now;
		playingOn = "server".equals(now) ? server.serverIP.trim().toLowerCase(java.util.Locale.ROOT) : "";
	}

	/** A Mistly player on the same server network as you: a friend already, or a request on the way ("sent", "received", ""). */
	public static final class Nearby {
		public final String uuid;
		public final String name;
		public final boolean friend;
		public final String pending;

		public Nearby(final String uuid, final String name, final boolean friend, final String pending) {
			this.uuid = uuid;
			this.name = name;
			this.friend = friend;
			this.pending = pending;
		}
	}

	/**
	 * A player's profile: in game ("game", with how long, where, and for a friend who shows it, the
	 * server), in the launcher ("launcher") or "offline"; and how many friends you have in common.
	 */
	public static final class Profile {
		public final String uuid;
		public final String name;
		public final boolean staff;
		public final boolean friend;
		public final String pending;
		public final String status;
		public final long since;
		public final String activity;
		public final String server;
		public final int mutual;

		Profile(final JsonObject p) {
			this.uuid = text(p, "uuid");
			this.name = text(p, "name");
			this.staff = p.has("staff") && p.get("staff").getAsBoolean();
			this.friend = p.has("friend") && p.get("friend").getAsBoolean();
			this.pending = text(p, "pending");
			this.status = text(p, "status");
			this.since = p.has("since") ? p.get("since").getAsLong() : 0L;
			this.activity = text(p, "activity");
			this.server = text(p, "server");
			this.mutual = p.has("mutual") && p.get("mutual").isJsonArray() ? p.getAsJsonArray("mutual").size() : 0;
		}
	}

	/** A request to the site on the conversations thread; its answer goes to the game thread. */
	private interface Ask<T> {
		T send() throws IOException;
	}

	private static <T> void ask(final Ask<T> request, final T failed, final java.util.function.Consumer<T> done) {
		if (chat == null) {
			done.accept(failed);
			return;
		}
		chat.execute(() -> {
			T answer = failed;
			try {
				if (token != null && Config.get().network) {
					answer = request.send();
				}
			} catch (IOException | RuntimeException e) {
				// not read: failed
			}
			final T read = answer;
			onGame(() -> done.accept(read));
		});
	}

	/** The Mistly players on the same server network as you ({@code GET /nearby}); an empty list when unknown. */
	public static void nearby(final java.util.function.Consumer<List<Nearby>> done) {
		ask(() -> {
			Response response = request("GET", "/nearby", null, TIMEOUT_MS);
			List<Nearby> players = new ArrayList<Nearby>();
			if (expired(response) || response.status != 200) {
				return players;
			}
			for (JsonElement element : new JsonParser().parse(response.body).getAsJsonObject().getAsJsonArray("players")) {
				JsonObject p = element.getAsJsonObject();
				String name = text(p, "name");
				if (!name.isEmpty()) {
					players.add(new Nearby(text(p, "uuid"), name, p.has("friend") && p.get("friend").getAsBoolean(), text(p, "pending")));
				}
			}
			return players;
		}, Collections.<Nearby>emptyList(), done);
	}

	/** A player's profile ({@code GET /profile/<uuid>}); null when it cannot be read. */
	public static void profile(final String uuid, final java.util.function.Consumer<Profile> done) {
		if (!FRIEND_UUID.matcher(uuid).matches()) {
			done.accept(null);
			return;
		}
		ask(() -> {
			Response response = request("GET", "/profile/" + uuid, null, TIMEOUT_MS);
			return expired(response) || response.status != 200 ? null : new Profile(new JsonParser().parse(response.body).getAsJsonObject());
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
			Response response = post("/friends/request", body, TIMEOUT_MS);
			if (expired(response) || response.status != 200) {
				return null;
			}
			refreshFriends();
			return text(new JsonParser().parse(response.body).getAsJsonObject(), "status");
		}, null, done);
	}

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

	/** Runs {@code task} on the game thread, at its next tick. */
	static void onGame(final Runnable task) {
		GAME.add(task);
	}

	/** This account's uuid (null when the game has none). */
	public static UUID selfId() {
		return MistyPlayers.own();
	}

	/** The last message a Mistly friend wrote to you (the conversations key opens it), null when none came. */
	public static Chat.Last lastFriendMessage() {
		return Friends.lastMessage();
	}

	/** Your Mistly friends as last read (every 20 seconds), unread first, then online. */
	public static List<Chat.Friend> friends() {
		return Friends.roster();
	}

	/** A Mistly friend wrote to you and you have not read it yet (the red dot of the Messages buttons). */
	public static boolean hasUnread() {
		for (Chat.Friend friend : Friends.roster()) {
			if (friend.unread) {
				return true;
			}
		}
		return false;
	}

	/** The friends list is read again at the next step (the conversations window just opened). */
	public static void refreshFriends() {
		if (worker != null) {
			worker.execute(new Runnable() {
				@Override
				public void run() {
					lastFriends = 0;
				}
			});
		}
	}

	/**
	 * The messages with the friend {@code uuid} after the message {@code after} (0: the last ones),
	 * read on the conversations thread as the launcher's Friends page reads them ({@code GET
	 * /messages/<uuid>}: reading them marks them as read). {@code done} gets them on the game thread,
	 * or null when they can't be read (not signed in, no longer friends, site unreachable).
	 */
	public static void messages(final String uuid, final long after, final java.util.function.Consumer<Chat.Conversation> done) {
		if (chat == null || !FRIEND_UUID.matcher(uuid).matches()) {
			done.accept(null);
			return;
		}
		chat.execute(new Runnable() {
			@Override
			public void run() {
				Chat.Conversation conversation = null;
				try {
					if (token != null && Config.get().network) {
						Response response = request("GET", "/messages/" + uuid + "?after=" + Math.max(0L, after) + (RECEIPTS ? "&receipts=1" : "&receipts=0"), null, TIMEOUT_MS);
						if (!expired(response) && response.status == 200) {
							conversation = conversation(new JsonParser().parse(response.body).getAsJsonObject());
						}
					}
				} catch (IOException | RuntimeException e) {
					// not read: null
				}
				final Chat.Conversation read = conversation;
				onGame(new Runnable() {
					@Override
					public void run() {
						done.accept(read);
					}
				});
			}
		});
	}

	/** One answer of {@code GET /messages/<uuid>}: messages, the last one the friend read, the deleted ones. */
	private static Chat.Conversation conversation(final JsonObject answer) {
		List<Chat.Message> messages = new ArrayList<Chat.Message>();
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
		List<Long> deleted = new ArrayList<Long>();
		if (answer.has("deleted") && answer.get("deleted").isJsonArray()) {
			for (JsonElement id : answer.getAsJsonArray("deleted")) {
				deleted.add(id.getAsLong());
			}
		}
		long seen = answer.has("seen") && answer.get("seen").isJsonPrimitive() ? answer.get("seen").getAsLong() : 0L;
		boolean typing = answer.has("typing") && answer.get("typing").isJsonPrimitive() && answer.get("typing").getAsBoolean();
		return new Chat.Conversation(messages, seen, deleted, typing);
	}

	/** Tells the friend {@code uuid} that you are writing to them ({@code POST /messages/<uuid>/typing}): they see it for a few seconds. */
	public static void tellTyping(final String uuid) {
		if (!RECEIPTS || chat == null || !FRIEND_UUID.matcher(uuid).matches()) {
			return;
		}
		chat.execute(new Runnable() {
			@Override
			public void run() {
				try {
					if (token != null && Config.get().network) {
						expired(post("/messages/" + uuid + "/typing", new JsonObject(), TIMEOUT_MS));
					}
				} catch (IOException | RuntimeException e) {
					// not told: nothing is lost
				}
			}
		});
	}

	/**
	 * Sends {@code text} to the friend {@code uuid} ({@code POST /messages/<uuid>}, as the launcher's
	 * Friends page), on the conversations thread. {@code done} is then told on the game thread how it
	 * went, with the seconds to wait when it was too fast.
	 */
	public static void sendMessage(final String uuid, final String text, final java.util.function.BiConsumer<Sent, Integer> done) {
		String message = text.trim();
		final String body = message.length() > MAX_MESSAGE ? message.substring(0, MAX_MESSAGE) : message;
		if (chat == null || body.isEmpty() || !FRIEND_UUID.matcher(uuid).matches()) {
			done.accept(Sent.FAILED, 0);
			return;
		}
		chat.execute(new Runnable() {
			@Override
			public void run() {
				Sent result = Sent.FAILED;
				int wait = 0;
				try {
					if (token == null || !Config.get().network) {
						result = Sent.REFUSED;
					} else {
						JsonObject json = new JsonObject();
						json.addProperty("text", body);
						Response response = post("/messages/" + uuid, json, TIMEOUT_MS);
						if (expired(response) || response.status == 403) {
							result = Sent.REFUSED;
						} else if (response.status == 429) {
							result = Sent.TOO_FAST;
							wait = retryAfter(response);
						} else if (response.status / 100 == 2) {
							result = Sent.SENT;
						}
					}
				} catch (IOException | RuntimeException e) {
					// not sent: FAILED
				}
				final Sent sent = result;
				final int seconds = wait;
				onGame(new Runnable() {
					@Override
					public void run() {
						done.accept(sent, seconds);
					}
				});
			}
		});
	}

	/** The seconds the site asks to wait: its Retry-After header, else {@code retry_after}, else 10. */
	private static int retryAfter(final Response response) {
		try {
			if (response.retryAfter != null && !response.retryAfter.trim().isEmpty()) {
				return Math.max(1, Math.min(600, Integer.parseInt(response.retryAfter.trim())));
			}
			JsonObject answer = new JsonParser().parse(response.body).getAsJsonObject();
			if (answer.has("retry_after")) {
				return Math.max(1, Math.min(600, answer.get("retry_after").getAsInt()));
			}
		} catch (RuntimeException e) {
			// neither: the default
		}
		return 10;
	}

	private static String text(final JsonObject data, final String key) {
		JsonElement value = data.get(key);
		return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
	}

	/** The site no longer knows our token (it restarted, or we were away too long): sign in again. */
	private static boolean expired(final Response response) {
		if (response.status == 401) {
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

	// ── the token, kept between game sessions (shared with the Fabric versions when the launcher started the game) ──

	private static File tokenFile() {
		String dir = System.getProperty("misty.launcher.dir");
		File folder = dir == null || dir.isEmpty() ? new File(minecraft.mcDataDir, "config") : new File(dir);
		return new File(folder, "misty-network.json");
	}

	/** Once per game: the token of an earlier session, if it is for this account. */
	private static void restore() {
		if (restored) {
			return;
		}
		restored = true;
		try {
			File file = tokenFile();
			if (!file.isFile()) {
				return;
			}
			JsonObject saved = new JsonParser().parse(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8)).getAsJsonObject();
			UUID self = minecraft.getSession().func_148256_e().getId();
			if (saved.has("uuid") && saved.has("token") && self != null && self.toString().equals(saved.get("uuid").getAsString())) {
				token = saved.get("token").getAsString();
				early = saved.has("early") && saved.get("early").getAsBoolean();
				// a refusal of this token is not a reason to back off
				loggedInAt = 0;
				lastPresence = 0;
				sentOutfit = null;
			}
		} catch (IOException | RuntimeException e) {
			// unreadable: a new proof later
		}
	}

	private static void save(final UUID self) {
		try {
			JsonObject saved = new JsonObject();
			saved.addProperty("uuid", self.toString());
			saved.addProperty("token", token);
			saved.addProperty("early", early);
			File file = tokenFile();
			Files.createDirectories(file.getParentFile().toPath());
			Files.write(file.toPath(), saved.toString().getBytes(StandardCharsets.UTF_8));
		} catch (IOException | RuntimeException e) {
			// not kept: a new proof at the next start
		}
	}

	private static void forget() {
		try {
			Files.deleteIfExists(tokenFile().toPath());
		} catch (IOException e) {
			// kept: refused at the next start, then forgotten
		}
	}

	private static final class Response {
		final int status;
		final String body;
		/** The site's Retry-After header (null: none). */
		final String retryAfter;

		Response(final int status, final String body, final String retryAfter) {
			this.status = status;
			this.body = body;
			this.retryAfter = retryAfter;
		}
	}

	private static Response post(final String path, final JsonObject body, final int timeout) throws IOException {
		return request("POST", path, body, timeout);
	}

	private static Response request(final String method, final String path, final JsonObject body, final int timeout) throws IOException {
		HttpURLConnection connection = (HttpURLConnection)new URL(API + path).openConnection();
		try {
			connection.setConnectTimeout(timeout);
			// the token goes to the site only, never where an answer would send it
			connection.setInstanceFollowRedirects(false);
			connection.setReadTimeout(timeout);
			connection.setRequestMethod(method);
			if (body != null) {
				connection.setDoOutput(true);
				connection.setRequestProperty("Content-Type", "application/json");
			}
			connection.setRequestProperty("User-Agent", "MistyClient/" + MistlyClient.version() + "+mc1.7.10");
			String bearer = token;
			if (bearer != null) {
				connection.setRequestProperty("Authorization", "Bearer " + bearer);
			}
			if (body != null) {
				OutputStream out = connection.getOutputStream();
				try {
					out.write(body.toString().getBytes(StandardCharsets.UTF_8));
				} finally {
					out.close();
				}
			}
			int status = connection.getResponseCode();
			InputStream in = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
			ByteArrayOutputStream read = new ByteArrayOutputStream();
			if (in != null) {
				try {
					byte[] buffer = new byte[4096];
					int n;
					while ((n = in.read(buffer)) > 0) {
						if (read.size() + n > 1024 * 1024) {
							throw new IOException("Answer too large");
						}
						read.write(buffer, 0, n);
					}
				} finally {
					in.close();
				}
			}
			return new Response(status, new String(read.toByteArray(), StandardCharsets.UTF_8), connection.getHeaderField("Retry-After"));
		} finally {
			connection.disconnect();
		}
	}
}
