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

package online.mistylauncher.client.cosmetics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.net.Limits;
import org.jspecify.annotations.Nullable;

/**
 * The skins of Minecraft names, asked to Mojang: for the players of the servers that give no skin
 * (offline-mode servers without a skin plugin: everyone in the default skin) and for the Minime in
 * another player's skin. Only the names go to Mojang, never the token.
 *
 * <p>Mojang answers 429 when asked too much: the names wait in a queue that one thread goes
 * through, one request at a time and spaced out; the ids by ten (one request for ten names), then
 * one profile per player. After a 429 everything waits, longer each time. What Mojang said is kept
 * a day in {@code config/mistly-skins.json}: a server joined again costs nothing.
 */
public final class SkinsByName {
	private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
	/** Between two requests to Mojang. */
	private static final long SPACING_MS = 800;
	/** The waits after a 429: 1 min, 2 min, then 5 min. */
	private static final long[] BACKOFF_MS = { 60_000, 120_000, 300_000 };
	/** A skin kept on disk is used this long. */
	private static final long KEEP_MS = 24 * 3600_000L;
	/** A name that is no account is asked again after this. */
	private static final long UNKNOWN_MS = 3600_000L;
	/** The names on disk at most (the oldest go). */
	private static final int KEEP_MAX = 3000;
	private static final int BATCH = 10;

	/** What is known of a name: its profile with the skin, or null when it is no account. */
	private record Known(@Nullable GameProfile profile, long at) {
	}

	private static final Map<String, Known> KNOWN = new ConcurrentHashMap<>();
	private static final Set<String> QUEUE = java.util.Collections.synchronizedSet(new LinkedHashSet<>());
	private static boolean started;
	private static boolean loaded;
	private static volatile boolean dirty;

	private SkinsByName() {
	}

	/** A Minecraft name as typed, or "" when it cannot be one. */
	public static String clean(final @Nullable String name) {
		return name != null && NAME.matcher(name.strip()).matches() ? name.strip() : "";
	}

	/**
	 * The profile (with the skin) of the account of this name; null while it is asked, or when no
	 * account has this name. The first call queues the name.
	 */
	public static @Nullable GameProfile profile(final @Nullable String name) {
		String clean = clean(name);
		if (clean.isEmpty()) {
			return null;
		}
		start();
		String key = clean.toLowerCase(Locale.ROOT);
		Known known = KNOWN.get(key);
		long now = System.currentTimeMillis();
		if (known == null || now - known.at() > (known.profile() != null ? KEEP_MS : UNKNOWN_MS)) {
			QUEUE.add(clean);
		}
		return known != null ? known.profile() : null;
	}

	/** The id of the account of this name, null while it is not known. */
	public static @Nullable UUID id(final @Nullable String name) {
		GameProfile profile = profile(name);
		return profile != null ? online.mistylauncher.client.compat.Versions.id(profile) : null;
	}

	private static synchronized void start() {
		if (started) {
			return;
		}
		started = true;
		read();
		Thread worker = new Thread(SkinsByName::work, "Mistly skins");
		worker.setDaemon(true);
		worker.start();
	}

	private static void work() {
		int refusals = 0;
		long lastSave = 0;
		while (true) {
			try {
				Thread.sleep(SPACING_MS);
				if (dirty && System.currentTimeMillis() - lastSave > 30_000) {
					dirty = false;
					lastSave = System.currentTimeMillis();
					write();
				}
				List<String> names = take();
				if (names.isEmpty()) {
					continue;
				}
				ids(names);
				refusals = 0;
			} catch (Refused e) {
				// Mojang asks us to slow down: the names stay queued, everything waits
				long wait = BACKOFF_MS[Math.min(refusals++, BACKOFF_MS.length - 1)];
				MistyClient.LOG.info("Skins: Mojang refused (429), next try in {} s", wait / 1000);
				try {
					Thread.sleep(wait);
				} catch (InterruptedException interrupted) {
					return;
				}
			} catch (InterruptedException e) {
				return;
			} catch (Exception e) {
				MistyClient.LOG.debug("Skins: Mojang not reached", e);
			}
		}
	}

	/** The next names of the queue (up to ten), still in it until they are answered. */
	private static List<String> take() {
		List<String> names = new ArrayList<>();
		synchronized (QUEUE) {
			for (Iterator<String> it = QUEUE.iterator(); it.hasNext() && names.size() < BATCH;) {
				names.add(it.next());
			}
		}
		return names;
	}

	/** The ids of these names (one request), then the profile of each, spaced out. */
	private static void ids(final List<String> names) throws Exception {
		JsonArray body = new JsonArray();
		names.forEach(body::add);
		HttpResponse<String> response = send(HttpRequest.newBuilder(URI.create("https://api.minecraftservices.com/minecraft/profile/lookup/bulk/byname"))
			.header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body.toString())));
		if (response.statusCode() != 200) {
			throw new IOException("ids: HTTP " + response.statusCode());
		}
		Map<String, String> ids = new java.util.HashMap<>();
		for (JsonElement element : JsonParser.parseString(response.body()).getAsJsonArray()) {
			JsonObject found = element.getAsJsonObject();
			ids.put(found.get("name").getAsString().toLowerCase(Locale.ROOT), found.get("id").getAsString());
		}
		for (String name : names) {
			String key = name.toLowerCase(Locale.ROOT);
			String hex = ids.get(key);
			if (hex != null) {
				Thread.sleep(SPACING_MS);
			}
			// a name that is no account (or an account Mojang gave no skin for): kept as such, asked again later
			GameProfile profile = hex != null ? textures(hex, name) : null;
			KNOWN.put(key, new Known(profile, System.currentTimeMillis()));
			QUEUE.remove(name);
			dirty = true;
		}
	}

	/** The profile with the skin of an id; null when Mojang gave no skin this time (asked again later). */
	private static @Nullable GameProfile textures(final String hex, final String name) throws Exception {
		HttpResponse<String> response = send(HttpRequest.newBuilder(URI.create("https://sessionserver.mojang.com/session/minecraft/profile/" + hex + "?unsigned=false")).GET());
		if (response.statusCode() != 200) {
			return null;
		}
		JsonObject found = JsonParser.parseString(response.body()).getAsJsonObject();
		String realName = found.has("name") ? found.get("name").getAsString() : name;
		for (JsonElement element : found.getAsJsonArray("properties")) {
			JsonObject property = element.getAsJsonObject();
			if ("textures".equals(property.get("name").getAsString())) {
				String signature = property.has("signature") ? property.get("signature").getAsString() : null;
				return make(uuid(hex), realName, property.get("value").getAsString(), signature);
			}
		}
		return null;
	}

	private static HttpResponse<String> send(final HttpRequest.Builder request) throws Exception {
		HttpResponse<String> response = HTTP.send(request.timeout(Duration.ofSeconds(10)).build(), Limits.text(64 * 1024));
		if (response.statusCode() == 429) {
			throw new Refused();
		}
		return response;
	}

	/** Mojang answered 429. */
	private static final class Refused extends Exception {
		Refused() {
			super(null, null, false, false);
		}
	}

	private static UUID uuid(final String hex) {
		return UUID.fromString(hex.replace("-", "").replaceFirst("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5"));
	}

	private static GameProfile make(final UUID id, final String name, final String value, final @Nullable String signature) {
		Property textures = new Property("textures", value, signature);
		//? if >=1.21.9 {
		return new GameProfile(id, name, new com.mojang.authlib.properties.PropertyMap(com.google.common.collect.ImmutableMultimap.of("textures", textures)));
		//?} else {
		/*GameProfile profile = new GameProfile(id, name);
		profile.getProperties().put("textures", textures);
		return profile;
		*///?}
	}

	// ── kept on disk ──

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("mistly-skins.json");
	}

	private static void read() {
		if (loaded) {
			return;
		}
		loaded = true;
		try {
			if (!Files.isRegularFile(file())) {
				return;
			}
			long now = System.currentTimeMillis();
			JsonObject all = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonObject();
			for (Map.Entry<String, JsonElement> entry : all.entrySet()) {
				JsonObject kept = entry.getValue().getAsJsonObject();
				long at = kept.get("at").getAsLong();
				if (now - at > KEEP_MS) {
					continue;
				}
				String signature = kept.has("signature") ? kept.get("signature").getAsString() : null;
				KNOWN.put(entry.getKey(), new Known(make(uuid(kept.get("id").getAsString()), kept.get("name").getAsString(), kept.get("value").getAsString(), signature), at));
			}
		} catch (IOException | RuntimeException e) {
			MistyClient.LOG.warn("Skins: kept skins unreadable", e);
		}
	}

	private static void write() {
		long now = System.currentTimeMillis();
		List<Map.Entry<String, Known>> kept = new ArrayList<>();
		for (Map.Entry<String, Known> entry : KNOWN.entrySet()) {
			if (entry.getValue().profile() != null && now - entry.getValue().at() <= KEEP_MS) {
				kept.add(entry);
			}
		}
		kept.sort((a, b) -> Long.compare(b.getValue().at(), a.getValue().at()));
		JsonObject all = new JsonObject();
		for (Map.Entry<String, Known> entry : kept.subList(0, Math.min(KEEP_MAX, kept.size()))) {
			GameProfile profile = entry.getValue().profile();
			Property textures = properties(profile).get("textures").iterator().next();
			JsonObject json = new JsonObject();
			json.addProperty("id", online.mistylauncher.client.compat.Versions.id(profile).toString());
			json.addProperty("name", online.mistylauncher.client.compat.Versions.name(profile));
			json.addProperty("value", textures.value());
			if (textures.signature() != null) {
				json.addProperty("signature", textures.signature());
			}
			json.addProperty("at", entry.getValue().at());
			all.add(entry.getKey(), json);
		}
		try {
			Files.createDirectories(file().getParent());
			Files.writeString(file(), all.toString(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			MistyClient.LOG.warn("Skins: not kept", e);
		}
	}

	/** The profile's properties (a record since 1.21.9). */
	static com.mojang.authlib.properties.PropertyMap properties(final GameProfile profile) {
		//? if >=1.21.9 {
		return profile.properties();
		//?} else {
		/*return profile.getProperties();
		*///?}
	}

	/** True when the profile carries a skin (the server gave one). */
	public static boolean hasTextures(final GameProfile profile) {
		return !properties(profile).get("textures").isEmpty();
	}
}
