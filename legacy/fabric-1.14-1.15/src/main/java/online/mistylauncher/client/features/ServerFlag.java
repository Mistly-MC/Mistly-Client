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

package online.mistylauncher.client.features;

import online.mistylauncher.client.compat.Versions;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import online.mistylauncher.client.MistyClient;
import org.jspecify.annotations.Nullable;

/**
 * The flag of the country the server is in, for the Server module. The server's IP (the one the
 * game is connected to) is located by ipwho.is, and its flag comes from flagcdn.com, once per
 * server joined. Nothing for local and private addresses, nor behind a DDoS protection (Cloudflare,
 * TCPShield, Ziax…): the IP is then the protection's, its country not the server's. Nothing either
 * while the module or its flag is off: the IP is not sent.
 */
public final class ServerFlag {
	public static final ResourceLocation TEXTURE = MistyClient.id("server_flag");
	/** The flag's size in the texture (flagcdn's 40 px wide flags are 40 × 30, some a bit taller). */
	private static int width;
	private static int height;

	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NORMAL).build();

	private static @Nullable ClientPacketListener connection;
	/** The country shown (ISO code, lower case), null while unknown. */
	private static volatile @Nullable String country;
	private static volatile boolean ready;

	private ServerFlag() {
	}

	/** Whether the flag of the current server is loaded in {@link #TEXTURE}. */
	public static boolean ready() {
		return ready;
	}

	public static int width() {
		return width;
	}

	public static int height() {
		return height;
	}

	/** Each client tick: a new server (or none) looks for its flag. */
	public static void tick(final Minecraft minecraft) {
		ClientPacketListener current = minecraft.getConnection();
		if (!wanted()) {
			// looked for again once turned on
			connection = null;
			ready = false;
			return;
		}
		if (current == connection) {
			return;
		}
		connection = current;
		ready = false;
		country = null;
		if (current == null || minecraft.isLocalServer()) {
			return;
		}
		SocketAddress remote = current.getConnection().getRemoteAddress();
		if (!(remote instanceof InetSocketAddress address) || address.getAddress() == null) {
			return;
		}
		var ip = address.getAddress();
		if (ip.isLoopbackAddress() || ip.isSiteLocalAddress() || ip.isLinkLocalAddress() || ip.isAnyLocalAddress()) {
			return;
		}
		load(minecraft, current, ip.getHostAddress());
	}

	/** The Server module shows a flag: on, its flag setting too. */
	private static boolean wanted() {
		for (online.mistylauncher.client.hud.HudModule module : online.mistylauncher.client.hud.HudManager.modules()) {
			if (module.id().equals("server")) {
				return module.state().enabled && module.setting(online.mistylauncher.client.hud.modules.ServerModule.FLAG);
			}
		}
		return false;
	}

	/** Networks that stand in front of servers against attacks: their IPs say where they are, not where the server is. */
	private static final java.util.regex.Pattern PROTECTION = java.util.regex.Pattern.compile(
		"(?i)cloudflare|tcpshield|ziax|path network|neoprotect|cosmic ?guard|infinity ?filter|ddos-guard|stormwall|voxility|x4b|gsl networks|papyrus");

	public static void load(final Minecraft minecraft, final @Nullable ClientPacketListener asked, final String ip) {
		get("https://ipwho.is/" + ip + "?fields=success,country_code,connection", online.mistylauncher.client.net.Limits.text(64 * 1024)).thenAccept(body -> {
			var json = new com.google.gson.JsonParser().parse(body).getAsJsonObject();
			if (!json.has("success") || !json.get("success").getAsBoolean() || !json.has("country_code")) {
				return;
			}
			var network = json.getAsJsonObject("connection");
			if (network != null && PROTECTION.matcher(network.toString()).find()) {
				return;
			}
			String code = json.get("country_code").getAsString().toLowerCase(Locale.ROOT);
			if (!code.matches("[a-z]{2}")) {
				return;
			}
			get("https://flagcdn.com/w40/" + code + ".png", online.mistylauncher.client.net.Limits.bytes(64 * 1024)).thenAccept(png ->
				minecraft.execute(() -> {
					// still on that server
					if (connection != asked) {
						return;
					}
					try {
						if (!online.mistylauncher.client.net.Limits.png(png, 256, 256)) {
							return;
						}
						NativeImage image = NativeImage.read(new java.io.ByteArrayInputStream(png));
						width = image.getWidth();
						height = image.getHeight();
						minecraft.getTextureManager().register(TEXTURE, Versions.texture("Mistly server flag", image));
						country = code;
						ready = true;
					} catch (Exception e) {
						MistyClient.LOG.debug("Server flag not readable", e);
					}
				}));
		});
	}

	private static <T> java.util.concurrent.CompletableFuture<T> get(final String url, final HttpResponse.BodyHandler<T> body) {
		HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10)).header("User-Agent", "Mistly-Client").GET().build();
		return HTTP.sendAsync(request, body).thenApply(response -> {
			if (response.statusCode() != 200 || response.body() == null) {
				throw new IllegalStateException("HTTP " + response.statusCode());
			}
			return response.body();
		});
	}
}
