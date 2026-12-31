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

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.net.Limits;
import online.mistylauncher.client.net.MistyNetwork;
import org.jspecify.annotations.Nullable;

/**
 * The way of a guest to a hosted world. The game believes it joins a server of this computer: this
 * small server, on 127.0.0.1 and for one connection, answers the server list itself (open, or the
 * host is away) and takes the rest to the relay.
 */
public final class WorldBridge {
	/** The game connects right after it asked for the address. */
	private static final int CALLED_WITHIN_MS = 30_000;
	private static final int SAID_WITHIN_MS = 10_000;
	private static final int HANDSHAKE_MAX = 4096;

	/** The pictures of the server list, in base64, by player. */
	private static final Map<String, String> HEADS = new ConcurrentHashMap<>();
	/** The cloud when nobody is there, and the one of a world that is open. */
	private static final @Nullable String[] CLOUDS = new String[2];

	private WorldBridge() {
	}

	/** Where the game must connect for this address; empty: it is not a hosted world. */
	public static Optional<InetSocketAddress> open(final String address) {
		String host = WorldAddress.host(address);
		if (host == null) {
			return Optional.empty();
		}
		try {
			ServerSocket door = new ServerSocket(0, 1, InetAddress.getLoopbackAddress());
			door.setSoTimeout(CALLED_WITHIN_MS);
			thread("Mistly world: " + host, () -> {
				try (door; Socket game = door.accept()) {
					door.close();
					game.setTcpNoDelay(true);
					serve(host, game);
				} catch (IOException | RuntimeException e) {
					MistyClient.LOG.debug("Mistly world of {}", host, e);
				}
			});
			return Optional.of(new InetSocketAddress(InetAddress.getLoopbackAddress(), door.getLocalPort()));
		} catch (IOException e) {
			MistyClient.LOG.warn("Mistly world: no way to {}", host, e);
			return Optional.empty();
		}
	}

	static void thread(final String name, final Runnable work) {
		Thread thread = new Thread(work, name);
		thread.setDaemon(true);
		thread.start();
	}

	private static void serve(final String host, final Socket game) throws IOException {
		game.setSoTimeout(SAID_WITHIN_MS);
		DataInputStream in = new DataInputStream(game.getInputStream());
		byte[] hello = packet(in);
		ByteBuffer read = ByteBuffer.wrap(hello);
		number(read);
		int protocol = number(read);
		// the address and its port
		int length = number(read);
		read.position(read.position() + length + 2);
		if (number(read) == 1) {
			status(host, protocol, in, game.getOutputStream());
			return;
		}
		String no = null;
		try {
			MistyNetwork.WorldTicket ticket = MistyNetwork.worldTicket(host);
			game.setSoTimeout(0);
			RelayLink.join(ticket.socket("/v1/join"), ticket.ticket(), game, framed(hello));
		} catch (MistyNetwork.WorldRefused e) {
			no = why(e.status);
		} catch (RelayLink.Refused e) {
			no = why(e.status);
		}
		if (no != null) {
			JsonObject text = new JsonObject();
			text.addProperty("text", no);
			// "login disconnect": the game shows it on its own screen
			send(game.getOutputStream(), 0, string(text.toString()));
		}
	}

	private static String why(final int status) {
		return text(switch (status) {
			case 401 -> "misty.world.signIn";
			case 404 -> "misty.world.closed";
			case 409 -> "misty.world.full";
			case 429 -> "misty.world.tooFast";
			default -> "misty.world.unreachable";
		});
	}

	// ── the server list ──

	private static void status(final String host, final int protocol, final DataInputStream in, final OutputStream out) throws IOException {
		packet(in);
		send(out, 0, string(said(host, protocol).toString()));
		// then its "ping": the same number goes back
		out.write(framed(packet(in)));
		out.flush();
	}

	private static JsonObject said(final String host, final int protocol) {
		String name = text("misty.world.away");
		String line = text("misty.world.away.line");
		String color = "gray";
		String picture = null;
		boolean open = false;
		int version = -1;
		int players = 0;
		int max = 0;
		try {
			MistyNetwork.WorldTicket ticket = MistyNetwork.worldTicket(host);
			HttpRequest request = HttpRequest.newBuilder(URI.create(ticket.relay() + "/v1/status")).timeout(RelayLink.TIMEOUT)
				.header("Authorization", "Bearer " + ticket.ticket()).GET().build();
			HttpResponse<String> answer = RelayLink.HTTP.send(request, Limits.text(16 * 1024));
			if (answer.statusCode() != 200) {
				throw new MistyNetwork.WorldRefused(answer.statusCode());
			}
			JsonObject world = JsonParser.parseString(Limits.body(answer)).getAsJsonObject();
			if (world.get("open").getAsBoolean()) {
				version = world.get("protocol").getAsInt();
				name = world.get("version").getAsString();
				players = world.get("players").getAsInt();
				max = world.get("max").getAsInt();
				line = version == protocol ? text("misty.world.open") : text("misty.world.version", name);
				color = version == protocol ? "green" : "red";
				picture = head(host);
				open = true;
			}
		} catch (MistyNetwork.WorldRefused e) {
			if (e.status != 404) {
				name = text("misty.world.off");
				line = why(e.status);
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		} catch (IOException | RuntimeException e) {
			MistyClient.LOG.debug("Mistly world of {}: no status", host, e);
			name = text("misty.world.off");
			line = why(0);
		}
		JsonObject status = new JsonObject();
		status.add("version", object("name", name, "protocol", version));
		status.add("players", object("max", max, "online", players));
		JsonObject title = object("text", "Mistly ", "color", "gray");
		com.google.gson.JsonArray lines = new com.google.gson.JsonArray();
		lines.add(object("text", text("misty.world.of", host) + "\n", "color", "white"));
		lines.add(object("text", line, "color", color));
		title.add("extra", lines);
		status.add("description", title);
		String icon = picture == null ? cloud(open) : picture;
		if (icon != null) {
			status.addProperty("favicon", "data:image/png;base64," + icon);
		}
		return status;
	}

	private static JsonObject object(final String key, final Object value, final String other, final Object with) {
		JsonObject object = new JsonObject();
		object.add(key, primitive(value));
		object.add(other, primitive(with));
		return object;
	}

	private static com.google.gson.JsonPrimitive primitive(final Object value) {
		return value instanceof Number number ? new com.google.gson.JsonPrimitive(number) : new com.google.gson.JsonPrimitive(value.toString());
	}

	private static String text(final String key, final Object... with) {
		return Component.translatable(key, with).getString();
	}

	/** The face of the host's skin; null when it cannot be read. */
	private static @Nullable String head(final String host) {
		String key = host.toLowerCase(Locale.ROOT);
		String known = HEADS.get(key);
		if (known != null) {
			return known;
		}
		try {
			HttpRequest request = HttpRequest.newBuilder(URI.create(MistyNetwork.site() + "/skin/" + key + ".png")).timeout(RelayLink.TIMEOUT).GET().build();
			HttpResponse<InputStream> answer = RelayLink.HTTP.send(request, HttpResponse.BodyHandlers.ofInputStream());
			byte[] png;
			try (InputStream body = answer.body()) {
				png = body.readNBytes(256 * 1024);
			}
			BufferedImage skin = answer.statusCode() == 200 ? ImageIO.read(new ByteArrayInputStream(png)) : null;
			if (skin == null || skin.getWidth() != 64 || skin.getHeight() < 32) {
				return null;
			}
			BufferedImage face = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
			for (int y = 0; y < 64; y++) {
				for (int x = 0; x < 64; x++) {
					int hat = skin.getRGB(40 + x / 8, 8 + y / 8);
					face.setRGB(x, y, hat >>> 24 > 127 ? hat | 0xFF000000 : skin.getRGB(8 + x / 8, 8 + y / 8) | 0xFF000000);
				}
			}
			String made = png(face);
			if (HEADS.size() > 100) {
				HEADS.clear();
			}
			HEADS.put(key, made);
			return made;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return null;
		} catch (IOException | RuntimeException e) {
			return null;
		}
	}

	/** The Mistly cloud, white on black; its light off when nobody is there. */
	private static @Nullable String cloud(final boolean open) {
		int which = open ? 1 : 0;
		String made = CLOUDS[which];
		if (made != null) {
			return made;
		}
		try (InputStream file = WorldBridge.class.getResourceAsStream("/assets/misty/icon.png")) {
			BufferedImage icon = file == null ? null : ImageIO.read(file);
			if (icon == null) {
				return null;
			}
			BufferedImage picture = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
			for (int y = 0; y < 64; y++) {
				for (int x = 0; x < 64; x++) {
					float white = white(icon, x, y);
					int grey = Math.round(19 + (open ? 231 : 94) * white);
					picture.setRGB(x, y, 0xFF000000 | grey << 16 | grey << 8 | Math.round(22 + (open ? 228 : 100) * white));
				}
			}
			made = png(picture);
			CLOUDS[which] = made;
			return made;
		} catch (IOException e) {
			return null;
		}
	}

	/** How much of this pixel of 64 is the white cloud of the icon. */
	private static float white(final BufferedImage icon, final int x, final int y) {
		int fromX = x * icon.getWidth() / 64;
		int fromY = y * icon.getHeight() / 64;
		int toX = Math.max(fromX + 1, (x + 1) * icon.getWidth() / 64);
		int toY = Math.max(fromY + 1, (y + 1) * icon.getHeight() / 64);
		float sum = 0.0F;
		for (int py = fromY; py < toY; py++) {
			for (int px = fromX; px < toX; px++) {
				int argb = icon.getRGB(px, py);
				int least = Math.min(argb >> 16 & 255, Math.min(argb >> 8 & 255, argb & 255));
				sum += Math.max(0.0F, Math.min(1.0F, (least - 215) / 30.0F)) * (argb >>> 24) / 255.0F;
			}
		}
		return sum / ((toX - fromX) * (toY - fromY));
	}

	private static String png(final BufferedImage image) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ImageIO.write(image, "png", out);
		return Base64.getEncoder().encodeToString(out.toByteArray());
	}

	// ── the few packets of the game said here; they are the same in every version ──

	/** A packet without its length. */
	private static byte[] packet(final DataInputStream in) throws IOException {
		int length = 0;
		for (int shift = 0; ; shift += 7) {
			int part = in.readUnsignedByte();
			length |= (part & 127) << shift;
			if ((part & 128) == 0) {
				break;
			}
			if (shift > 14) {
				throw new IOException("not a packet");
			}
		}
		if (length <= 0 || length > HANDSHAKE_MAX) {
			throw new IOException("not a packet");
		}
		byte[] packet = new byte[length];
		in.readFully(packet);
		return packet;
	}

	private static int number(final ByteBuffer from) {
		int number = 0;
		for (int shift = 0; shift < 35; shift += 7) {
			int part = from.get();
			number |= (part & 127) << shift;
			if ((part & 128) == 0) {
				break;
			}
		}
		return number;
	}

	private static byte[] number(final int number) {
		ByteArrayOutputStream out = new ByteArrayOutputStream(5);
		int left = number;
		while ((left & ~127) != 0) {
			out.write(left & 127 | 128);
			left >>>= 7;
		}
		out.write(left);
		return out.toByteArray();
	}

	private static byte[] string(final String text) {
		byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
		return join(number(bytes.length), bytes);
	}

	private static byte[] framed(final byte[] packet) {
		return join(number(packet.length), packet);
	}

	private static byte[] join(final byte[] a, final byte[] b) {
		return ByteBuffer.allocate(a.length + b.length).put(a).put(b).array();
	}

	private static void send(final OutputStream out, final int id, final byte[] body) throws IOException {
		out.write(framed(join(number(id), body)));
		out.flush();
	}
}
