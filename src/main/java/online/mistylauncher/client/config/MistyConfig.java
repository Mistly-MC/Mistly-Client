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

package online.mistylauncher.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.settings.SharedSettings;
import online.mistylauncher.client.view.Look;
import org.jspecify.annotations.Nullable;

/** Settings of the mod, kept in {@code misty-client.json}: the same in every version and modpack (see SharedSettings). */
public final class MistyConfig {
	private static final Gson GSON = new GsonBuilder().serializeNulls().create();

	/** Misty main menu instead of the Minecraft one. */
	public boolean customMenu = true;
	/** The Mistly menu laid out as the game's own, over the night landscape. */
	@com.google.gson.annotations.SerializedName("classicMainMenu")
	public boolean classicMenu = true;
	/** The screens of Mistly move; off: everything is at once where it goes. */
	public boolean animations = true;
	/** Their size: 0 small, 1 the usual, 2 large. */
	public int interfaceSize = 1;
	/** The modules are in a panel on a side of the screen, next to the game, not on the grid (see SideView). */
	public boolean sideMenu = false;
	/** The colour behind what is on (see Look). */
	public int interfaceColor = 0;
	/** Their corners are square, not round. */
	public boolean squareCorners = false;
	/** The opacity of the panel of the modules over the game, in hundredths. */
	public int panelOpacity = 90;
	/** The keys that were on R, B, Y and N by default went to ones that no other mod uses (see KeyBinds): once only. */
	public boolean keysMoved = false;
	/** The multiplayer screen's servers in up to three columns (see ServerGrid). */
	public boolean serverColumns = false;
	/** On the servers that give no skin (offline mode): each player in the skin of the account of their name (see OfflineSkins). */
	public boolean offlineSkins = true;
	/** The server you play on is shown to your Mistly friends (with a join button) and to the Mistly players of the same server. */
	public boolean shareServer = true;
	/** The Mistly players of the same server are listed in the pause menu. */
	public boolean nearbyList = true;
	/** You are listed in the pause menu of the Mistly players of the same server. */
	public boolean appearNearby = true;
	/** HUD modules shown in game. */
	public boolean hud = true;
	/** The grid of the editor of the HUD: it pulls the modules one moves, and so do the others and the edges. */
	public boolean hudMagnet = true;
	/**
	 * Misty network: other Misty players see your badge and cosmetics, and you see theirs.
	 * Off: nothing is sent and nothing is fetched.
	 */
	public boolean network = true;
	/** A toast when a Mistly friend comes online (in game or in the launcher). */
	public boolean friendOnline = true;
	/** A toast when a Mistly friend writes to you, or a player asks to be your friend. */
	public boolean friendMessages = true;
	/** Misty capes and elytra are drawn (yours and the other players'). */
	public boolean cosmetics = true;
	/** Old: the bunny ears, kept here before the launcher knew them (now the hat of the outfit, see Extras). */
	public boolean bunny = false;
	/**
	 * The mist wings and their colour, the Minime, its shoulder and skin: part of the outfit shared with
	 * the launcher and the Misty site (see LauncherLink).
	 */
	public boolean wings = false;
	public String wingsTint = "misty";
	/** Which wings are worn when {@link #wings} is on: the id of the mist, demon or angel wings. */
	public String wingsId = "mist_wings";
	public boolean minime = false;
	public boolean minimeRight = false;
	/** The Minime in the skin of this player (a Minecraft name); empty: your own skin. */
	public String minimeSkin = "";
	/** Zoom while the zoom key (C) is held. */
	public boolean zoom = true;
	/** How much the zoom magnifies (1.5 to 10), changed with the mouse wheel while zooming. */
	public float zoomLevel = 4.0F;
	/** The zoom glides in and out instead of jumping. */
	public boolean zoomSmooth = true;
	/** The mouse wheel changes the zoom while the key is held. */
	public boolean zoomScroll = true;
	/** The wheel's change only lasts while the key is held: the next zoom starts from zoomLevel again. */
	public boolean zoomReset = true;
	/** The Misty cloud in front of the Misty players' name above their head. */
	public boolean nametagBadge = true;
	/** Your own name above your head in third person (F5). */
	public boolean ownNametag = false;
	/** Leaving a server or a world from the pause menu asks first: a click there by mistake does nothing. */
	public boolean confirmLeave = false;
	/** The waypoints of the world one is in (see {@code Marks}), shown in it and on the mini-map. */
	public boolean waypoints = false;
	/** With a light that goes down to each one. */
	public boolean waypointBeam = true;
	/** The further a waypoint is, the smaller it is shown. */
	public boolean waypointShrink = true;
	/** One where the player last died. */
	public boolean waypointDeath = true;
	/** Fullbright: everything lit, even caves and nights. */
	public boolean fullbright = false;
	/** Motion blur: what moves on the screen leaves a short trail (see MotionBlur). */
	public boolean motionBlur = false;
	/** How long the trail is: 1 (short) to 9 (long). */
	public int motionBlurStrength = 5;
	/** Particle multiplier: the hit particles (crit, sharpness) are spawned several times. */
	public boolean particles = false;
	/** How many times, in percent: 100 (the game's) to 1000 (×10). */
	public int particleMultiplier = 200;
	/** Shulker preview: Shift over a shulker box shows what it holds as a picture. */
	public boolean shulkerPreview = true;
	/** The sidebar of the servers (the leaderboard on the right of the screen) is not drawn. */
	public boolean hideScoreboard = false;
	/** Network Bars: the connection bars of the player and server lists in colours (see NetworkBars). */
	public boolean networkBars = false;
	/** Low fire: the flames over the screen when burning are drawn lower. */
	public boolean lowFire = false;
	/** Low shield: the shield in hand is held lower in first person. */
	public boolean lowShield = false;
	/** Short swords: swords in hand are drawn smaller in first person. */
	public boolean shortSword = false;
	/** The players and mobs that are hit shine in another colour than red: a palette colour or the custom one after it, and how strong (0 to 100 %, the game's red is at 30). */
	public boolean hitColor = false;
	public int hitColorPick = 1;
	public int hitColorCustom = 0xFF3355;
	public int hitColorStrength = 50;
	/** The shake of the view when you are hit, less strong: what is left of it (0 to 100 %). */
	public boolean damageShake = false;
	public int damageShakeStrength = 0;
	/** The item in your hand does not go down after each hit, as in 1.7. */
	public boolean oldAnimations = false;
	/** An end crystal you hit disappears on your screen at once (see CrystalOptimizer). */
	public boolean crystalOptimizer = false;
	/** Color of the hitboxes: an index in Palette.COLORS (0: white, the game's). */
	public int hitboxColor = 0;
	/** Enchantment colour: the glint of enchanted items and armor recoloured. */
	public boolean glint = false;
	/** ... in this colour: an index in Palette.COLORS, or Palette.COLORS.length for glintCustom. */
	public int glintColor = 7;
	/** ... the custom colour (RGB), picked with the red, green and blue sliders. */
	public int glintCustom = 0x8F4DFF;
	/** Auto GG: "gg" in the chat at the end of each CubeCraft game (not FFA nor Parkour). */
	public boolean autoGG = false;
	/** What Auto GG says: one message, or several with "|" between them (one at random). */
	public String autoGGMessage = "gg";
	/** TNT countdown: the seconds before a lit TNT explodes, over it. */
	public boolean tntCountdown = true;
	/** Pillars of Fortune (CubeCraft, 1.21.11 and later): the time left before the next item, over the health. */
	public boolean pillarsTimer = true;
	/** Kill sound: a ting when a player you hit dies. */
	public boolean killSound = false;
	/** Behind its gear: the ting for the players you kill, and for the mobs. */
	public boolean killSoundPlayers = true;
	public boolean killSoundMobs = false;
	/** The kill sound, typed: a game sound's identifier (entity.zombie.death) or an .ogg of config/mistly-sounds; empty: the ting (see KillSounds). */
	public String killSoundChoice = "";
	/** Chunk viewer colours: the chunk's border and the grid inside (indexes in Palette.COLORS). */
	public int chunkBorderColor = 5;
	public int chunkGridColor = 3;
	/** Dropped items lie flat on the ground, still (items "with physics"). */
	public boolean itemPhysics = false;
	/** Dropped items are flat pictures turned to you (2D items); turns the physics off. */
	public boolean items2D = false;
	/** Clips, like Medal: the game recorded all the time, the clip key saves the last seconds (see Clips). */
	public boolean clips = false;
	/** Behind its gear: how long a clip is (10 to 120 s), its height in lines (720, 1080, 0: the window's) and its frames a second (30, 60). */
	public int clipSeconds = 30;
	public int clipQuality = 1080;
	public int clipFps = 30;
	/** What the clips hear: "game" (only Minecraft, default), "all" (the whole PC) or "off" (see ClipAudio). */
	public String clipAudio = "game";
	/** Custom crosshair, like Valorant's: it replaces the game's (see Crosshair). */
	public boolean crosshair = false;
	/** ... its colour, outlines, centre dot and lines (null: Mistly's default). */
	public online.mistylauncher.client.features.Crosshair.@Nullable Style crosshairStyle = online.mistylauncher.client.features.Crosshair.Style.mistly();
	/** State of each HUD module, by module id. */
	public Map<String, Module> modules = new LinkedHashMap<>();

	/** Where a HUD module sits: a corner, side or centre of the screen plus an offset in GUI pixels. */
	public static final class Module {
		public boolean enabled;
		/** 0..8: column (left, centre, right) + 3 × row (top, middle, bottom). */
		public int anchor;
		public int x;
		public int y;
		public float scale = 1.0F;
		/** The module's own settings (its gear in the settings screen), by key; missing: its default. */
		public Map<String, Boolean> options = new LinkedHashMap<>();

		public Module() {
		}

		public boolean option(final String key, final boolean byDefault) {
			Boolean value = this.options == null ? null : this.options.get(key);
			return value == null ? byDefault : value;
		}

		public void setOption(final String key, final boolean value) {
			if (this.options == null) {
				this.options = new LinkedHashMap<>();
			}
			this.options.put(key, value);
		}

		public Module(final boolean enabled, final int anchor, final int x, final int y) {
			this.enabled = enabled;
			this.anchor = anchor;
			this.x = x;
			this.y = y;
		}

		/** The module's number settings (a colour's index…), by key; missing: its default. */
		public Map<String, Integer> values = new LinkedHashMap<>();

		public int value(final String key, final int byDefault) {
			Integer value = this.values == null ? null : this.values.get(key);
			return value == null ? byDefault : value;
		}

		public void setValue(final String key, final int value) {
			if (this.values == null) {
				this.values = new LinkedHashMap<>();
			}
			this.values.put(key, value);
		}

		/** As at first, but still on or off. */
		public void reset(final Module first) {
			Module copy = first.copy();
			this.anchor = copy.anchor;
			this.x = copy.x;
			this.y = copy.y;
			this.scale = copy.scale;
			this.options = copy.options;
			this.values = copy.values;
		}

		public Module copy() {
			Module copy = new Module(this.enabled, this.anchor, this.x, this.y);
			copy.scale = this.scale;
			copy.options = this.options == null ? new LinkedHashMap<>() : new LinkedHashMap<>(this.options);
			copy.values = this.values == null ? new LinkedHashMap<>() : new LinkedHashMap<>(this.values);
			return copy;
		}
	}

	/** Puts the look of the screens in use. */
	public void look() {
		Look.set(this.animations, this.interfaceSize, this.interfaceColor, this.panelOpacity, this.squareCorners);
	}

	/** What is not in a preset: the look of the screens stays, and the keys are not moved again. */
	public void keep(final MistyConfig now) {
		this.animations = now.animations;
		this.interfaceSize = now.interfaceSize;
		this.sideMenu = now.sideMenu;
		this.interfaceColor = now.interfaceColor;
		this.squareCorners = now.squareCorners;
		this.panelOpacity = now.panelOpacity;
		this.keysMoved = now.keysMoved;
	}

	static java.io.File folder() {
		return online.mistylauncher.client.compat.Platform.configDir().toFile();
	}

	public static MistyConfig load() {
		MistyConfig config = of(SharedSettings.load(folder()));
		config = config != null ? config : new MistyConfig();
		SharedSettings.loaded(config.tree());
		return config;
	}

	/** The settings kept in {@code file} (a preset), null when missing or unreadable. */
	public static @Nullable MistyConfig read(final Path file) {
		return of(SharedSettings.read(file.toFile()));
	}

	private static @Nullable MistyConfig of(final @Nullable JsonObject settings) {
		if (settings != null) {
			try {
				MistyConfig config = GSON.fromJson(settings, MistyConfig.class);
				if (config != null) {
					if (config.modules == null) {
						config.modules = new LinkedHashMap<>();
					}
					config.modules.values().removeIf(module -> module == null);
					return config;
				}
			} catch (RuntimeException e) {
				MistyClient.LOG.warn("Unreadable settings", e);
			}
		}
		return null;
	}

	private JsonObject tree() {
		return GSON.toJsonTree(this).getAsJsonObject();
	}

	/** Keeps them, for every version and modpack (see SharedSettings). */
	public void save() {
		SharedSettings.save(folder(), this.tree());
	}

	/** Writes these settings in {@code file} (a preset). */
	public void write(final Path file) {
		try {
			SharedSettings.savePreset(folder(), file.toFile(), this.tree());
		} catch (IOException | RuntimeException e) {
			MistyClient.LOG.warn("Settings not saved in {}", file.getFileName(), e);
		}
	}
}
