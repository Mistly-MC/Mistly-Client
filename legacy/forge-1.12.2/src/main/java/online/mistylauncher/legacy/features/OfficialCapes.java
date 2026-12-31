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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.GuiConnecting;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import online.mistylauncher.client.draw.Pixels;
import online.mistylauncher.legacy.achievements.Game;
import online.mistylauncher.legacy.compat.Pictures;

/**
 * The account's official capes (Minecon, Migrator, Vanilla…), chosen in the wardrobe.
 *
 * <p>Mojang answers 429 when a cape is changed too often, so a click only changes what you see:
 * the choice goes on the account later, once, when you join a server, open a world or quit the
 * game. Until then, and for the rest of the session, the cape you see on yourself is the chosen
 * one. A Mistly cape worn stays on top, as before. The list and the choice not yet sent are kept
 * in {@code config/mistly-capes.json} (never the token, which only goes to Mojang).
 */
public final class OfficialCapes {
	private static final String API = "https://api.minecraftservices.com/minecraft/profile";
	/** "No official cape": a choice of its own (the account then wears none). */
	public static final String NONE = "";

	/** An official cape of the account. */
	public static final class Cape {
		public final String id;
		public final String name;
		final String url;

		Cape(final String id, final String name, final String url) {
			this.id = id;
			this.name = name;
			this.url = url;
		}
	}

	private static volatile List<Cape> capes = Collections.emptyList();
	/** The cape on the account at Mojang (NONE: none; null: not known yet). */
	private static volatile String active;
	/** The cape chosen and not sent yet (null: nothing to send). */
	private static volatile String chosen;
	/** The cape shown on yourself this session (null: what Mojang gives). */
	private static volatile String shown;
	/** Mojang is not asked again before this (a new cape of the account shows when the wardrobe is opened again). */
	private static volatile long nextAsk;
	private static final long FRESH_MS = 60_000;
	/** After a refusal (429: too many requests), at least this long. */
	private static final long REFUSED_MS = 300_000;
	/** Changes with each choice made or sent: an answer asked for before it says nothing of the cape worn. */
	private static volatile int choices;
	/** Mojang has been asked and has not answered yet. */
	private static volatile boolean loading;
	private static volatile boolean failed;
	private static volatile boolean sending;
	private static String owner;
	private static boolean started;
	private static boolean wasConnecting;
	private static boolean wasInWorld;
	/** Set when Mojang answered: an open wardrobe lays its cards out again. */
	private static volatile boolean changed;

	/** The pictures of the capes, once uploaded as textures. */
	private static final Map<String, Pixels> PIXELS = new ConcurrentHashMap<String, Pixels>();
	/** What the game's thread does at its next tick (the textures are made there). */
	private static final Queue<Runnable> LATER = new ConcurrentLinkedQueue<Runnable>();

	private OfficialCapes() {
	}

	private static void async(final String name, final Runnable task) {
		Thread thread = new Thread(task, name);
		thread.setDaemon(true);
		thread.start();
	}

	// ── what the wardrobe shows ──

	/** Asks Mojang for the account's capes, once a minute at most (the known list shows meanwhile). */
	public static void load() {
		String self = Game.account();
		if (self == null) {
			return;
		}
		if (!self.equals(owner)) {
			owner = self;
			read(self);
		}
		long now = System.currentTimeMillis();
		if (loading || now < nextAsk) {
			return;
		}
		nextAsk = now + FRESH_MS;
		loading = true;
		final int before = choices;
		final String token = Minecraft.getMinecraft().getSession().getToken();
		async("Mistly official capes", new Runnable() {
			@Override
			public void run() {
				try {
					HttpURLConnection connection = (HttpURLConnection)new URL(API).openConnection();
					connection.setConnectTimeout(8_000);
					connection.setReadTimeout(10_000);
					connection.setRequestProperty("Authorization", "Bearer " + token);
					int status = connection.getResponseCode();
					if (status != 200) {
						if (status == 429) {
							nextAsk = System.currentTimeMillis() + REFUSED_MS;
						}
						failed = capes.isEmpty();
						Game.info("Official capes not listed: HTTP " + status);
						return;
					}
					byte[] body = read(connection.getInputStream(), 256 * 1024);
					JsonObject json = new JsonParser().parse(new String(body, StandardCharsets.UTF_8)).getAsJsonObject();
					List<Cape> found = new ArrayList<Cape>();
					String on = NONE;
					if (json.has("capes")) {
						for (JsonElement element : json.getAsJsonArray("capes")) {
							JsonObject cape = element.getAsJsonObject();
							String id = cape.get("id").getAsString().toLowerCase(Locale.ROOT);
							found.add(new Cape(id, cape.has("alias") ? cape.get("alias").getAsString() : "Cape", cape.get("url").getAsString()));
							if (cape.has("state") && "ACTIVE".equals(cape.get("state").getAsString())) {
								on = id;
							}
						}
					}
					capes = Collections.unmodifiableList(found);
					failed = false;
					if (before == choices) {
						String was = shown != null ? shown : active;
						active = on;
						if (on.equals(chosen)) {
							chosen = null;
						} else if (chosen == null && was != null && !on.equals(was)) {
							// changed elsewhere (the launcher, minecraft.net): the game keeps the skin of its start
							shown = on;
						}
					}
					write();
					textures();
				} catch (IOException | RuntimeException e) {
					failed = capes.isEmpty();
					Game.info("Official capes not listed: " + e);
				} finally {
					loading = false;
					changed = true;
				}
			}
		});
	}

	/** Whether the capes changed since the last call (an open wardrobe then lays its cards out again). */
	public static boolean changed() {
		boolean was = changed;
		changed = false;
		return was;
	}

	/** Whether the list is still asked for, with none kept to show meanwhile. */
	public static boolean loading() {
		return loading && capes.isEmpty();
	}

	public static List<Cape> capes() {
		return capes;
	}

	/** Whether Mojang could not be asked and nothing is kept: the wardrobe says so. */
	public static boolean failed() {
		return failed;
	}

	/** The official cape worn, as you see it now (NONE: none; null: not known). */
	public static String worn() {
		String pending = chosen;
		return pending != null ? pending : active;
	}

	/** Whether a choice waits to be sent to Mojang. */
	public static boolean pending() {
		return chosen != null;
	}

	/** Picks an official cape (NONE: none): seen at once, sent to Mojang later. */
	public static void choose(final String id) {
		choices++;
		shown = id;
		chosen = id.equals(active) ? null : id;
		write();
	}

	/** Where the texture of a cape is, once uploaded (null before). */
	public static ResourceLocation path(final String id) {
		return PIXELS.containsKey(id) ? new ResourceLocation("misty", "textures/cape/official/" + id + ".png") : null;
	}

	/** The picture of a cape, for the wardrobe's own of it (null before). */
	public static Pixels pixels(final String id) {
		return PIXELS.get(id);
	}

	/** Whether the cape seen on yourself is the one chosen this session (then {@link #onSelf()} gives it). */
	public static boolean decides() {
		String id = shown;
		return id != null && (id.equals(NONE) || PIXELS.containsKey(id));
	}

	/** The cape chosen this session, on yourself (null: none). */
	public static ResourceLocation onSelf() {
		String id = shown;
		return id == null || id.equals(NONE) ? null : path(id);
	}

	/** The official cape for the menus' preview: the one worn, once its texture is here (null: none). */
	public static ResourceLocation preview() {
		String id = worn();
		return id == null || id.equals(NONE) ? null : path(id);
	}

	/**
	 * Where a cape's picture is fetched: only from Mojang's texture server, as the URL comes from an
	 * answer or from a file of the config folder that anything could have written (null: elsewhere).
	 * Mojang gives http:// addresses; the picture is always fetched over https.
	 */
	private static URL mojangTexture(final String url) {
		try {
			URI uri = URI.create(url);
			boolean web = "https".equals(uri.getScheme()) || "http".equals(uri.getScheme());
			if (!web || !"textures.minecraft.net".equals(uri.getHost()) || uri.getPort() != -1 || uri.getUserInfo() != null || uri.getRawPath() == null) {
				return null;
			}
			return new URL("https://textures.minecraft.net" + uri.getRawPath());
		} catch (IllegalArgumentException | IOException e) {
			return null;
		}
	}

	private static void textures() {
		for (final Cape cape : capes) {
			if (PIXELS.containsKey(cape.id)) {
				continue;
			}
			URL texture = mojangTexture(cape.url);
			if (texture == null) {
				continue;
			}
			try {
				HttpURLConnection connection = (HttpURLConnection)texture.openConnection();
				connection.setConnectTimeout(8_000);
				connection.setReadTimeout(10_000);
				if (connection.getResponseCode() != 200) {
					continue;
				}
				byte[] png = read(connection.getInputStream(), 1024 * 1024);
				final BufferedImage image = png.length > 8 && png[1] == 'P' && png[2] == 'N' && png[3] == 'G' ? ImageIO.read(new ByteArrayInputStream(png)) : null;
				if (image == null || image.getWidth() > 2048 || image.getHeight() > 1024 || image.getWidth() < 64) {
					continue;
				}
				Pixels pixels = Pictures.copy(image);
				LATER.add(new Runnable() {
					@Override
					public void run() {
						Minecraft.getMinecraft().getTextureManager().loadTexture(new ResourceLocation("misty", "textures/cape/official/" + cape.id + ".png"), new DynamicTexture(image));
						PIXELS.put(cape.id, pixels);
					}
				});
			} catch (IOException | RuntimeException e) {
				// not shown; asked again next session
			}
		}
	}

	private static byte[] read(final InputStream in, final int max) throws IOException {
		try {
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] buffer = new byte[8192];
			int n;
			while ((n = in.read(buffer)) > 0) {
				out.write(buffer, 0, n);
				if (out.size() > max) {
					throw new IOException("too big");
				}
			}
			return out.toByteArray();
		} finally {
			in.close();
		}
	}

	// ── sending the choice to Mojang ──

	/** Each tick: the kept choice is read at start, the textures are made, a server joined or a world opened sends the choice. */
	public static void tick() {
		Minecraft minecraft = Minecraft.getMinecraft();
		if (!started) {
			started = true;
			load();
			// the game closes: the choice not sent yet goes now
			Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
				@Override
				public void run() {
					stop();
				}
			}, "Mistly official cape"));
		}
		Runnable task;
		while ((task = LATER.poll()) != null) {
			task.run();
		}
		boolean connecting = minecraft.currentScreen instanceof GuiConnecting;
		boolean inWorld = minecraft.getIntegratedServer() != null;
		if (connecting && !wasConnecting || inWorld && !wasInWorld) {
			send(false);
		}
		wasConnecting = connecting;
		wasInWorld = inWorld;
	}

	/** The game closes: the choice is sent now, waiting a few seconds at most. */
	public static void stop() {
		send(true);
	}

	private static void send(final boolean wait) {
		final String id = chosen;
		if (id == null || sending) {
			return;
		}
		sending = true;
		final String token = Minecraft.getMinecraft().getSession().getToken();
		final CountDownLatch done = new CountDownLatch(1);
		async("Mistly official cape", new Runnable() {
			@Override
			public void run() {
				try {
					HttpURLConnection connection = (HttpURLConnection)new URL(API + "/capes/active").openConnection();
					connection.setConnectTimeout(5_000);
					connection.setReadTimeout(wait ? 5_000 : 15_000);
					connection.setRequestProperty("Authorization", "Bearer " + token);
					if (id.equals(NONE)) {
						connection.setRequestMethod("DELETE");
					} else {
						connection.setRequestMethod("PUT");
						connection.setDoOutput(true);
						connection.setRequestProperty("Content-Type", "application/json");
						OutputStream out = connection.getOutputStream();
						try {
							out.write(("{\"capeId\":\"" + id + "\"}").getBytes(StandardCharsets.UTF_8));
						} finally {
							out.close();
						}
					}
					int status = connection.getResponseCode();
					if (status / 100 == 2) {
						choices++;
						active = id;
						if (id.equals(chosen)) {
							chosen = null;
						}
						write();
						Game.info("Official cape put on the account");
					} else {
						// 429 (too many changes): kept, sent at the next occasion
						Game.info("Official cape not sent yet: HTTP " + status);
					}
				} catch (IOException | RuntimeException e) {
					Game.info("Official cape not sent yet: " + e);
				} finally {
					sending = false;
					done.countDown();
				}
			}
		});
		if (wait) {
			try {
				done.await(6, TimeUnit.SECONDS);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
		}
	}

	// ── what is kept between sessions ──

	private static File file() {
		return new File(Game.configDir(), "mistly-capes.json");
	}

	private static synchronized void write() {
		String self = owner;
		if (self == null) {
			return;
		}
		JsonObject json = new JsonObject();
		json.addProperty("account", self);
		if (active != null) {
			json.addProperty("active", active);
		}
		if (chosen != null) {
			json.addProperty("chosen", chosen);
		}
		JsonArray list = new JsonArray();
		for (Cape cape : capes) {
			JsonObject entry = new JsonObject();
			entry.addProperty("id", cape.id);
			entry.addProperty("name", cape.name);
			entry.addProperty("url", cape.url);
			list.add(entry);
		}
		json.add("capes", list);
		try {
			File file = file();
			file.getParentFile().mkdirs();
			OutputStream out = new java.io.FileOutputStream(file);
			try {
				out.write(json.toString().getBytes(StandardCharsets.UTF_8));
			} finally {
				out.close();
			}
		} catch (IOException e) {
			Game.warn("Official capes not kept", e);
		}
	}

	/** The kept list and choice of this account (another account's are left aside). */
	private static void read(final String self) {
		try {
			File file = file();
			if (!file.isFile()) {
				return;
			}
			byte[] bytes = read(new java.io.FileInputStream(file), 256 * 1024);
			JsonObject json = new JsonParser().parse(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
			if (!self.equals(json.get("account").getAsString())) {
				return;
			}
			List<Cape> found = new ArrayList<Cape>();
			for (JsonElement element : json.getAsJsonArray("capes")) {
				JsonObject cape = element.getAsJsonObject();
				found.add(new Cape(cape.get("id").getAsString(), cape.get("name").getAsString(), cape.get("url").getAsString()));
			}
			capes = Collections.unmodifiableList(found);
			active = json.has("active") ? json.get("active").getAsString() : null;
			chosen = json.has("chosen") ? json.get("chosen").getAsString() : null;
			shown = chosen;
			async("Mistly official capes", new Runnable() {
				@Override
				public void run() {
					textures();
				}
			});
		} catch (IOException | RuntimeException e) {
			// unreadable: Mojang is asked anyway
		}
	}
}
