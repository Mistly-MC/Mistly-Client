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

package online.mistylauncher.legacy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import online.mistylauncher.client.settings.SharedSettings;
import online.mistylauncher.client.view.Look;

/** The settings, kept in {@code config/misty-client.json} of the game folder. */
public final class Config {
	private static final Gson GSON = new GsonBuilder().serializeNulls().create();
	private static Config current = new Config();

	/** Zoom while the zoom key (C) is held. */
	public boolean zoom = true;
	/** How much the zoom magnifies (×1.5 to ×10). */
	public float zoomLevel = 4.0F;
	/** The zoom glides in and out. */
	public boolean zoomSmooth = true;
	/** The wheel changes the zoom while it is held. */
	public boolean zoomScroll = true;
	/** Each zoom starts again from the level of the settings (the wheel's change is not kept). */
	public boolean zoomReset = true;
	/** Full brightness, in caves and at night. */
	public boolean fullbright = false;
	/** The Mistly cosmetics shown (yours and the other Mistly players'). */
	public boolean cape = true;
	/** Your OptiFine cape, over the one of your Minecraft account. */
	public boolean optifineCape = true;
	/**
	 * The cosmetics only Mistly Client has for now (see features.Extras): the bunny ears, the mist
	 * wings and their colour, the Minime and the shoulder it sits on.
	 */
	public boolean bunny = false;
	public boolean wings = false;
	public String wingsTint = "misty";
	/** Which wings are worn when {@link #wings} is on: the id of the mist, demon or angel wings. */
	public String wingsId = "mist_wings";
	public boolean minime = false;
	public boolean minimeRight = false;
	/** The Minime in this player's skin (empty: yours). */
	public String minimeSkin = "";
	/** The Mistly main menu in place of the game's. */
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
	/** The keys that were on R and B by default went to ones that no other mod uses (see KeyBinds): once only. */
	public boolean keysMoved = false;
	/** The keyboard the game's keys were last laid out for (see KeyPlaces); null: a QWERTY one, the game's own. */
	public int[] keyPlaces;
	/** The multiplayer screen's servers in up to three columns (see ServerGrid). */
	public boolean serverColumns = false;
	/** The server you play on is shown to your Mistly friends (with a join button) and to the Mistly players of the same server. */
	public boolean shareServer = true;
	/** The Mistly players of the same server are listed in the pause menu. */
	public boolean nearbyList = true;
	/** You are listed in the pause menu of the Mistly players of the same server. */
	public boolean appearNearby = true;
	/** Shift over a shulker box: a picture of what it holds. */
	public boolean shulkerPreview = true;
	/** The HUD modules in game. */
	public boolean hud = true;
	/** The grid of the editor of the HUD: it pulls the modules one moves, and so do the others and the edges. */
	public boolean hudMagnet = true;
	/** The launcher equipped the early player cape once: it can be worn from the wardrobe. */
	public boolean earlyCape;
	/** The Mistly network: the other Mistly players see you, and you see them (their cosmetics, their badge). */
	public boolean network = true;
	/** A notification when a Mistly friend comes online. */
	public boolean friendOnline = true;
	/** A notification when a Mistly friend writes to you or asks to be your friend. */
	public boolean friendMessages = true;
	/** The Mistly cloud before the Mistly players' names above their head. */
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
	/** Motion blur, and its strength (1 to 9). */
	public boolean motionBlur = false;
	public int motionBlurStrength = 5;
	/** More hit particles (critical hits and sharpness), and how many (100 % to 1000 %). */
	public boolean particles = false;
	public int particleMultiplier = 200;
	/** The server's leaderboard (sidebar) hidden. */
	public boolean hideScoreboard = false;
	/** Network Bars: the connection bars of the player and server lists in colours (see NetworkBars). */
	public boolean networkBars = false;
	/** Low fire: the flames over the screen when burning cover less of it. */
	public boolean lowFire = false;
	/** Short swords: swords drawn smaller in hand. */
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
	/** An end crystal you hit disappears at once on your screen (see CrystalOptimizer). */
	public boolean crystalOptimizer = false;
	/** Low shield: the shield held lower in first person, so it hides less. */
	public boolean lowShield = false;
	/** Entity hitboxes always shown, and their colour (index of the palette). */
	public boolean hitboxes = false;
	public int hitboxColor = 0;
	/** Enchantment glint in another colour: a palette colour, or the custom one after the palette. */
	public boolean glint = false;
	public int glintColor = 7;
	public int glintCustom = 0x8F4DFF;
	/** "gg" in the chat at the end of each CubeCraft game. */
	public boolean autoGG = false;
	/** What Auto GG says: one message, or several with "|" between them (one at random). */
	public String autoGGMessage = "gg";
	/** The seconds left over lit TNT. */
	public boolean tntCountdown = true;
	/** A "ting" when something you hit dies. */
	public boolean killSound = false;
	/** Behind its gear: the ting for the players you kill, and for the mobs. */
	public boolean killSoundPlayers = true;
	public boolean killSoundMobs = false;
	/** The kill sound, typed: a game sound's identifier (entity.zombie.death) or an .ogg of config/mistly-sounds; empty: the ting (see KillSounds). */
	public String killSoundChoice = "";
	/** Chunk borders always shown, and their colours (border, grid). */
	public boolean chunkViewer = false;
	public int chunkBorderColor = 5;
	public int chunkGridColor = 3;
	/** Dropped items lying flat on the ground, or drawn in 2D facing you (one or the other). */
	public boolean itemPhysics = false;
	public boolean items2D = false;
	/** Each HUD module: on or off, where, how big, and its own options. */
	public Map<String, Module> modules = new LinkedHashMap<String, Module>();

	public static final class Module {
		public boolean enabled;
		/** 0..8: column (left, centre, right) + 3 × row (top, middle, bottom). */
		public int anchor;
		public int x;
		public int y;
		public float scale = 1.0F;
		/** Counters (potions): the next kinds go to the right of the first one, else to its left. */
		public boolean right;
		/** Counters (potions): "Potions : 5" instead of the slots. */
		public boolean text;
		/** The module's other settings (behind its gear), by key. */
		public Map<String, Boolean> options = new LinkedHashMap<String, Boolean>();
		/** The module's numbers behind its gear (a colour…), by key. */
		public Map<String, Integer> values = new LinkedHashMap<String, Integer>();

		public Module() {
		}

		public Module(final boolean enabled, final int anchor, final int x, final int y) {
			this.enabled = enabled;
			this.anchor = anchor;
			this.x = x;
			this.y = y;
		}

		/** One of the module's settings, {@code byDefault} when never changed. */
		public boolean option(final String key, final boolean byDefault) {
			if ("text".equals(key)) {
				return this.text;
			}
			if ("right".equals(key)) {
				return this.right;
			}
			Boolean value = this.options == null ? null : this.options.get(key);
			return value == null ? byDefault : value;
		}

		public void setOption(final String key, final boolean value) {
			if ("text".equals(key)) {
				this.text = value;
			} else if ("right".equals(key)) {
				this.right = value;
			} else {
				if (this.options == null) {
					this.options = new LinkedHashMap<String, Boolean>();
				}
				this.options.put(key, value);
			}
		}

		public int value(final String key, final int byDefault) {
			Integer value = this.values == null ? null : this.values.get(key);
			return value == null ? byDefault : value;
		}

		public void setValue(final String key, final int value) {
			if (this.values == null) {
				this.values = new LinkedHashMap<String, Integer>();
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
			this.right = copy.right;
			this.text = copy.text;
		}

		public Module copy() {
			Module copy = new Module(this.enabled, this.anchor, this.x, this.y);
			copy.scale = this.scale;
			copy.right = this.right;
			copy.text = this.text;
			copy.options = new LinkedHashMap<String, Boolean>(this.options == null ? new LinkedHashMap<String, Boolean>() : this.options);
			copy.values = new LinkedHashMap<String, Integer>(this.values == null ? new LinkedHashMap<String, Integer>() : this.values);
			return copy;
		}
	}

	/** Puts the look of the screens in use. */
	public void look() {
		Look.set(this.animations, this.interfaceSize, this.interfaceColor, 100, this.squareCorners);
	}

	/** What is not in a preset: the look of the screens stays, and the keys are not moved again. */
	public void keep(final Config now) {
		this.animations = now.animations;
		this.interfaceSize = now.interfaceSize;
		this.sideMenu = now.sideMenu;
		this.interfaceColor = now.interfaceColor;
		this.squareCorners = now.squareCorners;
		this.keysMoved = now.keysMoved;
		this.keyPlaces = now.keyPlaces;
	}

	public static Config get() {
		return current;
	}

	/** Puts other settings in use (a preset loaded). */
	public static void use(final Config config) {
		config.keep(current);
		current = config;
		save();
	}

	static File folder() {
		return new File(Minecraft.getMinecraft().gameDir, "config");
	}

	public static void load() {
		Config read = of(SharedSettings.load(folder()));
		if (read != null) {
			current = read;
		}
		SharedSettings.loaded(current.tree());
		current.look();
	}

	/** Settings read from a file, null when it is missing or damaged. */
	public static Config read(final File file) {
		return of(SharedSettings.read(file));
	}

	private static Config of(final JsonObject settings) {
		if (settings == null) {
			return null;
		}
		try {
			Config read = GSON.fromJson(settings, Config.class);
			if (read != null && read.modules == null) {
				read.modules = new LinkedHashMap<String, Module>();
			}
			// the mini-map is bigger than it was: from where it was at first to where it is now
			Module map = read == null ? null : read.modules.get("minimap");
			if (map != null && map.anchor == 2 && map.x == -4 && map.y == 70) {
				map.x = -8;
				map.y = 8;
			}
			return read;
		} catch (RuntimeException e) {
			// a damaged file: the defaults, written again at the next save
			System.err.println("[Mistly Client] settings unreadable, defaults used: " + e);
			return null;
		}
	}

	private JsonObject tree() {
		return GSON.toJsonTree(this).getAsJsonObject();
	}

	/** Keeps them, for every version and modpack (see SharedSettings). */
	public static void save() {
		SharedSettings.save(folder(), current.tree());
	}

	/** Writes these settings in {@code file} (a preset). */
	public void write(final File file) {
		try {
			SharedSettings.savePreset(folder(), file, this.tree());
		} catch (IOException | RuntimeException e) {
			System.err.println("[Mistly Client] settings not saved: " + e);
		}
	}
}
