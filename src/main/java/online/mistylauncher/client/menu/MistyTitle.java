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
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.CreditsAndAttributionScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.AccountSwitcher;
import online.mistylauncher.client.compat.Painter;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.cosmetics.Extras;
import online.mistylauncher.client.features.Emotes;
import online.mistylauncher.client.features.Java4Shell;
import online.mistylauncher.client.net.Chat;
import online.mistylauncher.client.net.LauncherAccounts;
import online.mistylauncher.client.net.MistyNetwork;
import online.mistylauncher.client.ui.AccountsScreen;
import online.mistylauncher.client.ui.ConversationsScreen;
import online.mistylauncher.client.ui.GridScreen;
import online.mistylauncher.client.ui.ModsScreen;
import online.mistylauncher.client.ui.PatchNotesScreen;
import online.mistylauncher.client.ui.PlayerFigure;
import online.mistylauncher.client.ui.PlayerPreview;
import online.mistylauncher.client.ui.Spots;
import online.mistylauncher.client.ui.WardrobeScreen;
import online.mistylauncher.client.view.MenuView;
import online.mistylauncher.client.view.Spot;
import online.mistylauncher.client.view.View;
import org.jspecify.annotations.Nullable;

/**
 * The Mistly main menu ({@link MenuView}) in the game: what its entries open, its texts, and you in
 * 3D. The game's title screen and {@link MistyMenuScreen} show the same one, so that going from one
 * to the other does not show.
 */
public final class MistyTitle {
	// its translation came in 1.20.2
	//? if >=1.20.2 {
	private static final Component COPYRIGHT = Component.translatable("title.credits");
	//?} else {
	/*private static final Component COPYRIGHT = Component.literal("Copyright Mojang AB. Do not distribute!");
	*///?}
	private static final java.net.URI ACCOUNT = java.net.URI.create("https://id.mistly.cc");
	/** The Minecraft versions Realms runs on (only the latest release's): Realms shows there, Mods elsewhere. */
	private static final java.util.Set<String> REALMS = java.util.Set.of("26.2");
	/** The buttons on a modpack's own menu. */
	private static final int ICON = 20;

	private static final MenuView VIEW = new MenuView(MistyLoading.VIEW);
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
		Minecraft minecraft = Minecraft.getInstance();
		String off = multiplayerDisabled == null ? null : multiplayerDisabled.getString();
		VIEW.clear();
		VIEW.entry("user", text("menu.singleplayer"), text("misty.title.singleplayer"), null, () -> Versions.setScreen(new SelectWorldScreen(screen)));
		VIEW.entry("users", text("menu.multiplayer"), text("misty.title.multiplayer"), off, () -> {
			Screen next = minecraft.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(screen) : new SafetyScreen(screen);
			Versions.setScreen(next);
		});
		// Realms on the version Realms runs on; elsewhere the mods in its place: the loader's list
		// (NeoForge, Forge, Mod Menu) or Mistly's
		if (REALMS.contains(Versions.minecraftVersion())) {
			VIEW.entry("server", text("menu.online"), text("misty.title.realms"), off, () -> Versions.setScreen(new com.mojang.realmsclient.RealmsMainScreen(screen)));
		} else {
			VIEW.entry("mods", text("misty.title.mods"), text("misty.title.mods.text"), null, () -> Versions.setScreen(ModsScreen.open(screen)));
		}
		named("menu.options", VIEW.entry("options", text("menu.options"), text("misty.title.options"), null, () -> Versions.setScreen(Versions.options(screen))));
		named("menu.quit", VIEW.entry("power", text("misty.menu.quit"), text("misty.title.quit"), null, minecraft::stop));

		friendsSaid = UNSAID;
		VIEW.cards(MistyTitle::friends, MistyNetwork::signedIn, MistyNetwork::hasUnread, () -> Versions.setScreen(new ConversationsScreen(null, screen)),
			text("misty.menu.account"), MistyTitle::account);
		// your name: another account, with the launcher's (26.1 and later, started by the launcher)
		boolean accounts = LauncherAccounts.available();
		Runnable wardrobe = () -> Versions.setScreen(new WardrobeScreen(screen));
		VIEW.you(minecraft.getUser().getName(), accounts, accounts ? () -> AccountsScreen.open(screen) : wardrobe, text("misty.wardrobe.open"), wardrobe);
		VIEW.tool("news", text("misty.patchNotes.title"), () -> Versions.setScreen(new PatchNotesScreen(screen)));
		named("options.language", VIEW.tool("language", text("options.language"), () -> Versions.setScreen(new LanguageSelectScreen(screen, minecraft.options, minecraft.getLanguageManager()))));
		named("options.accessibility", VIEW.tool("accessibility", text("options.accessibility"), () -> Versions.setScreen(new AccessibilityOptionsScreen(screen, minecraft.options))));
		VIEW.tool("gear", text("misty.settings.title"), () -> Versions.setScreen(new GridScreen(screen)));
		// the copyright line, which opens the credits: Mojang asks for it on every title screen
		VIEW.foot("Mistly Client " + MistyClient.version() + " · Minecraft " + Versions.minecraftVersion(), COPYRIGHT.getString(),
			() -> Versions.setScreen(new CreditsAndAttributionScreen(screen)), Java4Shell.exposed() ? text("misty.java4shell.banner") : null);
		SPOTS.put(VIEW, add);
	}

	/**
	 * Gives a button the whole name it has in the game: other mods look for the buttons of the title
	 * screen by it, and Controlify stops the game when "Quit Game" or "Options..." is not there.
	 */
	private static void named(final String key, final Spot button) {
		button.said = Component.translatable(key).getString();
	}

	/** A text of the game or of the mod, without the dots that end some of the game's ("Options..."). */
	private static String text(final String key) {
		String text = Component.translatable(key).getString();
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
				case OFFLINE -> Component.translatable("misty.menu.offline");
				case CONNECTING -> Component.translatable("misty.menu.connecting");
				case 0 -> Component.translatable("misty.menu.friends.none");
				case 1 -> Component.translatable("misty.menu.friends.one");
				default -> Component.translatable("misty.menu.friends", say);
			}).getString();
		}
		return friends;
	}

	/** The loading is over: its logo dives into the menu's clouds. */
	public static void dive() {
		VIEW.dive(View.clock());
	}

	/** The menu opens on its own, back from a world. */
	public static void enter() {
		VIEW.enter(View.clock());
	}

	/** You are not drawn in the menu: the panel over it shows you already. */
	public static boolean without;

	/** Draws the menu. {@code mouseX} is under 0 when the mouse is not for it (the emote wheel is open over it). */
	public static void draw(final Screen screen, final GuiGraphicsExtractor graphics, final int mouseX) {
		STAGE.graphics = graphics;
		boolean mouse = mouseX >= 0;
		VIEW.draw(Painter.begin(graphics), STAGE, View.clock(), mouse ? Painter.mouseX() : -1.0F, mouse ? Painter.mouseY() : -1.0F);
		Painter.end();
		STAGE.graphics = null;
		SPOTS.follow();
		// In-Game Account Switcher's button: next to the small buttons of the corner (its account line hidden)
		AccountSwitcher.place(screen, Math.round((VIEW.toolsLeft() - 10.0F) * Painter.unit()) - ICON, Math.round(MenuView.TOOLS_MIDDLE * Painter.unit()) - ICON / 2);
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
		private @Nullable GuiGraphicsExtractor graphics;

		Stage() {
			// spread, they would hide the whole menu
			this.figure.wings = false;
			this.figure.tilt = TILT;
		}

		@Override
		public boolean ready() {
			return this.figure.ready();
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
