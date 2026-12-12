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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.ImageBufferDownload;
import net.minecraft.client.renderer.ThreadDownloadImageData;
import net.minecraft.util.ResourceLocation;

/**
 * Skins on 1.6.4: the game asks them to Mojang's old skin server, closed since. Here a player's
 * skin address comes from their account's profile (id from {@link Accounts}), asked once, in the
 * background, never more than one request every few seconds; once known, the player's skin
 * texture is made again from it.
 */
public final class Skins {
	private static final String PROFILE_URL = "https://sessionserver.mojang.com/session/minecraft/profile/";
	private static final int TIMEOUT_MS = 8_000;
	private static final long ASK_EVERY_MS = 3_000;
	private static final long BACKOFF_MS = 60_000;

	/** The skin address of each name ("" : no skin, the default one). */
	private static final Map<String, String> URLS = new ConcurrentHashMap<String, String>();
	/** The address each name's texture was last made from. */
	private static final Map<String, String> APPLIED = new ConcurrentHashMap<String, String>();
	private static long nextAsk;

	private Skins() {
	}

	/**
	 * Render thread, for a player about to be drawn: makes their skin texture again once its
	 * address is known. Returns their skin's location.
	 */
	public static ResourceLocation skin(final String name) {
		ResourceLocation location = AbstractClientPlayer.getLocationSkin(name);
		String url = URLS.get(name);
		if (url != null && !url.isEmpty() && !url.equals(APPLIED.get(name))) {
			APPLIED.put(name, url);
			ThreadDownloadImageData texture = new ThreadDownloadImageData(url, AbstractClientPlayer.locationStevePng, new ImageBufferDownload());
			Minecraft.getMinecraft().getTextureManager().loadTexture(location, texture);
		}
		return location;
	}

	/** Background thread (the Mistly network's): asks one wanted skin address, when allowed. */
	public static void lookup(final Iterable<String> names) {
		long now = System.currentTimeMillis();
		if (now < nextAsk) {
			return;
		}
		for (String name : names) {
			if (URLS.containsKey(name)) {
				continue;
			}
			UUID id = Accounts.idOf(name);
			if (id == null) {
				continue;
			}
			nextAsk = now + ASK_EVERY_MS;
			try {
				URLS.put(name, ask(id));
			} catch (IOException | RuntimeException e) {
				nextAsk = now + BACKOFF_MS;
			}
			return;
		}
	}

	private static String ask(final UUID id) throws IOException {
		HttpURLConnection connection = (HttpURLConnection)new URL(PROFILE_URL + id.toString().replace("-", "")).openConnection();
		connection.setConnectTimeout(TIMEOUT_MS);
		connection.setReadTimeout(TIMEOUT_MS);
		int status = connection.getResponseCode();
		if (status != 200) {
			connection.disconnect();
			if (status == 204 || status == 404) {
				return "";
			}
			throw new IOException("profile: " + status);
		}
		String text = read(connection.getInputStream());
		connection.disconnect();
		for (JsonElement property : new JsonParser().parse(text).getAsJsonObject().getAsJsonArray("properties")) {
			JsonObject entry = property.getAsJsonObject();
			if ("textures".equals(entry.get("name").getAsString())) {
				String decoded = new String(java.util.Base64.getDecoder().decode(entry.get("value").getAsString()), StandardCharsets.UTF_8);
				JsonObject textures = new JsonParser().parse(decoded).getAsJsonObject().getAsJsonObject("textures");
				if (textures != null && textures.has("SKIN")) {
					return textures.getAsJsonObject("SKIN").get("url").getAsString();
				}
			}
		}
		return "";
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
