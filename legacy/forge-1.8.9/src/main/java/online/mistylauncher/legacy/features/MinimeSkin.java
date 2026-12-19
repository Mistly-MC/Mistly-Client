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

package online.mistylauncher.legacy.features;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.SkinManager;
import net.minecraft.util.ResourceLocation;

/**
 * The Minime in another player's skin, chosen by name in the wardrobe (empty: your own skin). The
 * name goes to Mojang (its id, then its profile with the skin), once per name and session; a name
 * Mojang does not answer for is asked again 5 minutes later at the earliest. Only the name is
 * sent, never the token.
 */
public final class MinimeSkin {
	private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
	private static final long RETRY_MS = 300_000;

	/** A name asked: its skin once Mojang gave it (null meanwhile, or when unknown). */
	private static final class Known {
		final ResourceLocation skin;
		final boolean slim;
		final long askedAt;

		Known(final ResourceLocation skin, final boolean slim, final long askedAt) {
			this.skin = skin;
			this.slim = slim;
			this.askedAt = askedAt;
		}
	}

	private static final Map<String, Known> KNOWN = new ConcurrentHashMap<String, Known>();
	private static final Map<String, Boolean> ASKING = new ConcurrentHashMap<String, Boolean>();

	private MinimeSkin() {
	}

	/** A Minecraft name as typed, or "" when it cannot be one. */
	public static String clean(final String name) {
		return name != null && NAME.matcher(name.trim()).matches() ? name.trim() : "";
	}

	/** The skin of this name once Mojang gave it, null meanwhile (or when it is not a player): your own is shown then. */
	public static ResourceLocation texture(final String name) {
		Known known = known(name);
		return known != null ? known.skin : null;
	}

	/** Whether the skin of this name has slim arms (false while it is not here). */
	public static boolean slim(final String name) {
		Known known = known(name);
		return known != null && known.skin != null && known.slim;
	}

	private static Known known(final String name) {
		final String clean = clean(name);
		if (clean.isEmpty()) {
			return null;
		}
		final String key = clean.toLowerCase(Locale.ROOT);
		Known known = KNOWN.get(key);
		if (known != null && (known.skin != null || System.currentTimeMillis() - known.askedAt < RETRY_MS)) {
			return known;
		}
		if (ASKING.put(key, Boolean.TRUE) == null) {
			Thread thread = new Thread(new Runnable() {
				@Override
				public void run() {
					try {
						fetch(key, clean);
					} finally {
						ASKING.remove(key);
					}
				}
			}, "Mistly Minime skin");
			thread.setDaemon(true);
			thread.start();
		}
		return known;
	}

	private static void fetch(final String key, final String name) {
		final long now = System.currentTimeMillis();
		try {
			JsonObject id = get("https://api.mojang.com/users/profiles/minecraft/" + name);
			if (id == null || !id.has("id")) {
				KNOWN.put(key, new Known(null, false, now));
				return;
			}
			String hex = id.get("id").getAsString();
			UUID uuid = UUID.fromString(hex.replaceFirst("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5"));
			final Minecraft minecraft = Minecraft.getMinecraft();
			GameProfile filled = minecraft.getSessionService().fillProfileProperties(new GameProfile(uuid, name), false);
			Map<MinecraftProfileTexture.Type, MinecraftProfileTexture> textures = minecraft.getSessionService().getTextures(filled, false);
			final MinecraftProfileTexture texture = textures.get(MinecraftProfileTexture.Type.SKIN);
			if (texture == null) {
				KNOWN.put(key, new Known(null, false, now));
				return;
			}
			minecraft.addScheduledTask(new Runnable() {
				@Override
				public void run() {
					minecraft.getSkinManager().loadSkin(texture, MinecraftProfileTexture.Type.SKIN, new SkinManager.SkinAvailableCallback() {
						@Override
						public void skinAvailable(final MinecraftProfileTexture.Type type, final ResourceLocation location, final MinecraftProfileTexture loaded) {
							KNOWN.put(key, new Known(location, "slim".equals(loaded.getMetadata("model")), now));
						}
					});
				}
			});
		} catch (Exception e) {
			// offline, or Mojang refused (429): asked again later
			KNOWN.put(key, new Known(null, false, now));
		}
	}

	private static JsonObject get(final String url) throws java.io.IOException {
		HttpURLConnection connection = (HttpURLConnection)new URL(url).openConnection();
		connection.setConnectTimeout(8_000);
		connection.setReadTimeout(10_000);
		if (connection.getResponseCode() != 200) {
			return null;
		}
		InputStream in = connection.getInputStream();
		try {
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] buffer = new byte[4096];
			int n;
			while ((n = in.read(buffer)) > 0) {
				out.write(buffer, 0, n);
				if (out.size() > 64 * 1024) {
					return null;
				}
			}
			return new JsonParser().parse(new String(out.toByteArray(), StandardCharsets.UTF_8)).getAsJsonObject();
		} finally {
			in.close();
		}
	}
}
