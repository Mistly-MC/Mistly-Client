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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import net.minecraft.world.entity.player.PlayerSkin;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.ui.PlayerPreview;
import org.jspecify.annotations.Nullable;

/**
 * The Minime in another player's skin, chosen by name in the wardrobe (empty: the skin of the
 * player it sits on). The name goes to Mojang (its id, then its profile with the skin), once per
 * name and session; a name Mojang does not answer for is asked again 5 minutes later at the
 * earliest. Only the name is sent, never the token.
 */
public final class MinimeSkin {
	private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
	private static final long RETRY_MS = 300_000;
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

	/** A name asked: its profile with the skin once Mojang answered (null meanwhile, or when unknown). */
	private record Known(@Nullable GameProfile profile, long askedAt) {
	}

	private static final Map<String, Known> KNOWN = new ConcurrentHashMap<>();
	private static final Map<String, Boolean> ASKING = new ConcurrentHashMap<>();

	private MinimeSkin() {
	}

	/** A Minecraft name as typed, or "" when it cannot be one. */
	public static String clean(final @Nullable String name) {
		return name != null && NAME.matcher(name.strip()).matches() ? name.strip() : "";
	}

	/**
	 * The Minime's skin: the one of {@code name} once Mojang gave it, else {@code fallback} (the
	 * skin of the player it sits on).
	 */
	public static PlayerSkin skin(final @Nullable String name, final PlayerSkin fallback) {
		GameProfile profile = profile(name);
		return profile != null ? PlayerPreview.skin(profile) : fallback;
	}

	/** The profile (with the skin) of this name, null while it is asked or when it is not a player. */
	public static @Nullable GameProfile profile(final @Nullable String name) {
		String clean = clean(name);
		if (clean.isEmpty()) {
			return null;
		}
		String key = clean.toLowerCase(Locale.ROOT);
		Known known = KNOWN.get(key);
		if (known != null && (known.profile() != null || System.currentTimeMillis() - known.askedAt() < RETRY_MS)) {
			return known.profile();
		}
		if (ASKING.putIfAbsent(key, Boolean.TRUE) == null) {
			Thread thread = new Thread(() -> {
				try {
					KNOWN.put(key, new Known(fetch(clean), System.currentTimeMillis()));
				} finally {
					ASKING.remove(key);
				}
			}, "Mistly Minime skin");
			thread.setDaemon(true);
			thread.start();
		}
		return known != null ? known.profile() : null;
	}

	private static @Nullable GameProfile fetch(final String name) {
		try {
			JsonObject id = get("https://api.mojang.com/users/profiles/minecraft/" + name);
			if (id == null || !id.has("id")) {
				return null;
			}
			String hex = id.get("id").getAsString();
			JsonObject found = get("https://sessionserver.mojang.com/session/minecraft/profile/" + hex + "?unsigned=false");
			if (found == null || !found.has("properties")) {
				return null;
			}
			UUID uuid = UUID.fromString(hex.replaceFirst("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5"));
			String realName = found.has("name") ? found.get("name").getAsString() : name;
			for (JsonElement element : found.getAsJsonArray("properties")) {
				JsonObject property = element.getAsJsonObject();
				if ("textures".equals(property.get("name").getAsString())) {
					String signature = property.has("signature") ? property.get("signature").getAsString() : null;
					Property textures = new Property("textures", property.get("value").getAsString(), signature);
					//? if >=1.21.9 {
					return new GameProfile(uuid, realName, new com.mojang.authlib.properties.PropertyMap(com.google.common.collect.ImmutableMultimap.of("textures", textures)));
					//?} else {
					/*GameProfile profile = new GameProfile(uuid, realName);
					profile.getProperties().put("textures", textures);
					return profile;
					*///?}
				}
			}
		} catch (Exception e) {
			MistyClient.LOG.debug("Minime skin of {} not found", name, e);
		}
		return null;
	}

	private static @Nullable JsonObject get(final String url) throws java.io.IOException, InterruptedException {
		HttpResponse<String> response = HTTP.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10)).GET().build(),
			online.mistylauncher.client.net.Limits.text(64 * 1024));
		if (response.statusCode() != 200 || response.body() == null) {
			return null;
		}
		return JsonParser.parseString(response.body()).getAsJsonObject();
	}
}
