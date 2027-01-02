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

package online.mistylauncher.legacy.hud;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import online.mistylauncher.legacy.compat.Painter;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.view.EditorView;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.hud.modules.*;
import online.mistylauncher.legacy.hud.modules.ArmorAlertModule;
import online.mistylauncher.legacy.hud.modules.CooldownsModule;
import online.mistylauncher.legacy.hud.modules.SessionModule;
import online.mistylauncher.legacy.hud.modules.SprintModule;

/** The HUD modules, where they go on the screen, and drawing them. */
public final class Hud {
	private static final List<HudModule> MODULES = Collections.unmodifiableList(Arrays.asList(
		new FpsModule(), new PingModule(), new CpsModule(), new ReachModule(), new ComboModule(), new KillsModule(), new LeaderboardModule(),
		new CoordsModule(), new KeystrokesModule(), new ArmorModule(), new EffectsModule(), new ClockModule(), new ServerModule(), new MusicModule(),
		new SaturationModule(), new RamModule(), new PotionsModule(), new TotemModule(), new MinimapModule(), new SessionModule(), new SprintModule(), new ArmorAlertModule(), new CooldownsModule(), new ChatModule(), new BossBarModule(), new LyricsModule()));

	private Hud() {
	}

	public static List<HudModule> modules() {
		return MODULES;
	}

	/** A module's place on the screen, in GUI pixels. */
	public static final class Bounds {
		public final int x;
		public final int y;
		public final int width;
		public final int height;

		Bounds(final int x, final int y, final int width, final int height) {
			this.x = x;
			this.y = y;
			this.width = width;
			this.height = height;
		}
	}

	/** Start of a box of {@code size} along an axis of {@code screen} pixels: 0 start, 1 centre, 2 end. */
	private static int base(final int side, final int screen, final int size) {
		return side == 0 ? 0 : side == 1 ? (screen - size) / 2 : screen - size;
	}

	/** How big a module is drawn. */
	static float scale(final HudModule module) {
		return Math.max(EditorView.SMALLEST, Math.min(EditorView.BIGGEST, module.state().scale));
	}

	/** The width a module is placed by: its first item's for one that widens, else all of it. */
	private static int fixedWidth(final HudModule module, final Minecraft minecraft, final boolean preview, final float scale, final int width) {
		int fixed = Math.round(module.fixedWidth(minecraft, preview) * scale);
		return fixed > 0 && fixed < width ? fixed : width;
	}

	/** The effects and the mini-map start in the same corner: while none was moved, the effects are beside the map. */
	private static int besideMap(final HudModule module, final Minecraft minecraft) {
		if (module.id().equals("effects") && module.placedAsFirst()) {
			for (HudModule map : MODULES) {
				if (map.id().equals("minimap") && map.state().enabled && map.placedAsFirst()) {
					return Math.round(map.width(minecraft, true) * scale(map)) - map.state().x;
				}
			}
		}
		return 0;
	}

	public static Bounds bounds(final HudModule module, final Minecraft minecraft, final int screenWidth, final int screenHeight, final boolean preview) {
		Config.Module state = module.state();
		float scale = scale(module);
		int width = Math.round(module.width(minecraft, preview) * scale);
		int height = Math.round(module.height(minecraft, preview) * scale);
		int anchor = Math.max(0, Math.min(8, state.anchor));
		// a module that widens keeps its first item in place: the rest goes to one side only
		int fixed = fixedWidth(module, minecraft, preview, scale, width);
		int first = base(anchor % 3, screenWidth, fixed) + state.x;
		int x = module.growsRight() ? first : first + fixed - width;
		x -= besideMap(module, minecraft);
		int y = base(anchor / 3, screenHeight, height) + state.y;
		// always fully on screen, whatever the window size became
		x = Math.max(0, Math.min(x, Math.max(0, screenWidth - width)));
		y = Math.max(0, Math.min(y, Math.max(0, screenHeight - height)));
		return new Bounds(x, y, width, height);
	}

	/**
	 * Moves a module so its top-left corner is at (x, y). It is tied to this part of the screen (0 to 8, the
	 * editor chooses it): a module dropped in a corner stays in that corner when the window is resized.
	 */
	public static void place(final HudModule module, final Bounds bounds, final int x, final int y, final int anchor, final int screenWidth, final int screenHeight) {
		Config.Module state = module.state();
		int fixed = fixedWidth(module, Minecraft.getMinecraft(), true, scale(module), bounds.width);
		int first = module.growsRight() ? x : x + bounds.width - fixed;
		state.anchor = anchor;
		state.x = first - base(anchor % 3, screenWidth, fixed);
		state.y = y - base(anchor / 3, screenHeight, bounds.height);
	}

	public static void draw(final HudModule module, final Minecraft minecraft, final Bounds bounds, final boolean preview) {
		float scale = scale(module);
		if (module.painted()) {
			float unit = Painter.unit();
			// among a view, or alone
			Canvas among = Painter.now();
			Canvas canvas = among == null ? Painter.begin() : among;
			module.paint(canvas, minecraft, bounds.x / unit, bounds.y / unit, scale, preview);
			if (among == null) {
				Painter.end();
			}
			return;
		}
		GlStateManager.pushMatrix();
		GlStateManager.translate(bounds.x, bounds.y, 0.0F);
		GlStateManager.scale(scale, scale, 1.0F);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		module.draw(minecraft, preview);
		GlStateManager.popMatrix();
	}

	/**
	 * Where a module is on the screen, in the units of a view: the panel of the modules frames it. It is drawn there with
	 * samples when the game does not show it now (no world, nothing to say). False: there is no such module.
	 */
	public static boolean show(final String id, final float[] box) {
		Minecraft minecraft = Minecraft.getMinecraft();
		ScaledResolution window = new ScaledResolution(minecraft);
		for (HudModule module : MODULES) {
			if (!module.id().equals(id)) {
				continue;
			}
			boolean shown = Config.get().hud && minecraft.world != null && !minecraft.gameSettings.showDebugInfo && module.available(minecraft);
			Bounds bounds = bounds(module, minecraft, window.getScaledWidth(), window.getScaledHeight(), !shown);
			if (!shown) {
				draw(module, minecraft, bounds, true);
			}
			float unit = Painter.unit();
			box[0] = bounds.x / unit;
			box[1] = bounds.y / unit;
			box[2] = bounds.width / unit;
			box[3] = bounds.height / unit;
			box[4] = scale(module);
			return true;
		}
		return false;
	}

	/** Every module switched on that has something to show. */
	public static void drawAll(final int screenWidth, final int screenHeight, final boolean preview) {
		if (!Config.get().hud) {
			return;
		}
		Minecraft minecraft = Minecraft.getMinecraft();
		for (HudModule module : MODULES) {
			if (module.state().enabled && module.available(minecraft)) {
				draw(module, minecraft, bounds(module, minecraft, screenWidth, screenHeight, preview), preview);
			}
		}
	}

	/** The Leaderboard module shows the server's sidebar in its place: the game's is not drawn. */
	public static boolean replacesScoreboard() {
		Minecraft minecraft = Minecraft.getMinecraft();
		for (HudModule module : MODULES) {
			if (module instanceof LeaderboardModule) {
				return Config.get().hud && module.state().enabled && module.available(minecraft);
			}
		}
		return false;
	}
}
