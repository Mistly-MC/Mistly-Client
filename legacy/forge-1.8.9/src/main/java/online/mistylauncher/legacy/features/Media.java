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
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;

/**
 * Pictures and songs from outside the game, as in the Fabric versions:
 * <ul>
 * <li>Music: the song playing on the computer (Spotify, Deezer, a browser…). The launcher reads it
 * from Windows' media controls and writes {@code music.json} and {@code music-cover.png} in its
 * folder; this reads them again when they change.</li>
 * <li>Server flag: the country of the server played on (ipwho.is, from its IP), its flag from
 * flagcdn.com, once per server joined. Nothing for local and private addresses, nor behind a DDoS
 * protection (its IP is not where the server is), nor while the Server module or its flag is off.</li>
 * </ul>
 */
public final class Media {
	/** The song, as last read. Times in milliseconds; {@code at}: when the position was measured. */
	public static final class Song {
		public final String title;
		public final String artist;
		public final String app;
		public final boolean playing;
		public final long position;
		public final long duration;
		public final long at;
		public final long cover;

		public Song(final String title, final String artist, final String app, final boolean playing, final long position, final long duration,
			final long at, final long cover) {
			this.title = title;
			this.artist = artist;
			this.app = app;
			this.playing = playing;
			this.position = position;
			this.duration = duration;
			this.at = at;
			this.cover = cover;
		}

		/** Where the song is now: the measured position, moved on by the time since (while playing). */
		public long positionNow() {
			long now = this.playing ? this.position + Math.max(0, System.currentTimeMillis() - this.at) : this.position;
			return this.duration > 0 ? Math.min(now, this.duration) : now;
		}
	}

	private static Song song;
	private static long lastModified = -1;
	private static long loadedCover = -1;
	private static ResourceLocation cover;
	private static int coverWidth;
	private static int coverHeight;
	private static int ticks;

	private static NetHandlerPlayClient connection;
	private static volatile BufferedImage flagImage;
	private static ResourceLocation flag;
	private static int flagWidth;
	private static int flagHeight;

	private Media() {
	}

	public static Song song() {
		return song;
	}

	/** The cover of the current song, null while there is none. */
	public static ResourceLocation cover() {
		return cover != null && song != null && song.cover == loadedCover ? cover : null;
	}

	public static int coverWidth() {
		return coverWidth;
	}

	public static int coverHeight() {
		return coverHeight;
	}

	/** The flag of the current server, null while unknown. */
	public static ResourceLocation flag() {
		return flag;
	}

	public static int flagWidth() {
		return flagWidth;
	}

	public static int flagHeight() {
		return flagHeight;
	}

	public static void tick(final Minecraft minecraft) {
		music(minecraft);
		server(minecraft);
	}

	// ── music ──

	private static void music(final Minecraft minecraft) {
		if (++ticks < 10) {
			return;
		}
		ticks = 0;
		String dir = System.getProperty("misty.launcher.dir");
		if (dir == null || dir.isEmpty()) {
			return;
		}
		try {
			File file = new File(dir, "music.json");
			if (!file.isFile()) {
				song = null;
				lastModified = -1;
				return;
			}
			if (file.lastModified() == lastModified) {
				return;
			}
			lastModified = file.lastModified();
			JsonObject json = new JsonParser().parse(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8)).getAsJsonObject();
			song = new Song(text(json, "title"), text(json, "artist"), text(json, "app"), json.has("playing") && json.get("playing").getAsBoolean(),
				number(json, "position"), number(json, "duration"), number(json, "at"), number(json, "cover"));
			if (song.cover != loadedCover) {
				loadCover(minecraft, new File(dir, "music-cover.png"), song.cover);
			}
		} catch (IOException | RuntimeException e) {
			// half-written file: read again at the next check
			lastModified = -1;
		}
	}

	private static void loadCover(final Minecraft minecraft, final File file, final long id) {
		loadedCover = id;
		if (cover != null) {
			minecraft.getTextureManager().deleteTexture(cover);
			cover = null;
		}
		if (id == 0 || !file.isFile()) {
			return;
		}
		try {
			// written by the launcher, but checked like a download: a cover too big is not decoded
			byte[] data = file.length() <= 4 * 1024 * 1024 ? Files.readAllBytes(file.toPath()) : null;
			BufferedImage image = pngFits(data, 2048) ? ImageIO.read(new ByteArrayInputStream(data)) : null;
			if (image != null) {
				coverWidth = image.getWidth();
				coverHeight = image.getHeight();
				cover = minecraft.getTextureManager().getDynamicTextureLocation("mistly_music_cover", new DynamicTexture(image));
			}
		} catch (IOException | RuntimeException e) {
			// no cover: the module shows a note instead
		}
	}

	private static String text(final JsonObject json, final String key) {
		return json.has(key) && !json.get(key).isJsonNull() ? json.get(key).getAsString() : "";
	}

	private static long number(final JsonObject json, final String key) {
		return json.has(key) && json.get(key).isJsonPrimitive() ? json.get(key).getAsLong() : 0;
	}

	// ── server flag ──

	private static void server(final Minecraft minecraft) {
		BufferedImage loaded = flagImage;
		if (loaded != null) {
			flagImage = null;
			flagWidth = loaded.getWidth();
			flagHeight = loaded.getHeight();
			flag = minecraft.getTextureManager().getDynamicTextureLocation("mistly_server_flag", new DynamicTexture(loaded));
		}
		NetHandlerPlayClient current = minecraft.getNetHandler();
		if (!flagWanted()) {
			// looked for again once turned on
			if (flag != null) {
				minecraft.getTextureManager().deleteTexture(flag);
				flag = null;
			}
			connection = null;
			return;
		}
		if (current == connection) {
			return;
		}
		connection = current;
		if (flag != null) {
			minecraft.getTextureManager().deleteTexture(flag);
			flag = null;
		}
		if (current == null || minecraft.isIntegratedServerRunning()) {
			return;
		}
		SocketAddress remote = current.getNetworkManager().getRemoteAddress();
		if (!(remote instanceof InetSocketAddress) || ((InetSocketAddress)remote).getAddress() == null) {
			return;
		}
		final InetAddress ip = ((InetSocketAddress)remote).getAddress();
		if (ip.isLoopbackAddress() || ip.isSiteLocalAddress() || ip.isLinkLocalAddress() || ip.isAnyLocalAddress()) {
			return;
		}
		final NetHandlerPlayClient asked = current;
		Thread thread = new Thread(new Runnable() {
			@Override
			public void run() {
				try {
					String body = new String(get("https://ipwho.is/" + ip.getHostAddress() + "?fields=success,country_code,connection"), StandardCharsets.UTF_8);
					com.google.gson.JsonObject json = new JsonParser().parse(body).getAsJsonObject();
					if (!json.has("success") || !json.get("success").getAsBoolean() || !json.has("country_code")) {
						return;
					}
					// behind a DDoS protection the IP says where the protection is, not the server
					if (json.has("connection") && PROTECTION.matcher(json.get("connection").toString()).find()) {
						return;
					}
					String code = json.get("country_code").getAsString().toLowerCase(Locale.ROOT);
					if (!code.matches("[a-z]{2}")) {
						return;
					}
					byte[] png = get("https://flagcdn.com/w40/" + code + ".png");
					BufferedImage image = pngFits(png, 256) ? ImageIO.read(new ByteArrayInputStream(png)) : null;
					// still on that server
					if (image != null && connection == asked) {
						flagImage = image;
					}
				} catch (IOException | RuntimeException e) {
					// no flag: the address alone
				}
			}
		}, "Mistly server flag");
		thread.setDaemon(true);
		thread.start();
	}

	/** Networks that stand in front of servers against attacks: their IPs say where they are, not where the server is. */
	private static final java.util.regex.Pattern PROTECTION = java.util.regex.Pattern.compile(
		"(?i)cloudflare|tcpshield|ziax|path network|neoprotect|cosmic ?guard|infinity ?filter|ddos-guard|stormwall|voxility|x4b|gsl networks|papyrus");

	/** The Server module shows a flag: on, its flag setting too. */
	private static boolean flagWanted() {
		for (online.mistylauncher.legacy.hud.HudModule module : online.mistylauncher.legacy.hud.Hud.modules()) {
			if ("server".equals(module.id())) {
				return module.state().enabled && module.setting(online.mistylauncher.legacy.hud.modules.ServerModule.FLAG);
			}
		}
		return false;
	}

	private static byte[] get(final String url) throws IOException {
		HttpURLConnection http = (HttpURLConnection)new URL(url).openConnection();
		try {
			http.setConnectTimeout(8000);
			http.setReadTimeout(10000);
			http.setRequestProperty("User-Agent", "Mistly-Client");
			if (http.getResponseCode() != 200) {
				throw new IOException("HTTP " + http.getResponseCode());
			}
			InputStream in = http.getInputStream();
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			try {
				byte[] buffer = new byte[4096];
				int n;
				while ((n = in.read(buffer)) > 0) {
					if (out.size() + n > 64 * 1024) {
						throw new IOException("Answer too large");
					}
					out.write(buffer, 0, n);
				}
			} finally {
				in.close();
			}
			return out.toByteArray();
		} finally {
			http.disconnect();
		}
	}

	/** Whether {@code data} is a PNG of at most {@code max} × {@code max} pixels, read from its header without decoding it. */
	private static boolean pngFits(final byte[] data, final int max) {
		if (data == null || data.length < 24 || (data[0] & 0xFF) != 0x89 || data[1] != 'P' || data[2] != 'N' || data[3] != 'G'
			|| data[12] != 'I' || data[13] != 'H' || data[14] != 'D' || data[15] != 'R') {
			return false;
		}
		long width = (data[16] & 0xFFL) << 24 | (data[17] & 0xFFL) << 16 | (data[18] & 0xFFL) << 8 | data[19] & 0xFFL;
		long height = (data[20] & 0xFFL) << 24 | (data[21] & 0xFFL) << 16 | (data[22] & 0xFFL) << 8 | data[23] & 0xFFL;
		return width > 0 && height > 0 && width <= max && height <= max;
	}
}
