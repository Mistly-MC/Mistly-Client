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
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import online.mistylauncher.client.compat.PlayerSkin;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.Pictures;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.draw.Pixels;
import org.jspecify.annotations.Nullable;

/**
 * The account's official capes (Minecon, Migrator, Vanilla…), chosen in the wardrobe.
 *
 * <p>Mojang answers 429 when a cape is changed too often, so a click only changes what you see:
 * the choice goes on the account later, once, when you join a server, open a world or quit the
 * game. Until then, and for the rest of the session (Mojang's copy of the skin is not asked
 * again), the cape you see on yourself is the chosen one. A Mistly cape worn stays on top, as
 * before. The list and the choice not yet sent are kept in {@code config/mistly-capes.json}
 * (never the token, which only goes to Mojang).
 */
public final class OfficialCapes {
	private static final String API = "https://api.minecraftservices.com/minecraft/profile";
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
	/** "No official cape": a choice of its own (the account then wears none). */
	public static final String NONE = "";

	/** An official cape of the account. */
	public record Cape(String id, String name, String url) {
	}

	private static volatile List<Cape> capes = List.of();
	/** The cape on the account at Mojang (NONE: none; null: not known yet). */
	private static volatile @Nullable String active;
	/** The cape chosen and not sent yet (null: nothing to send). */
	private static volatile @Nullable String chosen;
	/** The cape shown on yourself this session (null: what Mojang gives). */
	private static volatile @Nullable String shown;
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
	private static volatile @Nullable UUID owner;
	private static boolean wasConnecting;
	private static boolean wasInWorld;

	/** The textures of the capes, once downloaded (the game has them too: {@link #path}). */
	private static final Map<String, Pixels> PIXELS = new ConcurrentHashMap<>();

	private OfficialCapes() {
	}

	// ── what the wardrobe shows ──

	/** Another account plays: nothing of the last one's stays. */
	private static void forget() {
		capes = java.util.Collections.emptyList();
		active = null;
		chosen = null;
		shown = null;
		loading = false;
		failed = false;
		nextAsk = 0;
		choices++;
	}

	/** Asks Mojang for the account's capes, once a minute at most (the known list shows meanwhile). */
	public static void load() {
		Minecraft minecraft = Minecraft.getInstance();
		UUID self = minecraft.getUser().getGameProfile().getId();
		if (!self.equals(owner)) {
			owner = self;
			forget();
			read(self);
		}
		long now = System.currentTimeMillis();
		if (loading || now < nextAsk) {
			return;
		}
		nextAsk = now + FRESH_MS;
		loading = true;
		int before = choices;
		String token = minecraft.getUser().getAccessToken();
		HttpRequest request = HttpRequest.newBuilder(URI.create(API)).timeout(Duration.ofSeconds(10))
			.header("Authorization", "Bearer " + token).GET().build();
		HTTP.sendAsync(request, online.mistylauncher.client.net.Limits.text(256 * 1024)).thenAccept(response -> {
			if (!self.equals(owner)) {
				// the account was changed meanwhile
				return;
			}
			if (response.statusCode() != 200 || response.body() == null) {
				if (response.statusCode() == 429) {
					nextAsk = System.currentTimeMillis() + REFUSED_MS;
				}
				failed = capes.isEmpty();
				MistyClient.LOG.info("Official capes not listed: HTTP {}", response.statusCode());
				answered();
				return;
			}
			JsonObject json = new JsonParser().parse(response.body()).getAsJsonObject();
			List<Cape> found = new ArrayList<>();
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
			capes = List.copyOf(found);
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
			answered();
		}).exceptionally(e -> {
			if (!self.equals(owner)) {
				return null;
			}
			failed = capes.isEmpty();
			MistyClient.LOG.info("Official capes not listed", e);
			answered();
			return null;
		});
	}

	/** Mojang answered: an open wardrobe shows the list at once (its cards were laid out without it). */
	private static void answered() {
		loading = false;
		Minecraft minecraft = Minecraft.getInstance();
		minecraft.execute(() -> {
			if (Versions.screen() instanceof online.mistylauncher.client.ui.WardrobeScreen wardrobe) {
				wardrobe.capesChanged();
			}
		});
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
	public static @Nullable String worn() {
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

	/** Where the texture of a cape is, once downloaded (null before). */
	public static net.minecraft.resources.@Nullable ResourceLocation path(final String id) {
		return PIXELS.containsKey(id) ? MistyClient.id("textures/cape/official/" + id + ".png") : null;
	}

	/** The texture of a cape, once downloaded (null before). */
	public static @Nullable Pixels pixels(final String id) {
		return PIXELS.get(id);
	}

	/** Your own skin with the official cape chosen this session (the others' skins stay as they are). */
	public static PlayerSkin onSelf(final PlayerSkin skin) {
		String id = shown;
		if (id == null) {
			return skin;
		}
		if (id.equals(NONE)) {
			return withCape(skin, null);
		}
		return PIXELS.containsKey(id) ? withCape(skin, path(id)) : skin;
	}

	private static PlayerSkin withCape(final PlayerSkin skin, final net.minecraft.resources.@Nullable ResourceLocation cape) {
		return new PlayerSkin(skin.texture(), skin.textureUrl(), cape, skin.elytraTexture(), skin.model(), skin.secure());
	}

	/**
	 * Where a cape's picture is fetched: only from Mojang's texture server, as the URL comes from an
	 * answer or from a file of the config folder that anything could have written (null: elsewhere).
	 * Mojang gives http:// addresses; the picture is always fetched over https.
	 */
	private static @Nullable URI mojangTexture(final String url) {
		try {
			URI uri = URI.create(url);
			boolean web = "https".equals(uri.getScheme()) || "http".equals(uri.getScheme());
			if (!web || !"textures.minecraft.net".equals(uri.getHost()) || uri.getPort() != -1 || uri.getUserInfo() != null || uri.getRawPath() == null) {
				return null;
			}
			return URI.create("https://textures.minecraft.net" + uri.getRawPath());
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private static void textures() {
		for (Cape cape : capes) {
			if (PIXELS.containsKey(cape.id())) {
				continue;
			}
			URI texture = mojangTexture(cape.url());
			if (texture == null) {
				MistyClient.LOG.debug("Official cape {} not fetched: not a Mojang texture URL", cape.id());
				continue;
			}
			HttpRequest request = HttpRequest.newBuilder(texture).timeout(Duration.ofSeconds(10)).GET().build();
			HTTP.sendAsync(request, online.mistylauncher.client.net.Limits.bytes(1024 * 1024)).thenAccept(response -> {
				if (response.statusCode() != 200 || !online.mistylauncher.client.net.Limits.png(response.body(), 2048, 1024)) {
					return;
				}
				Minecraft.getInstance().execute(() -> {
					try {
						NativeImage image = NativeImage.read(new java.io.ByteArrayInputStream(response.body()));
						// the game has the image from here on
						Pixels pixels = Pictures.copy(image);
						Minecraft.getInstance().getTextureManager().register(MistyClient.id("textures/cape/official/" + cape.id() + ".png"), new DynamicTexture(image));
						PIXELS.put(cape.id(), pixels);
					} catch (Exception e) {
						MistyClient.LOG.debug("Official cape not readable", e);
					}
				});
			});
		}
	}

	// ── sending the choice to Mojang ──

	/** Each tick: a server joined or a world opened sends the choice. */
	public static void tick(final Minecraft minecraft) {
		boolean connecting = Versions.screen() instanceof ConnectScreen;
		boolean inWorld = minecraft.getSingleplayerServer() != null;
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
		String id = chosen;
		if (id == null || sending) {
			return;
		}
		sending = true;
		UUID self = owner;
		String token = Minecraft.getInstance().getUser().getAccessToken();
		HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(API + "/capes/active")).timeout(Duration.ofSeconds(wait ? 5 : 15))
			.header("Authorization", "Bearer " + token);
		HttpRequest request = id.equals(NONE) ? builder.DELETE().build()
			: builder.header("Content-Type", "application/json").PUT(HttpRequest.BodyPublishers.ofString("{\"capeId\":\"" + id + "\"}")).build();
		var future = HTTP.sendAsync(request, HttpResponse.BodyHandlers.discarding()).handle((response, error) -> {
			sending = false;
			if (response != null && response.statusCode() / 100 == 2) {
				if (self != null && self.equals(owner)) {
					choices++;
					active = id;
					if (id.equals(chosen)) {
						chosen = null;
					}
					write();
				}
				MistyClient.LOG.info("Official cape put on the account");
			} else {
				// 429 (too many changes) or no connection: kept, sent at the next occasion
				MistyClient.LOG.info("Official cape not sent yet: {}", response != null ? "HTTP " + response.statusCode() : String.valueOf(error));
			}
			return null;
		});
		if (wait) {
			try {
				future.get(6, java.util.concurrent.TimeUnit.SECONDS);
			} catch (Exception e) {
				// the choice stays kept: sent at the next launch
			}
		}
	}

	// ── what is kept between sessions ──

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("mistly-capes.json");
	}

	private static synchronized void write() {
		UUID self = owner;
		if (self == null) {
			return;
		}
		JsonObject json = new JsonObject();
		json.addProperty("account", self.toString());
		if (active != null) {
			json.addProperty("active", active);
		}
		if (chosen != null) {
			json.addProperty("chosen", chosen);
		}
		JsonArray list = new JsonArray();
		for (Cape cape : capes) {
			JsonObject entry = new JsonObject();
			entry.addProperty("id", cape.id());
			entry.addProperty("name", cape.name());
			entry.addProperty("url", cape.url());
			list.add(entry);
		}
		json.add("capes", list);
		try {
			Files.createDirectories(file().getParent());
			Files.writeString(file(), json.toString(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			MistyClient.LOG.warn("Official capes not kept", e);
		}
	}

	/** The kept list and choice of this account (another account's are left aside). */
	private static void read(final UUID self) {
		try {
			if (!Files.isRegularFile(file())) {
				return;
			}
			JsonObject json = new JsonParser().parse(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonObject();
			if (!self.toString().equals(json.get("account").getAsString())) {
				return;
			}
			List<Cape> found = new ArrayList<>();
			for (JsonElement element : json.getAsJsonArray("capes")) {
				JsonObject cape = element.getAsJsonObject();
				found.add(new Cape(cape.get("id").getAsString(), cape.get("name").getAsString(), cape.get("url").getAsString()));
			}
			capes = List.copyOf(found);
			active = json.has("active") ? json.get("active").getAsString() : null;
			chosen = json.has("chosen") ? json.get("chosen").getAsString() : null;
			shown = chosen;
			textures();
		} catch (Exception e) {
			MistyClient.LOG.debug("Official capes kept unreadable", e);
		}
	}

	/**
	 * At start: the list and the choice kept from last time are loaded, and Mojang is asked for the
	 * list right away, so the wardrobe has it the first time it opens.
	 */
	public static void start(final Minecraft minecraft) {
		load();
	}
}
