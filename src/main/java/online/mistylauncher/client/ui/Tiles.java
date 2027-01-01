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

package online.mistylauncher.client.ui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.config.Presets;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.features.ChunkViewer;
import online.mistylauncher.client.features.Clips;
import online.mistylauncher.client.features.Hitboxes;
import online.mistylauncher.client.features.MotionBlur;
import online.mistylauncher.client.hud.HudEditorScreen;
import online.mistylauncher.client.hud.HudManager;
import online.mistylauncher.client.hud.HudModule;
import online.mistylauncher.client.menu.MistyTitle;
import online.mistylauncher.client.net.MistyNetwork;
import online.mistylauncher.client.view.GridView;
import online.mistylauncher.client.view.Page;
import online.mistylauncher.client.view.Preview;
import online.mistylauncher.client.view.Tile;
import org.jspecify.annotations.Nullable;

/**
 * What is on the grid ({@link GridScreen}): a tile for each module, under its tab, then the presets
 * and the achievements. The settings are read again each time, never kept: loading a preset replaces
 * them all.
 */
final class Tiles {
	private final GridView view;
	private final GridScreen screen;
	/** The modules of the HUD that have no tile yet. */
	private final Map<String, HudModule> modules = new LinkedHashMap<>();
	private final int hud;
	private final int pvp;
	private final int visual;
	private final int network;

	private Tiles(final GridView view, final GridScreen screen) {
		this.view = view;
		this.screen = screen;
		view.clear(words(), screen::changed);
		view.tab(text("misty.settings.all"));
		this.hud = view.tab(text("misty.settings.hud"));
		this.pvp = view.tab(text("misty.settings.pvp"));
		this.visual = view.tab(text("misty.settings.visual"));
		this.network = view.tab(text("misty.settings.network"));
		for (HudModule module : HudManager.modules()) {
			this.modules.put(module.id(), module);
		}
	}

	static void fill(final GridView view, final GridScreen screen) {
		view.side = config().sideMenu;
		view.hud = HudManager::show;
		new Tiles(view, screen).tiles();
		view.slots(view.tab(text("misty.settings.presets")), Presets.COUNT, new Shelf());
		view.feats(view.tab(text("misty.settings.achievements")), AchievementsTab::make);
		view.look("look");
		view.shut(screen::close);
		view.actions(() -> {
			// opened from the editor: back to it, as it was left
			Screen parent = screen.parent();
			Versions.setScreen(parent instanceof HudEditorScreen ? parent : new HudEditorScreen(parent));
		}, Minecraft.getInstance().getUser().getName(), "Mist ID", MistyTitle::account,
			MistyTitle::friends, MistyNetwork::signedIn, () -> Versions.setScreen(new ConversationsScreen(null, screen)));
	}

	static MistyConfig config() {
		return MistyClient.config();
	}

	static String text(final String key, final Object... with) {
		return Component.translatable(key, with).getString();
	}

	private static GridView.Words words() {
		GridView.Words words = new GridView.Words();
		words.search = text("misty.settings.search");
		words.place = text("misty.settings.layout");
		words.look = text("misty.option.look");
		words.nothing = text("misty.settings.nothing");
		words.settings = text("misty.module.settings", "%s");
		words.back = text("gui.back");
		words.on = text("misty.settings.enabled");
		words.load = text("misty.preset.load");
		words.loaded = text("misty.preset.loaded");
		words.save = text("misty.preset.save");
		words.saved = text("misty.preset.saved");
		words.empty = text("misty.preset.empty");
		words.overwrite = text("misty.preset.overwrite");
		words.sure = text("misty.preset.sure");
		words.key = closeKey();
		words.close = text("misty.settings.close");
		words.shut = text("misty.settings.shut");
		words.lit = text("misty.side.on");
		words.unlit = text("misty.side.off");
		words.move = text("misty.side.move");
		words.reset = text("misty.side.reset");
		return words;
	}

	/** The key that closes the grid. */
	static String closeKey() {
		KeyMapping key = MistyClient.editorKey();
		return key.isUnbound() ? text("key.keyboard.escape") : Versions.keyName(key);
	}

	/** The tiles, in the order of the first tab. */
	private void tiles() {
		Sprites sprites = this.view.sprites;
		this.modules("fps", "keystrokes", "cps", "coords", "ping", "armor", "effects", "minimap");
		this.option(this.hud, "waypoints", Preview.icon("pin"), () -> config().waypoints, on -> config().waypoints = on, () -> Pages.waypoints(this.screen));
		this.modules("totems", "music");
		this.option(this.visual, "zoom", Preview.icon("zoom"), () -> config().zoom, on -> config().zoom = on, Pages::zoom);
		this.option(this.visual, "fullbright", Preview.icon("brightness"), () -> config().fullbright, on -> config().fullbright = on, null);
		this.option(this.pvp, "crosshair", Preview.icon("crosshair"), () -> config().crosshair, on -> config().crosshair = on, Pages::crosshair).shown(text("misty.crosshair.enabled"));
		this.option(this.pvp, "lowFire", Preview.icon("fire"), () -> config().lowFire, on -> config().lowFire = on, () -> Pages.held("lowFire"));
		this.option(this.visual, "clips", Preview.icon("clips"), () -> config().clips, on -> {
			config().clips = on;
			Clips.changed();
		}, Pages::clips);
		this.modules("combo", "reach", "potions", "saturation", "ram", "clock", "server", "kills");
		this.modules(this.pvp, "sprint", "armorAlert", "cooldowns", "session");
		// the modules added since
		this.modules(new ArrayList<>(this.modules.keySet()).toArray(new String[0]));
		this.option(this.hud, "hud", Preview.icon("hud"), () -> config().hud, on -> config().hud = on, null);

		this.option(this.pvp, "hitboxes", Preview.icon("hitboxes"), Hitboxes::shown, Hitboxes::show, Pages::hitboxes);
		this.option(this.pvp, "lowShield", Preview.icon("shield"), () -> config().lowShield, on -> config().lowShield = on, () -> Pages.held("lowShield"));
		this.option(this.pvp, "shortSword", Preview.icon("sword"), () -> config().shortSword, on -> config().shortSword = on, () -> Pages.held("shortSword"));
		this.option(this.pvp, "killSound", Preview.icon("bell"), () -> config().killSound, on -> config().killSound = on, Pages::killSound);
		this.option(this.pvp, "hitColor", Preview.icon("hitcolor"), () -> config().hitColor, on -> config().hitColor = on, Pages::hitColor);
		this.option(this.pvp, "damageShake", Preview.icon("shake"), () -> config().damageShake, on -> config().damageShake = on, Pages::damageShake);
		// since 1.21.11 the game itself leaves the item up
		//? if <1.21.11 {
		/*this.option(this.pvp, "oldAnimations", Preview.icon("swords"), () -> config().oldAnimations, on -> config().oldAnimations = on, null);
		*///?}
		this.option(this.pvp, "autoGG", Preview.value(() -> "GG", null), () -> config().autoGG, on -> config().autoGG = on, Pages::autoGG);
		this.option(this.pvp, "crystalOptimizer", Preview.pictures(sprites.item(64.0F, "item/end_crystal")), () -> config().crystalOptimizer,
			on -> config().crystalOptimizer = on, null);

		this.option(this.visual, "motionBlur", Preview.icon("blur"), () -> config().motionBlur, on -> {
			config().motionBlur = on;
			MotionBlur.retry();
		}, Pages::motionBlur);
		this.option(this.visual, "particles", Preview.icon("particles"), () -> config().particles, on -> config().particles = on, Pages::particles);
		this.option(this.visual, "glintColor", Preview.icon("glint"), () -> config().glint, on -> config().glint = on, Pages::glint);
		// the game draws their colours only on some versions
		this.option(this.visual, "chunkViewer", Preview.icon("chunks"), ChunkViewer::shown, ChunkViewer::show, ChunkViewer.colors() ? Pages::chunks : null);
		// one or the other
		this.option(this.visual, "itemPhysics", Preview.icon("physics"), () -> config().itemPhysics, on -> {
			config().itemPhysics = on;
			config().items2D &= !on;
		}, null);
		this.option(this.visual, "items2D", Preview.icon("items2d"), () -> config().items2D, on -> {
			config().items2D = on;
			config().itemPhysics &= !on;
		}, null);
		this.option(this.visual, "tntCountdown", Preview.value(() -> "2.4", "s").after(sprites.item(56.0F, "block/tnt_side"), () -> true), () -> config().tntCountdown,
			on -> config().tntCountdown = on, null);
		//? if >=1.21.11 {
		this.option(this.pvp, "pillarsTimer", Preview.value(() -> "2.4", "s"), () -> config().pillarsTimer, on -> config().pillarsTimer = on, null);
		//?}
		this.option(this.visual, "shulkerPreview", Preview.icon("shulker"), () -> config().shulkerPreview, on -> config().shulkerPreview = on, null);
		this.option(this.visual, "hideScoreboard", Preview.icon("hidden"), () -> config().hideScoreboard, on -> config().hideScoreboard = on, null);
		this.option(this.visual, "networkBars", Preview.bars(), () -> config().networkBars, on -> config().networkBars = on, null);
		this.option(this.visual, "ownNametag", Preview.icon("user"), () -> config().ownNametag, on -> config().ownNametag = on, null);
		this.option(this.visual, "confirmLeave", Preview.icon("power"), () -> config().confirmLeave, on -> config().confirmLeave = on, null);
		this.option(this.visual, "customMenu", Preview.icon("home"), () -> config().customMenu, on -> config().customMenu = on, null);
		this.option(this.visual, "classicMenu", Preview.icon("classic"), () -> config().classicMenu, MistyTitle::choose, null);
		this.option(this.visual, "look", Preview.icon("options"), () -> config().animations, on -> {
			config().animations = on;
			config().look();
		}, () -> Pages.look(this.screen)).shown(text("misty.look.animations"));
		this.option(this.visual, "serverColumns", Preview.icon("columns"), () -> config().serverColumns, on -> config().serverColumns = on, null);

		this.option(this.network, "network", Preview.icon("signal"), () -> config().network, on -> config().network = on, Pages::network);
		this.option(this.network, "shareServer", Preview.icon("eye"), () -> config().shareServer, on -> config().shareServer = on, null);
		this.option(this.network, "nearbyList", Preview.icon("users"), () -> config().nearbyList, on -> config().nearbyList = on, Pages::nearby);
		this.option(this.network, "nametagBadge", Preview.icon("tag"), () -> config().nametagBadge, on -> config().nametagBadge = on, null);
		this.view.tile(this.network, this.tile("cosmetics", Preview.icon("wardrobe"), () -> config().cosmetics, on -> config().cosmetics = on)
			.screen(() -> Versions.setScreen(new WardrobeScreen(this.screen))));
		this.option(this.network, "offlineSkins", Preview.icon("skin"), () -> config().offlineSkins, on -> config().offlineSkins = on, null);
	}

	/** An option of the settings: its texts are misty.option.<key> and misty.option.<key>.tip. */
	private Tile option(final int tab, final String key, final Preview preview, final BooleanSupplier on, final Consumer<Boolean> change, final @Nullable Supplier<Page> page) {
		Tile tile = this.tile(key, preview, on, change).page(page);
		this.view.tile(tab, tile);
		return tile;
	}

	private Tile tile(final String key, final Preview preview, final BooleanSupplier on, final Consumer<Boolean> change) {
		String title = text("misty.option." + key);
		return new Tile(key, name(key, title), text("misty.option." + key + ".tip"), preview, on, () -> change.accept(!on.getAsBoolean())).title(title);
	}

	/** A tile has room for about 17 letters: misty.tile.<key> is a shorter name, for those that have one. */
	static String name(final String key, final String title) {
		String shorter = "misty.tile." + key;
		return Language.getInstance().has(shorter) ? text(shorter) : title;
	}

	private void modules(final String... ids) {
		this.modules(this.hud, ids);
	}

	private void modules(final int tab, final String... ids) {
		for (String id : ids) {
			HudModule module = this.modules.remove(id);
			if (module == null) {
				continue;
			}
			String title = module.name().getString();
			// the kills are counted on some servers only
			String tip = module.inHudCategory() ? null : text("misty.option.luckyKills.tip");
			Tile tile = new Tile(id, name(id, title), tip, module.preview(this.view.sprites), () -> module.state().enabled, () -> module.state().enabled = !module.state().enabled)
				.title(title).shown(text("misty.settings.shown"));
			tile.placed(() -> Versions.setScreen(new HudEditorScreen(this.screen, id)), () -> module.state().reset(module.defaultState()));
			this.view.tile(tab, module.hasGear() || this.view.side ? tile.page(() -> Pages.module(module, this.view.side)) : tile);
		}
	}

	private static final class Shelf implements GridView.Shelf {
		@Override
		public String name(final int number) {
			String name = Presets.name(number);
			return name != null ? name : text("misty.preset.name", number);
		}

		@Override
		public String date(final int number) {
			return Presets.savedAt(number);
		}

		@Override
		public boolean load(final int number) {
			return Presets.load(number);
		}

		@Override
		public void save(final int number) {
			Presets.save(number);
		}
	}
}
