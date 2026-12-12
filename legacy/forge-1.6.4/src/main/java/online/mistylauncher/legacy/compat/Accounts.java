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

package online.mistylauncher.legacy.compat;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;

/**
 * Accounts on 1.6.4, which has no authlib: the own account from the session the launcher gives
 * ("token:<access token>:<id>"), the Mojang join made over HTTP, and the other players' ids found
 * from their names (the 1.6.4 game knows only names), at Mojang, by batches of ten, kept, and never
 * more than one request every few seconds (no 429).
 *
 * <p>The access token only ever goes to Mojang's session server, as the game's own join does.
 */
public final class Accounts {
	private static final String JOIN_URL = "https://sessionserver.mojang.com/session/minecraft/join";
	private static final String LOOKUP_URL = "https://api.minecraftservices.com/minecraft/profile/lookup/bulk/byname";
	private static final int TIMEOUT_MS = 8_000;
	/** Between two lookups at Mojang. */
	private static final long LOOKUP_EVERY_MS = 6_000;
	/** A name Mojang did not know is asked again after this long. */
	private static final long FORGET_MISS_MS = 10 * 60_000;
	/** After a refusal (429 or other): this long before asking again. */
	private static final long BACKOFF_MS = 60_000;

	private static final Map<String, UUID> IDS = new ConcurrentHashMap<String, UUID>();
	private static final Map<String, Long> MISSES = new ConcurrentHashMap<String, Long>();
	private static final Set<String> WANTED = java.util.Collections.synchronizedSet(new LinkedHashSet<String>());
	private static long nextLookup;

	private Accounts() {
	}

	/** The own account (null id when the game runs offline). */
	public static Profile self() {
		Minecraft minecraft = Minecraft.getMinecraft();
		String name = minecraft.getSession().getUsername();
		String[] parts = sessionParts();
		UUID id = parts != null ? parseId(parts[2]) : null;
		if (id != null) {
			IDS.put(name.toLowerCase(java.util.Locale.ROOT), id);
		}
		return new Profile(id, name);
	}

	/** The access token, or null (offline). */
	public static String token() {
		String[] parts = sessionParts();
		return parts != null ? parts[1] : null;
	}

	private static String[] sessionParts() {
		String session = Minecraft.getMinecraft().getSession().getSessionID();
		if (session == null || !session.startsWith("token:")) {
			return null;
		}
		String[] parts = session.split(":");
		return parts.length >= 3 ? parts : null;
	}

	/** An id written with or without its dashes, or null. */
	public static UUID parseId(final String text) {
		if (text == null) {
			return null;
		}
		String plain = text.replace("-", "");
		if (plain.length() != 32) {
			return null;
		}
		try {
			return new UUID(Long.parseUnsignedLong(plain.substring(0, 16), 16), Long.parseUnsignedLong(plain.substring(16), 16));
		} catch (NumberFormatException e) {
			return null;
		}
	}

	/** Proves the account to Mojang for a server id (as the game's join). False: refused or unreachable. */
	public static boolean join(final String serverId) {
		int status = joinStatus(serverId);
		return status == 204 || status == 200;
	}

	/** The join's HTTP status (-1: offline or unreachable). */
	public static int joinStatus(final String serverId) {
		Profile self = self();
		String token = token();
		if (self.getId() == null || token == null) {
			return -1;
		}
		JsonObject body = new JsonObject();
		body.addProperty("accessToken", token);
		body.addProperty("selectedProfile", self.getId().toString().replace("-", ""));
		body.addProperty("serverId", serverId);
		try {
			HttpURLConnection connection = (HttpURLConnection)new URL(JOIN_URL).openConnection();
			connection.setConnectTimeout(TIMEOUT_MS);
			connection.setReadTimeout(TIMEOUT_MS);
			connection.setRequestMethod("POST");
			connection.setDoOutput(true);
			connection.setRequestProperty("Content-Type", "application/json");
			try (OutputStream out = connection.getOutputStream()) {
				out.write(body.toString().getBytes(StandardCharsets.UTF_8));
			}
			int status = connection.getResponseCode();
			connection.disconnect();
			return status;
		} catch (IOException | RuntimeException e) {
			return -1;
		}
	}

	/** A player's id from their name: known (null until Mojang has answered; asked in the background). */
	public static UUID idOf(final String name) {
		String key = name.toLowerCase(java.util.Locale.ROOT);
		UUID id = IDS.get(key);
		if (id != null) {
			return id;
		}
		Long missed = MISSES.get(key);
		if (missed == null || System.currentTimeMillis() - missed > FORGET_MISS_MS) {
			WANTED.add(name);
		}
		return null;
	}

	/** Background thread: asks Mojang the ids of up to ten wanted names, when allowed. */
	public static void lookup() {
		long now = System.currentTimeMillis();
		if (now < nextLookup || WANTED.isEmpty()) {
			return;
		}
		nextLookup = now + LOOKUP_EVERY_MS;
		List<String> names = new ArrayList<String>();
		synchronized (WANTED) {
			for (String name : WANTED) {
				if (names.size() == 10) {
					break;
				}
				names.add(name);
			}
			WANTED.removeAll(names);
		}
		JsonArray body = new JsonArray();
		for (String name : names) {
			body.add(new com.google.gson.JsonPrimitive(name));
		}
		try {
			HttpURLConnection connection = (HttpURLConnection)new URL(LOOKUP_URL).openConnection();
			connection.setConnectTimeout(TIMEOUT_MS);
			connection.setReadTimeout(TIMEOUT_MS);
			connection.setRequestMethod("POST");
			connection.setDoOutput(true);
			connection.setRequestProperty("Content-Type", "application/json");
			try (OutputStream out = connection.getOutputStream()) {
				out.write(body.toString().getBytes(StandardCharsets.UTF_8));
			}
			int status = connection.getResponseCode();
			if (status != 200) {
				// refused (too many requests, or other): wait longer, ask again later
				nextLookup = now + BACKOFF_MS;
				synchronized (WANTED) {
					WANTED.addAll(names);
				}
				connection.disconnect();
				return;
			}
			String text = read(connection.getInputStream());
			connection.disconnect();
			Set<String> found = new java.util.HashSet<String>();
			for (JsonElement element : new JsonParser().parse(text).getAsJsonArray()) {
				JsonObject profile = element.getAsJsonObject();
				UUID id = parseId(profile.get("id").getAsString());
				String name = profile.get("name").getAsString().toLowerCase(java.util.Locale.ROOT);
				if (id != null) {
					IDS.put(name, id);
					found.add(name);
				}
			}
			for (String name : names) {
				String key = name.toLowerCase(java.util.Locale.ROOT);
				if (!found.contains(key)) {
					MISSES.put(key, now);
				}
			}
		} catch (IOException | RuntimeException e) {
			nextLookup = now + BACKOFF_MS;
		}
	}

	private static String read(final InputStream in) throws IOException {
		try (InputStream input = in) {
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] buffer = new byte[8192];
			int n;
			while ((n = input.read(buffer)) > 0) {
				out.write(buffer, 0, n);
			}
			return new String(out.toByteArray(), StandardCharsets.UTF_8);
		}
	}
}
