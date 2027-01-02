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

package online.mistylauncher.legacy.hud.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.resources.I18n;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.view.Preview;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.hud.Hud;
import online.mistylauncher.legacy.hud.HudEditor;
import online.mistylauncher.legacy.hud.HudModule;
import online.mistylauncher.legacy.ui.Ui;

/**
 * The bars of the bosses (dragon, Wither, raids, those of the servers), placed as the other modules are. It
 * draws nothing in game: the game's own bars are moved (GuiIngameForgeMixin), and left alone as long as
 * they are at their first place, the game's.
 */
public final class BossBarModule extends HudModule {
	private static final int WIDTH = 182;
	/** The name, then the bar. */
	private static final int HEIGHT = 16;
	/** Where the game starts, and from one bar to the next. */
	private static final int TOP = 2;
	private static final int NEXT = 19;
	/** The dragon's bar, row by row: what is left of it, and what is gone. */
	private static final int[] FULL = { 0xFF4A003A, 0xFFEC00B8, 0xFFB90090, 0xFF8C006D, 0xFF4A003A };
	private static final int[] GONE = { 0xFF26001E, 0xFF490039, 0xFF39002C, 0xFF490039, 0xFF26001E };
	private static final int LEFT = 128;
	private static BossBarModule module;
	private static float size = 1.0F;
	private static float x;
	private static float y;

	public BossBarModule() {
		super("bossbar", new Config.Module(true, 1, 0, TOP));
		module = this;
	}

	private static boolean on() {
		return module != null && module.state().enabled && Config.get().hud;
	}

	/** The editor is open: its sample is there instead. */
	public static boolean hidden() {
		return Minecraft.getMinecraft().currentScreen instanceof HudEditor && on();
	}

	/** Before the game draws this many bars: finds where they go. False: at the game's place. */
	public static boolean place(final int bars) {
		Config.Module state = module == null ? null : module.state();
		if (bars == 0 || state == null || !on() || state.anchor == 1 && state.x == 0 && state.y == TOP && state.scale == 1.0F) {
			return false;
		}
		Minecraft minecraft = Minecraft.getMinecraft();
		ScaledResolution screen = new ScaledResolution(minecraft, minecraft.displayWidth, minecraft.displayHeight);
		int width = screen.getScaledWidth();
		int height = screen.getScaledHeight();
		Hud.Bounds bounds = Hud.bounds(module, minecraft, width, height, false);
		size = (float)bounds.width / WIDTH;
		x = bounds.x - (width / 2 - WIDTH / 2) * size;
		y = bounds.y - TOP * size;
		if (bounds.y + bounds.height / 2 > height / 2) {
			// at the bottom, the others go over the first: the game draws them down to a third of the window
			y -= (Math.min(bars, Math.max(1, (height / 3 - 12 + NEXT - 1) / NEXT)) - 1) * NEXT * size;
		}
		return true;
	}

	public static float size() {
		return size;
	}

	public static float x() {
		return x;
	}

	public static float y() {
		return y;
	}

	@Override
	public Preview preview(final Sprites sprites) {
		return Preview.icon("skull");
	}

	/** The game draws it. */
	@Override
	public boolean available(final Minecraft minecraft) {
		return false;
	}

	@Override
	public int width(final Minecraft minecraft, final boolean preview) {
		return WIDTH;
	}

	@Override
	public int height(final Minecraft minecraft, final boolean preview) {
		return HEIGHT;
	}

	@Override
	public void draw(final Minecraft minecraft, final boolean preview) {
		String name = I18n.format("entity.EnderDragon.name");
		Ui.text(name, (WIDTH - Ui.width(name)) / 2.0F, 1, 0xFFFFFFFF);
		for (int row = 0; row < FULL.length; row++) {
			int in = row == 0 || row == FULL.length - 1 ? 1 : 0;
			Ui.fill(in, 10 + row, LEFT, 11 + row, FULL[row]);
			Ui.fill(LEFT, 10 + row, WIDTH - in, 11 + row, GONE[row]);
		}
	}
}
