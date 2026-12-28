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

package online.mistylauncher.legacy.menu;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiLanguage;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiWinGame;
import net.minecraft.client.gui.GuiWorldSelection;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.client.GuiModList;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.view.ClassicView;
import online.mistylauncher.client.view.MenuView;
import online.mistylauncher.client.view.Panorama;
import online.mistylauncher.client.view.View;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.MistlyClient;
import online.mistylauncher.legacy.achievements.Game;
import online.mistylauncher.legacy.compat.Painter;
import online.mistylauncher.legacy.compat.Pictures;
import online.mistylauncher.legacy.features.Emotes;
import online.mistylauncher.legacy.hud.HudEditor;
import online.mistylauncher.legacy.net.Chat;
import online.mistylauncher.legacy.net.MistyNetwork;
import online.mistylauncher.legacy.ui.ConversationsScreen;
import online.mistylauncher.legacy.ui.GridScreen;
import online.mistylauncher.legacy.ui.PatchNotesScreen;
import online.mistylauncher.legacy.ui.PlayerFigure;
import online.mistylauncher.legacy.ui.SelfSkin;
import online.mistylauncher.legacy.ui.Spots;
import online.mistylauncher.legacy.ui.WardrobeScreen;
import org.lwjgl.input.Keyboard;

/**
 * The Mistly main menu in place of the game's (see {@code MinecraftMixin}), the modern one
 * ({@link MenuView}) or the classic one ({@link ClassicView}): what its entries open, its texts, and you
 * in 3D.
 */
public final class MistyTitle extends GuiScreen {
	private static final String COPYRIGHT = "Copyright Mojang AB. Do not distribute!";
	private static final String ACCOUNT = "https://id.mistly.cc";

	private static final MenuView VIEW = new MenuView(MistyLoading.VIEW);
	private static final ClassicView CLASSIC = new ClassicView(MistyLoading.VIEW);
	/** Behind the classic menu, and behind the game's own menus with it. */
	private static final Panorama PANORAMA = new Panorama(Pictures::open);
	private static final Stage STAGE = new Stage();
	/** A screen opened once at start, to look at it (development: -Dmisty.debug.open=wardrobe, grid, grid:&lt;module>, editor…). */
	private static String debug = System.getProperty("misty.debug.open", "");

	/** You are not drawn in the menu: the panel over it shows you already. */
	public static boolean without;

	/** The line under Mistly Network, made again only when what it says changes. */
	private static String friends = "";
	private static int friendsSaid;
	private static final int OFFLINE = -1;
	private static final int CONNECTING = -2;
	private static final int UNSAID = -3;

	/** Which of the two menus has its buttons on the screen. */
	private boolean classic;
	private Spots spots = new Spots(VIEW);
	private boolean opened;

	@Override
	public void initGui() {
		Keyboard.enableRepeatEvents(true);
		if (!this.opened) {
			this.opened = true;
			enter();
		}
		friendsSaid = UNSAID;
		this.classic = Config.get().classicMenu;
		this.spots = new Spots(this.classic ? CLASSIC : VIEW);
		if (this.classic) {
			this.classic();
		} else {
			this.modern();
		}
		if (!debug.isEmpty() && !MistyLoading.shown()) {
			GuiScreen next = debug.equals("wardrobe") ? new WardrobeScreen(this) : debug.equals("editor") ? new HudEditor(this)
				: debug.equals("grid") ? new GridScreen(this) : debug.startsWith("grid:") ? new GridScreen(this, debug.substring(5)) : null;
			debug = "";
			if (next != null) {
				// not in the middle of the opening of this one
				this.mc.addScheduledTask(() -> this.mc.displayGuiScreen(next));
			}
		}
	}

	private void modern() {
		Minecraft minecraft = this.mc;
		VIEW.clear();
		VIEW.entry("user", text("menu.singleplayer"), text("misty.title.singleplayer"), null, () -> minecraft.displayGuiScreen(new GuiWorldSelection(this)));
		VIEW.entry("users", text("menu.multiplayer"), text("misty.title.multiplayer"), null, () -> minecraft.displayGuiScreen(new GuiMultiplayer(this)));
		VIEW.entry("mods", text("misty.title.mods"), text("misty.title.mods.text"), null, () -> minecraft.displayGuiScreen(new GuiModList(this)));
		VIEW.entry("options", text("menu.options"), text("misty.title.options"), null, () -> minecraft.displayGuiScreen(new GuiOptions(this, minecraft.gameSettings)));
		VIEW.entry("power", text("misty.menu.quit"), text("misty.title.quit"), null, minecraft::shutdown);

		VIEW.cards(MistyTitle::friends, MistyNetwork::signedIn, MistyNetwork::hasUnread, () -> minecraft.displayGuiScreen(new ConversationsScreen(null, this)),
			text("misty.menu.account"), MistyTitle::account);
		Runnable wardrobe = () -> minecraft.displayGuiScreen(new WardrobeScreen(this));
		VIEW.you(SelfSkin.name(), false, wardrobe, text("misty.wardrobe.open"), wardrobe);
		VIEW.tool("news", text("misty.patchNotes.title"), () -> minecraft.displayGuiScreen(new PatchNotesScreen(this)));
		VIEW.tool("language", text("options.language"), () -> minecraft.displayGuiScreen(new GuiLanguage(this, minecraft.gameSettings, minecraft.getLanguageManager())));
		// where the classic menu has the one that leads back: never over its "Quit"
		VIEW.tool("classic", text("misty.menu.classic"), chosen(true));
		VIEW.tool("gear", text("misty.settings.title"), () -> minecraft.displayGuiScreen(new GridScreen(this)));
		// the copyright line, which opens the credits: Mojang asks for it on every title screen
		VIEW.foot(versions(), COPYRIGHT, () -> minecraft.displayGuiScreen(new GuiWinGame(false, () -> minecraft.displayGuiScreen(this))), null);
	}

	private void classic() {
		Minecraft minecraft = this.mc;
		CLASSIC.clear();
		CLASSIC.button(text("menu.singleplayer"), null, () -> minecraft.displayGuiScreen(new GuiWorldSelection(this)));
		CLASSIC.button(text("menu.multiplayer"), null, () -> minecraft.displayGuiScreen(new GuiMultiplayer(this)));
		CLASSIC.small("gear", text("misty.settings.title"), () -> minecraft.displayGuiScreen(new GridScreen(this)));
		Runnable wardrobe = () -> minecraft.displayGuiScreen(new WardrobeScreen(this));
		CLASSIC.small("wardrobe", text("misty.wardrobe.title"), wardrobe);
		CLASSIC.small("mods", text("misty.title.mods"), () -> minecraft.displayGuiScreen(new GuiModList(this)));
		CLASSIC.small("news", text("misty.patchNotes.title"), () -> minecraft.displayGuiScreen(new PatchNotesScreen(this)));
		CLASSIC.small("options", text("menu.options"), () -> minecraft.displayGuiScreen(new GuiOptions(this, minecraft.gameSettings)));
		CLASSIC.small("language", text("options.language"), () -> minecraft.displayGuiScreen(new GuiLanguage(this, minecraft.gameSettings, minecraft.getLanguageManager())));
		CLASSIC.corner("modern", text("misty.menu.modern"), chosen(false));
		CLASSIC.corner("close", text("misty.menu.quit"), minecraft::shutdown);
		CLASSIC.you(SelfSkin.name(), false, wardrobe, MistyTitle::account);
		CLASSIC.network(MistyTitle::friends, MistyNetwork::signedIn, MistyNetwork::hasUnread, () -> minecraft.displayGuiScreen(new ConversationsScreen(null, this)));
		CLASSIC.foot(versions(), COPYRIGHT, () -> minecraft.displayGuiScreen(new GuiWinGame(false, () -> minecraft.displayGuiScreen(this))), null);
	}

	private static String versions() {
		return "Mistly Client " + MistlyClient.version() + " · Minecraft " + Game.VERSION;
	}

	/** Chooses one of the two menus. */
	public static void choose(final boolean classic) {
		Config.get().classicMenu = classic;
		enter();
	}

	private static Runnable chosen(final boolean classic) {
		return () -> {
			choose(classic);
			Config.save();
		};
	}

	/** The menu opens on its own, back from a world. */
	private static void enter() {
		if (Config.get().classicMenu) {
			CLASSIC.enter(View.clock());
		} else {
			VIEW.enter(View.clock());
		}
	}

	/** The loading is over: its logo dives into the menu's clouds, or goes to its place in the classic one. */
	private static void dive() {
		if (Config.get().classicMenu) {
			CLASSIC.land(View.clock());
		} else {
			VIEW.dive(View.clock());
		}
	}

	// ── the panorama of the classic menu ──

	/** The game has loaded: the panorama is made while its logo still shows. */
	static void prepare(final Canvas canvas) {
		if (Config.get().classicMenu) {
			PANORAMA.prepare(canvas);
		}
	}

	/** The game's pictures were loaded again. */
	public static void reloaded() {
		PANORAMA.forget();
	}

	/** Behind the game's own menus. */
	static void panorama(final Canvas canvas) {
		PANORAMA.draw(canvas, View.clock(), true);
	}

	@Override
	public void onGuiClosed() {
		Keyboard.enableRepeatEvents(false);
	}

	/** A text of the game or of the mod, without the dots that end some of the game's ("Options..."). */
	private static String text(final String key) {
		String text = I18n.format(key);
		int end = text.length();
		while (end > 0 && (text.charAt(end - 1) == '.' || text.charAt(end - 1) == '…')) {
			end--;
		}
		return text.substring(0, end);
	}

	/** The page of the player's Mist ID. */
	public static void account() {
		Game.open(ACCOUNT);
	}

	/** What is said next to Mistly Network: how many friends are online, or why nobody is. */
	public static String friends() {
		int say = MistyNetwork.signedIn() ? 0 : MistyNetwork.signingIn() ? CONNECTING : OFFLINE;
		if (say == 0) {
			List<Chat.Friend> all = MistyNetwork.friends();
			for (int i = 0; i < all.size(); i++) {
				if (all.get(i).online) {
					say++;
				}
			}
		}
		if (say != friendsSaid) {
			friendsSaid = say;
			friends = say == OFFLINE ? I18n.format("misty.menu.offline") : say == CONNECTING ? I18n.format("misty.menu.connecting")
				: say == 0 ? I18n.format("misty.menu.friends.none") : say == 1 ? I18n.format("misty.menu.friends.one") : I18n.format("misty.menu.friends", say);
		}
		return friends;
	}

	/** {@code mouseX} is under 0 when the mouse is not for it (a panel, or the emote wheel, is open over it). */
	@Override
	public void drawScreen(final int mouseX, final int mouseY, final float partial) {
		if (MistyLoading.shown()) {
			if (MistyLoading.end() && !MistyLoading.shown()) {
				dive();
				this.initGui();
			}
			return;
		}
		if (this.classic != Config.get().classicMenu) {
			// the other one was chosen since
			this.initGui();
		}
		boolean mouse = mouseX >= 0;
		float x = mouse ? Painter.mouseX() : -1.0F;
		float y = mouse ? Painter.mouseY() : -1.0F;
		Canvas canvas = Painter.begin();
		if (this.classic) {
			CLASSIC.draw(canvas, PANORAMA, STAGE, View.clock(), x, y);
		} else {
			VIEW.draw(canvas, STAGE, View.clock(), x, y);
		}
		Painter.end();
		if (mouse) {
			this.spots.follow();
		}
	}

	@Override
	protected void mouseClicked(final int mouseX, final int mouseY, final int button) {
		if (button == 0 && !MistyLoading.shown()) {
			this.spots.click();
		}
	}

	/** Escape stays on the menu, as on the game's; the emote key opens the emote wheel over the modern one, which has you. */
	@Override
	protected void keyTyped(final char typed, final int key) {
		if (!MistyLoading.shown() && (this.classic || !Emotes.menuKey(this, key))) {
			this.spots.typed(typed, key);
		}
	}

	/** You, drawn by the game among what the view draws. */
	private static final class Stage implements MenuView.Host {
		/** The game draws a player a little smaller than its skin's sixteenths of a block. */
		private static final float PIXELS_IN_BLOCK = 16.0F / 0.9375F;
		private static final float BELT = 12.0F;
		/** How far your arms may reach on each side, in pixels of the skin. */
		private static final float REACH = 18.0F;
		/** Seen from a little above, in degrees. */
		private static final float TILT = 5.0F;
		private static final float DEGREES = (float)(180.0 / Math.PI);

		private final PlayerFigure figure = new PlayerFigure();

		Stage() {
			// spread, they would hide the whole menu
			this.figure.wings = false;
			this.figure.tilt = TILT;
		}

		@Override
		public void player(final float centerX, final float beltY, final float pixel, final float bodyYaw, final float headYaw, final float headPitch, final float wave) {
			if (without) {
				return;
			}
			float unit = 1.0F / Painter.pixels();
			// the view turns you to the right of the screen, the game to the left
			this.figure.bodyYaw = -bodyYaw * DEGREES;
			this.figure.headYaw = -headYaw * DEGREES;
			this.figure.headPitch = headPitch * DEGREES;
			Emotes.Playing emote = Emotes.playing();
			this.figure.emote = emote == null && wave >= 0.0F ? new Emotes.Playing(Emotes.GREET, wave) : emote;
			int reach = (int)Math.ceil(REACH * pixel * unit);
			int left = Math.round(centerX * unit) - reach;
			this.figure.draw(centerX * unit, (beltY + BELT * pixel) * unit, pixel * PIXELS_IN_BLOCK * unit,
				left, 0, left + 2 * reach, (int)Math.ceil(Minecraft.getMinecraft().displayHeight * unit));
		}

		@Override
		public void face(final float x, final float y, final float size) {
			SelfSkin.face(x, y, size);
		}
	}
}
