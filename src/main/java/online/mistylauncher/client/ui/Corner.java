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
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.compat.Painter;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.net.MistyNetwork;
import online.mistylauncher.client.view.CornerView;
import online.mistylauncher.client.view.View;

/**
 * What Mistly adds to a menu of the game ({@link CornerView}): in the pause menu, its settings, its
 * conversations and the Mistly players on the same server as you, even in another game of the
 * network (a minigame while you are in the lobby); in a modpack's own main menu, its screens.
 * It is a widget among those of the menu: the game draws it with them.
 */
public final class Corner extends AbstractWidget {
	private static final CornerView VIEW = new CornerView();
	/** The list of players is asked again this often while the pause menu is open. */
	private static final long REFRESH_MS = 15_000;

	private static volatile List<MistyNetwork.Nearby> players = List.of();
	private static long askedAt;
	private static boolean asking;

	private final Spots spots = new Spots();
	private final boolean nearby;
	private List<MistyNetwork.Nearby> shown = List.of();

	private Corner(final boolean nearby) {
		super(0, 0, 0, 0, Component.empty());
		this.nearby = nearby;
		this.active = false;
	}

	/** The corner of the pause menu, on the right; {@code nearby}: with the players of the server. */
	public static void pause(final Screen screen, final Consumer<AbstractWidget> add, final boolean nearby) {
		VIEW.clear("Mistly", false);
		conversations(screen);
		wardrobe(screen);
		settings(screen);
		if (online.mistylauncher.client.world.HostedWorld.available(net.minecraft.client.Minecraft.getInstance())) {
			VIEW.button("users", text("misty.world.title"), null, () -> Versions.setScreen(new WorldScreen(screen)));
		}
		if (nearby) {
			VIEW.players(text("misty.nearby.add"), text("misty.nearby.friend"), text("misty.nearby.sent"),
				player -> open(screen, player), Corner::ask);
			refresh(true);
		}
		put(new Corner(nearby), add);
	}

	/** The game's own title screen (Mistly's is off): the way to the settings. */
	public static void title(final Screen screen, final Consumer<AbstractWidget> add) {
		VIEW.clear(null, false);
		settings(screen);
		put(new Corner(false), add);
	}

	/**
	 * A modpack's own main menu (SkyBlock Enhanced…), shown instead of Mistly's: on the left, where
	 * such menus leave room.
	 */
	public static void modMenu(final Screen screen, final Consumer<AbstractWidget> add) {
		VIEW.clear(null, true);
		settings(screen);
		conversations(screen);
		wardrobe(screen);
		VIEW.button("news", text("misty.patchNotes.title"), null, () -> Versions.setScreen(new PatchNotesScreen(screen)));
		put(new Corner(false), add);
	}

	private static void settings(final Screen screen) {
		VIEW.button("gear", text("misty.settings.title"), null, () -> Versions.setScreen(new GridScreen(screen)));
	}

	private static void conversations(final Screen screen) {
		VIEW.button("message", text("misty.chats.title"), MistyNetwork::hasUnread, () -> Versions.setScreen(new ConversationsScreen(null, screen)));
	}

	private static void wardrobe(final Screen screen) {
		VIEW.button("wardrobe", text("misty.wardrobe.title"), null, () -> Versions.setScreen(new WardrobeScreen(screen)));
	}

	private static void put(final Corner corner, final Consumer<AbstractWidget> add) {
		add.accept(corner);
		corner.spots.put(VIEW, add);
	}

	private static String text(final String key, final Object... with) {
		return Component.translatable(key, with).getString();
	}

	// ── the players of the server ──

	private static void refresh(final boolean now) {
		long time = System.currentTimeMillis();
		if (asking || !now && time - askedAt < REFRESH_MS) {
			return;
		}
		asking = true;
		askedAt = time;
		MistyNetwork.nearby(found -> {
			players = found;
			asking = false;
		});
	}

	private static MistyNetwork.Nearby at(final CornerView.Player player) {
		return players.stream().filter(one -> one.uuid().equals(player.id)).findFirst().orElse(null);
	}

	private static void open(final Screen screen, final CornerView.Player player) {
		MistyNetwork.Nearby one = at(player);
		if (one != null) {
			Versions.setScreen(new ProfileScreen(one.uuid(), one.name(), screen));
		}
	}

	/** Asks this player to be your friend. */
	private static void ask(final CornerView.Player player) {
		MistyNetwork.Nearby one = at(player);
		if (one == null || one.friend() || "sent".equals(one.pending())) {
			return;
		}
		MistyNetwork.requestFriend(one.uuid(), status -> {
			if (status != null) {
				// shown at once; the next refresh brings what the site says
				List<MistyNetwork.Nearby> now = new ArrayList<>(players);
				int i = now.indexOf(one);
				if (i >= 0) {
					boolean friends = "accepted".equals(status) || "friends".equals(status);
					now.set(i, new MistyNetwork.Nearby(one.uuid(), one.name(), friends, friends ? "" : "sent"));
					players = List.copyOf(now);
				}
			}
		});
	}

	private void players() {
		refresh(false);
		List<MistyNetwork.Nearby> now = players;
		if (now == this.shown) {
			return;
		}
		this.shown = now;
		List<CornerView.Player> rows = new ArrayList<>();
		for (MistyNetwork.Nearby player : now) {
			rows.add(new CornerView.Player(player.uuid(), player.name(), player.friend(), "sent".equals(player.pending())));
		}
		VIEW.players(rows, text("misty.nearby.title", now.size()));
	}

	// ── the widget ──

	@Override
	protected void extractWidgetRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		if (this.nearby) {
			this.players();
		}
		VIEW.draw(Painter.begin(graphics), Heads::head, View.clock(), Painter.mouseX(), Painter.mouseY());
		Painter.end();
		this.spots.follow();
	}

	@Override
	protected void updateWidgetNarration(final NarrationElementOutput output) {
	}
}
