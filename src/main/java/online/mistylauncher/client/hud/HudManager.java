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

package online.mistylauncher.client.hud;

import online.mistylauncher.client.compat.Painter;
import online.mistylauncher.client.compat.Gui2D;
import online.mistylauncher.client.compat.Versions;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.hud.modules.ArmorModule;
import online.mistylauncher.client.hud.modules.BossBarModule;
import online.mistylauncher.client.hud.modules.ChatModule;
import online.mistylauncher.client.hud.modules.ClockModule;
import online.mistylauncher.client.hud.modules.ComboModule;
import online.mistylauncher.client.hud.modules.CoordinatesModule;
import online.mistylauncher.client.hud.modules.CpsModule;
import online.mistylauncher.client.hud.modules.EffectsModule;
import online.mistylauncher.client.hud.modules.FpsModule;
import online.mistylauncher.client.hud.modules.KeystrokesModule;
import online.mistylauncher.client.hud.modules.KillsModule;
import online.mistylauncher.client.hud.modules.MusicModule;
import online.mistylauncher.client.hud.modules.LeaderboardModule;
import online.mistylauncher.client.hud.modules.PingModule;
import online.mistylauncher.client.hud.modules.ReachModule;
import online.mistylauncher.client.hud.modules.ServerModule;
import online.mistylauncher.client.hud.modules.SaturationModule;
import online.mistylauncher.client.hud.modules.RamModule;
import online.mistylauncher.client.hud.modules.TotemModule;
import online.mistylauncher.client.hud.modules.PotionModule;
import online.mistylauncher.client.hud.modules.LyricsModule;
import online.mistylauncher.client.hud.modules.MinimapModule;
import online.mistylauncher.client.hud.modules.ArmorAlertModule;
import online.mistylauncher.client.hud.modules.CooldownsModule;
import online.mistylauncher.client.hud.modules.SessionModule;
import online.mistylauncher.client.hud.modules.SprintModule;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.view.EditorView;

/** The HUD modules: where each one sits on the screen, and their drawing in game. */
public final class HudManager {
	private static final List<HudModule> MODULES = List.of(
		new FpsModule(), new PingModule(), new CpsModule(), new ReachModule(), new ComboModule(), new KillsModule(), new LeaderboardModule(), new CoordinatesModule(), new KeystrokesModule(), new ArmorModule(), new EffectsModule(), new ClockModule(), new ServerModule(), new MusicModule(),
		new SaturationModule(), new RamModule(), new TotemModule(), new PotionModule(), new MinimapModule(), new SessionModule(), new SprintModule(), new ArmorAlertModule(), new CooldownsModule(), new ChatModule(), new BossBarModule(), new LyricsModule()
	);

	/** Rectangle a module covers on the screen, in GUI pixels. */
	public record Bounds(int x, int y, int width, int height) {
	}

	/** Frames drawn in game: the modules keep what they worked out for one frame (see {@link #frame()}). */
	private static long frame;

	private HudManager() {
	}

	/**
	 * The frame the HUD is drawing in game. A module asked for its size, then drawn, in the same
	 * frame works out its text once: the place, the size and the drawing each ask for it.
	 */
	public static long frame() {
		return frame;
	}

	public static void init(final MistyConfig config) {
		MODULES.forEach(module -> module.bind(config));
		// the mini-map is bigger than it was: from where it was at first to where it is now
		MistyConfig.Module map = module("minimap").state();
		if (map.anchor == 2 && map.x == -4 && map.y == 70) {
			MistyConfig.Module first = module("minimap").defaultState();
			map.x = first.x;
			map.y = first.y;
		}
	}

	private static HudModule module(final String id) {
		for (HudModule module : MODULES) {
			if (module.id().equals(id)) {
				return module;
			}
		}
		throw new IllegalArgumentException(id);
	}

	/** The effects and the mini-map start in the same corner: while none was moved, the effects are beside the map. */
	private static int besideMap(final HudModule module, final Minecraft minecraft) {
		if (!module.id().equals("effects") || !module.placedAsFirst()) {
			return 0;
		}
		HudModule map = module("minimap");
		return map.state().enabled && map.placedAsFirst() ? Math.round(map.width(minecraft, true) * scale(map)) - map.state().x : 0;
	}

	public static List<HudModule> modules() {
		return MODULES;
	}

	/** Start of a module of {@code size} along an axis of {@code screen} pixels: 0 start, 1 centre, 2 end. */
	private static int base(final int side, final int screen, final int size) {
		return side == 0 ? 0 : side == 1 ? (screen - size) / 2 : screen - size;
	}

	/** How big a module is drawn. */
	static float scale(final HudModule module) {
		return Math.clamp(module.state().scale, EditorView.SMALLEST, EditorView.BIGGEST);
	}

	public static Bounds bounds(final HudModule module, final Minecraft minecraft, final int screenWidth, final int screenHeight, final boolean preview) {
		MistyConfig.Module state = module.state();
		float scale = scale(module);
		int width = Math.round(module.width(minecraft, preview) * scale);
		int height = Math.round(module.height(minecraft, preview) * scale);
		int anchor = Math.clamp(state.anchor, 0, 8);
		int fixed = fixedWidth(module, minecraft, preview, scale, width);
		// a module that widens keeps its first item in place: the rest goes to one side only
		int first = base(anchor % 3, screenWidth, fixed) + state.x;
		int x = module.growsRight() ? first : first + fixed - width;
		x -= besideMap(module, minecraft);
		int y = base(anchor / 3, screenHeight, height) + state.y;
		// always fully on screen, whatever the window size became
		return new Bounds(Math.clamp(x, 0, Math.max(0, screenWidth - width)), Math.clamp(y, 0, Math.max(0, screenHeight - height)), width, height);
	}

	/**
	 * Moves a module so its top-left corner is at (x, y). It is tied to this part of the screen (0 to 8, the
	 * editor chooses it): a module dropped in a corner stays in that corner when the window is resized.
	 */
	public static void place(final HudModule module, final Bounds bounds, final int x, final int y, final int anchor, final int screenWidth, final int screenHeight) {
		MistyConfig.Module state = module.state();
		// placed by its first item for a module that widens (see bounds)
		int fixed = fixedWidth(module, Minecraft.getInstance(), true, scale(module), bounds.width());
		int first = module.growsRight() ? x : x + bounds.width() - fixed;
		state.anchor = anchor;
		state.x = first - base(anchor % 3, screenWidth, fixed);
		state.y = y - base(anchor / 3, screenHeight, bounds.height());
	}

	/** The width a module is placed by: its first item's for one that widens, else all of it. */
	private static int fixedWidth(final HudModule module, final Minecraft minecraft, final boolean preview, final float scale, final int width) {
		int fixed = Math.round(module.fixedWidth(minecraft, preview) * scale);
		return fixed > 0 && fixed < width ? fixed : width;
	}

	public static void draw(final GuiGraphicsExtractor graphics, final Minecraft minecraft, final HudModule module, final Bounds bounds, final boolean preview) {
		float scale = scale(module);
		if (module.painted()) {
			float unit = Painter.unit();
			// among a view, or alone
			Canvas among = Painter.now();
			Canvas canvas = among == null ? Painter.begin(graphics) : among;
			module.paint(canvas, minecraft, bounds.x() / unit, bounds.y() / unit, scale, preview);
			if (among == null) {
				Painter.end();
			}
			return;
		}
		Gui2D.push(graphics);
		Gui2D.translate(graphics, bounds.x(), bounds.y());
		Gui2D.scale(graphics, scale, scale);
		module.draw(graphics, minecraft, preview);
		Gui2D.pop(graphics);
	}

	/**
	 * Where a module is on the screen, in the units of a view: the panel of the modules frames it. It is drawn there with
	 * samples when the game does not show it now (no world, nothing to say). False: there is no such module.
	 */
	public static boolean show(final String id, final float[] box) {
		Minecraft minecraft = Minecraft.getInstance();
		GuiGraphicsExtractor graphics = Painter.graphics();
		for (HudModule module : MODULES) {
			if (!module.id().equals(id)) {
				continue;
			}
			boolean shown = MistyClient.config().hud && minecraft.level != null && !Versions.debugScreen() && module.available(minecraft);
			Bounds bounds = bounds(module, minecraft, graphics.guiWidth(), graphics.guiHeight(), !shown);
			if (!shown) {
				draw(graphics, minecraft, module, bounds, true);
			}
			float unit = Painter.unit();
			box[0] = bounds.x() / unit;
			box[1] = bounds.y() / unit;
			box[2] = bounds.width() / unit;
			box[3] = bounds.height() / unit;
			box[4] = scale(module);
			return true;
		}
		return false;
	}

	/** The Effects module is shown in its place: the game's effect icons at the top right are not drawn. */
	public static boolean hidesGameEffects() {
		for (HudModule module : MODULES) {
			if (module instanceof EffectsModule effects) {
				return MistyClient.config().hud && effects.state().enabled && effects.setting(EffectsModule.HIDE_VANILLA);
			}
		}
		return false;
	}

	/** The CubeCraft info module shows the leaderboard's information in its place: the leaderboard is not drawn. */
	public static boolean replacesScoreboard() {
		Minecraft minecraft = Minecraft.getInstance();
		for (HudModule module : MODULES) {
			if (module instanceof LeaderboardModule info) {
				return MistyClient.config().hud && info.state().enabled && info.available(minecraft);
			}
		}
		return false;
	}

	/** In game, under the chat and the player list. */
	public static void render(final GuiGraphicsExtractor graphics, final Minecraft minecraft) {
		// a piggyback ask: shown even with the HUD turned off (it waits for an answer)
		if (!(Versions.screen() instanceof HudEditorScreen) && !Versions.debugScreen()) {
			online.mistylauncher.client.features.Piggyback.render(graphics, minecraft);
			online.mistylauncher.client.features.Marks.render(graphics, minecraft);
		}
		// hidden behind the F3 screen only: showDebugScreen() is also true while a debug entry is
		// always on (the hitboxes of the HUD category), which is not the F3 screen
		if (!MistyClient.config().hud || Versions.screen() instanceof HudEditorScreen || Versions.debugScreen()) {
			return;
		}
		frame++;
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		for (HudModule module : MODULES) {
			if (module.state().enabled && module.available(minecraft)) {
				draw(graphics, minecraft, module, bounds(module, minecraft, width, height, false), false);
			}
		}
	}
}
