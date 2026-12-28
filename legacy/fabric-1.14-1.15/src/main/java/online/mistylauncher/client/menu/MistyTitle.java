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

package online.mistylauncher.client.menu;

import com.mojang.blaze3d.platform.Window;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import online.mistylauncher.client.compat.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
//? if >=1.15 {
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
//?}
import net.minecraft.client.gui.screens.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.LanguageSelectScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.AccountSwitcher;
import online.mistylauncher.client.compat.Painter;
import online.mistylauncher.client.compat.Pictures;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.cosmetics.Extras;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.features.Emotes;
import online.mistylauncher.client.features.Java4Shell;
import online.mistylauncher.client.net.Chat;
import online.mistylauncher.client.net.MistyNetwork;
import online.mistylauncher.client.ui.ConversationsScreen;
import online.mistylauncher.client.ui.GridScreen;
import online.mistylauncher.client.ui.ModsScreen;
import online.mistylauncher.client.ui.PatchNotesScreen;
import online.mistylauncher.client.ui.PlayerFigure;
import online.mistylauncher.client.ui.PlayerPreview;
import online.mistylauncher.client.ui.Spots;
import online.mistylauncher.client.ui.WardrobeScreen;
import online.mistylauncher.client.view.ClassicView;
import online.mistylauncher.client.view.MenuView;
import online.mistylauncher.client.view.Panorama;
import online.mistylauncher.client.view.View;
import org.jspecify.annotations.Nullable;

/**
 * The Mistly main menu in the game, the modern one ({@link MenuView}) or the classic one
 * ({@link ClassicView}): what its entries open, its texts, and you in 3D. The title screen stays the
 * game's own (everything that opens it keeps working): only its widgets and its drawing are replaced.
 */
public final class MistyTitle {
	// its translation came in 1.20.2
	private static final Component COPYRIGHT = new net.minecraft.network.chat.TextComponent("Copyright Mojang AB. Do not distribute!");
	private static final java.net.URI ACCOUNT = java.net.URI.create("https://id.mistly.cc");
	/** The buttons on a modpack's own menu. */
	private static final int ICON = 20;

	private static final MenuView VIEW = new MenuView(MistyLoading.VIEW);
	private static final ClassicView CLASSIC = new ClassicView(MistyLoading.VIEW);
	/** Behind the classic menu, and behind the game's own menus with it. */
	private static final Panorama PANORAMA = new Panorama(Pictures::open);
	/** Which of the two menus has its buttons on the screen. */
	private static boolean classic;
	private static final Spots SPOTS = new Spots();
	private static final Stage STAGE = new Stage();

	/** The line under Mistly Network, made again only when what it says changes. */
	private static String friends = "";
	private static int friendsSaid;
	private static final int OFFLINE = -1;
	private static final int CONNECTING = -2;
	private static final int UNSAID = -3;

	private MistyTitle() {
	}

	/** Puts the menu on a screen. {@code multiplayerDisabled}: why multiplayer is off, null when it is on. */
	public static void init(final Screen screen, final @Nullable Component multiplayerDisabled, final Consumer<AbstractWidget> add) {
		String off = multiplayerDisabled == null ? null : multiplayerDisabled.getString();
		friendsSaid = UNSAID;
		classic = MistyClient.config().classicMenu;
		if (classic) {
			classic(screen, off);
		} else {
			modern(screen, off);
		}
		SPOTS.put(classic ? CLASSIC : VIEW, add);
	}

	/** The other menu was chosen since: the screen puts its buttons again before it draws. */
	public static boolean stale() {
		return classic != MistyClient.config().classicMenu;
	}

	/** Chooses one of the two menus. */
	public static void choose(final boolean classic) {
		MistyClient.config().classicMenu = classic;
		enter();
	}

	private static Runnable chosen(final boolean classic) {
		return () -> {
			choose(classic);
			MistyClient.config().save();
		};
	}

	private static void modern(final Screen screen, final @Nullable String off) {
		Minecraft minecraft = Minecraft.getInstance();
		VIEW.clear();
		VIEW.entry("user", text("menu.singleplayer"), text("misty.title.singleplayer"), null, () -> Versions.setScreen(new SelectWorldScreen(screen)));
		VIEW.entry("users", text("menu.multiplayer"), text("misty.title.multiplayer"), off, () -> multiplayer(screen));
		// Realms does not run on these versions: the mods in its place (Mod Menu's list, or Mistly's)
		VIEW.entry("mods", text("misty.title.mods"), text("misty.title.mods.text"), null, () -> Versions.setScreen(ModsScreen.open(screen)));
		VIEW.entry("options", text("menu.options"), text("misty.title.options"), null, () -> Versions.setScreen(Versions.options(screen)));
		VIEW.entry("power", text("misty.menu.quit"), text("misty.title.quit"), null, minecraft::stop);

		VIEW.cards(MistyTitle::friends, MistyNetwork::signedIn, MistyNetwork::hasUnread, () -> Versions.setScreen(new ConversationsScreen(null, screen)),
			text("misty.menu.account"), MistyTitle::account);
		Runnable wardrobe = () -> Versions.setScreen(new WardrobeScreen(screen));
		VIEW.you(minecraft.getUser().getName(), false, wardrobe, text("misty.wardrobe.open"), wardrobe);
		VIEW.tool("news", text("misty.patchNotes.title"), () -> Versions.setScreen(new PatchNotesScreen(screen)));
		VIEW.tool("language", text("options.language"), () -> Versions.setScreen(new LanguageSelectScreen(screen, minecraft.options, minecraft.getLanguageManager())));
		VIEW.tool("accessibility", text("options.accessibility"), () -> Versions.setScreen(new AccessibilityOptionsScreen(screen, minecraft.options)));
		// where the classic menu has the one that leads back: never over its "Quit"
		VIEW.tool("classic", text("misty.menu.classic"), chosen(true));
		VIEW.tool("gear", text("misty.settings.title"), () -> Versions.setScreen(new GridScreen(screen)));
		// the copyright line, which opens the credits: Mojang asks for it on every title screen
		VIEW.foot(versions(), COPYRIGHT.getString(), () -> Versions.setScreen(new net.minecraft.client.gui.screens.WinScreen(false, () -> Versions.setScreen(screen))), warning());
	}

	private static void classic(final Screen screen, final @Nullable String off) {
		Minecraft minecraft = Minecraft.getInstance();
		CLASSIC.clear();
		CLASSIC.button(text("menu.singleplayer"), null, () -> Versions.setScreen(new SelectWorldScreen(screen)));
		CLASSIC.button(text("menu.multiplayer"), off, () -> multiplayer(screen));
		CLASSIC.small("gear", text("misty.settings.title"), () -> Versions.setScreen(new GridScreen(screen)));
		Runnable wardrobe = () -> Versions.setScreen(new WardrobeScreen(screen));
		CLASSIC.small("wardrobe", text("misty.wardrobe.title"), wardrobe);
		CLASSIC.small("mods", text("misty.title.mods"), () -> Versions.setScreen(ModsScreen.open(screen)));
		CLASSIC.small("news", text("misty.patchNotes.title"), () -> Versions.setScreen(new PatchNotesScreen(screen)));
		CLASSIC.small("options", text("menu.options"), () -> Versions.setScreen(Versions.options(screen)));
		CLASSIC.small("language", text("options.language"), () -> Versions.setScreen(new LanguageSelectScreen(screen, minecraft.options, minecraft.getLanguageManager())));
		CLASSIC.small("accessibility", text("options.accessibility"), () -> Versions.setScreen(new AccessibilityOptionsScreen(screen, minecraft.options)));
		CLASSIC.corner("modern", text("misty.menu.modern"), chosen(false));
		CLASSIC.corner("close", text("misty.menu.quit"), minecraft::stop);
		CLASSIC.you(minecraft.getUser().getName(), false, wardrobe, MistyTitle::account);
		CLASSIC.network(MistyTitle::friends, MistyNetwork::signedIn, MistyNetwork::hasUnread, () -> Versions.setScreen(new ConversationsScreen(null, screen)));
		CLASSIC.foot(versions(), COPYRIGHT.getString(), () -> Versions.setScreen(new net.minecraft.client.gui.screens.WinScreen(false, () -> Versions.setScreen(screen))), warning());
	}

	private static void multiplayer(final Screen screen) {
		//? if >=1.15 {
		Versions.setScreen(Minecraft.getInstance().options.skipMultiplayerWarning ? new JoinMultiplayerScreen(screen) : new SafetyScreen(screen));
		//?} else {
		/*Versions.setScreen(new JoinMultiplayerScreen(screen));
		*///?}
	}

	private static String versions() {
		return "Mistly Client " + MistyClient.version() + " · Minecraft " + Versions.minecraftVersion();
	}

	private static @Nullable String warning() {
		return Java4Shell.exposed() ? text("misty.java4shell.banner") : null;
	}

	/** A text of the game or of the mod, without the dots that end some of the game's ("Options..."). */
	private static String text(final String key) {
		String text = new net.minecraft.network.chat.TranslatableComponent(key).getString();
		int end = text.length();
		while (end > 0 && (text.charAt(end - 1) == '.' || text.charAt(end - 1) == '…')) {
			end--;
		}
		return text.substring(0, end);
	}

	/** The page of the player's Mist ID. */
	public static void account() {
		Versions.openUri(ACCOUNT);
	}

	/** What is said next to Mistly Network: how many friends are online, or why nobody is. */
	public static String friends() {
		int say = MistyNetwork.signedIn() ? 0 : MistyNetwork.signingIn() ? CONNECTING : OFFLINE;
		if (say == 0) {
			List<Chat.Friend> all = MistyNetwork.friends();
			for (int i = 0; i < all.size(); i++) {
				if (all.get(i).online()) {
					say++;
				}
			}
		}
		if (say != friendsSaid) {
			friendsSaid = say;
			friends = (switch (say) {
				case OFFLINE -> new net.minecraft.network.chat.TranslatableComponent("misty.menu.offline");
				case CONNECTING -> new net.minecraft.network.chat.TranslatableComponent("misty.menu.connecting");
				case 0 -> new net.minecraft.network.chat.TranslatableComponent("misty.menu.friends.none");
				case 1 -> new net.minecraft.network.chat.TranslatableComponent("misty.menu.friends.one");
				default -> new net.minecraft.network.chat.TranslatableComponent("misty.menu.friends", say);
			}).getString();
		}
		return friends;
	}

	/** The loading is over: its logo dives into the menu's clouds, or goes to its place in the classic one. */
	public static void dive() {
		if (MistyClient.config().classicMenu) {
			CLASSIC.land(View.clock());
		} else {
			VIEW.dive(View.clock());
		}
	}

	/** The menu opens on its own, back from a world. */
	public static void enter() {
		if (MistyClient.config().classicMenu) {
			CLASSIC.enter(View.clock());
		} else {
			VIEW.enter(View.clock());
		}
	}

	/** You are in the menu: the modern one. */
	public static boolean hasYou() {
		return !classic;
	}

	// ── the panorama of the classic menu ──

	/** The game has loaded: the panorama is made while its logo still shows. */
	static void prepare(final Canvas canvas) {
		if (MistyClient.config().classicMenu) {
			PANORAMA.prepare(canvas);
		}
	}

	/** The game's pictures were loaded again. */
	static void reloaded() {
		PANORAMA.forget();
	}

	/** Behind the game's own menus. */
	static void panorama(final Canvas canvas) {
		PANORAMA.draw(canvas, View.clock(), true);
	}

	/** You are not drawn in the menu: the panel over it shows you already. */
	public static boolean without;

	/** Draws the menu. {@code mouseX} is under 0 when the mouse is not for it (the emote wheel is open over it). */
	public static void draw(final Screen screen, final GuiGraphics graphics, final int mouseX) {
		STAGE.graphics = graphics;
		boolean mouse = mouseX >= 0;
		float x = mouse ? Painter.mouseX() : -1.0F;
		float y = mouse ? Painter.mouseY() : -1.0F;
		Canvas canvas = Painter.begin(graphics);
		if (classic) {
			CLASSIC.draw(canvas, PANORAMA, STAGE, View.clock(), x, y);
		} else {
			VIEW.draw(canvas, STAGE, View.clock(), x, y);
		}
		Painter.end();
		STAGE.graphics = null;
		SPOTS.follow();
		// In-Game Account Switcher's button: next to the small buttons of the corner (its account line hidden)
		if (classic) {
			AccountSwitcher.place(screen, Math.round((CLASSIC.cornerRight() + 10.0F) * Painter.unit()), Math.round(ClassicView.TOP_MIDDLE * Painter.unit()) - ICON / 2);
		} else {
			AccountSwitcher.place(screen, Math.round((VIEW.toolsLeft() - 10.0F) * Painter.unit()) - ICON, Math.round(MenuView.TOOLS_MIDDLE * Painter.unit()) - ICON / 2);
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
		private @Nullable GuiGraphics graphics;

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
			Window window = Minecraft.getInstance().getWindow();
			float unit = (float)(1.0 / window.getGuiScale());
			// the view turns you to the right of the screen, the game to the left
			this.figure.bodyYaw = -bodyYaw * DEGREES;
			this.figure.headYaw = -headYaw * DEGREES;
			this.figure.headPitch = headPitch * DEGREES;
			Emotes.Playing emote = Emotes.playing();
			this.figure.emote = emote == null && wave >= 0.0F ? new Emotes.Playing(Emotes.GREET, wave) : emote;
			// always as wide: the game keeps the picture it draws you in
			int reach = (int)Math.ceil(REACH * pixel * unit);
			int left = Math.round(centerX * unit) - reach;
			this.figure.draw(this.graphics, Extras.outfit(), centerX * unit, (beltY + BELT * pixel) * unit, pixel * PIXELS_IN_BLOCK * unit,
				left, 0, left + 2 * reach, window.getGuiScaledHeight());
		}

		@Override
		public void face(final float x, final float y, final float size) {
			PlayerPreview.face(this.graphics, x, y, size);
		}
	}
}
