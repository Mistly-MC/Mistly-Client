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

package online.mistylauncher.legacy.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import online.mistylauncher.client.view.CornerView;
import online.mistylauncher.client.view.View;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.compat.Painter;
import online.mistylauncher.legacy.net.MistyNetwork;

/**
 * What Mistly adds to a menu of the game ({@link CornerView}): in the pause menu, its settings, its
 * conversations and the Mistly players on the same server as you, even in another game of the
 * network (a minigame while you are in the lobby); in the game's own main menu, the settings.
 * It is one button among those of the menu: the game draws it with them, and clicks it.
 */
public final class Corner extends GuiButton {
	private static final CornerView VIEW = new CornerView();
	private static final int ID = -7300;
	/** The list of players is asked again this often while the pause menu is open. */
	private static final long REFRESH_MS = 15_000;

	private static volatile List<MistyNetwork.Nearby> players = Collections.emptyList();
	private static long askedAt;
	private static boolean asking;

	private final Spots spots = new Spots(VIEW);
	private final boolean nearby;
	private List<MistyNetwork.Nearby> shown = Collections.emptyList();

	private Corner(final boolean nearby) {
		super(ID, 0, 0, 0, 0, "");
		this.nearby = nearby;
	}

	/** The corner of the pause menu, on the right. */
	public static Corner pause(final GuiScreen menu) {
		boolean nearby = !Minecraft.getMinecraft().isIntegratedServerRunning() && Config.get().nearbyList;
		VIEW.clear("Mistly", false);
		VIEW.button("message", I18n.format("misty.chats.title"), MistyNetwork::hasUnread, () -> open(new ConversationsScreen(null, menu)));
		VIEW.button("wardrobe", I18n.format("misty.wardrobe.title"), null, () -> open(new WardrobeScreen(menu)));
		settings(menu);
		if (nearby) {
			VIEW.players(I18n.format("misty.nearby.add"), I18n.format("misty.nearby.friend"), I18n.format("misty.nearby.sent"), player -> profile(menu, player), Corner::ask);
			refresh(true);
		}
		return new Corner(nearby);
	}

	/** The game's own title screen (Mistly's is off): the way to the settings. */
	public static Corner title(final GuiScreen menu) {
		VIEW.clear(null, false);
		settings(menu);
		return new Corner(false);
	}

	private static void settings(final GuiScreen menu) {
		VIEW.button("gear", I18n.format("misty.settings.title"), null, () -> open(new GridScreen(menu)));
	}

	private static void open(final GuiScreen screen) {
		Minecraft.getMinecraft().displayGuiScreen(screen);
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
		return players.stream().filter(one -> one.uuid.equals(player.id)).findFirst().orElse(null);
	}

	private static void profile(final GuiScreen menu, final CornerView.Player player) {
		MistyNetwork.Nearby one = at(player);
		if (one != null) {
			open(new ProfileScreen(one.uuid, one.name, menu));
		}
	}

	/** Asks this player to be your friend. */
	private static void ask(final CornerView.Player player) {
		MistyNetwork.Nearby one = at(player);
		if (one == null || one.friend || "sent".equals(one.pending)) {
			return;
		}
		MistyNetwork.requestFriend(one.uuid, status -> {
			if (status != null) {
				// shown at once; the next refresh brings what the site says
				List<MistyNetwork.Nearby> now = new ArrayList<>(players);
				int i = now.indexOf(one);
				if (i >= 0) {
					boolean friends = "accepted".equals(status) || "friends".equals(status);
					now.set(i, new MistyNetwork.Nearby(one.uuid, one.name, friends, friends ? "" : "sent"));
					players = Collections.unmodifiableList(now);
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
			rows.add(new CornerView.Player(player.uuid, player.name, player.friend, "sent".equals(player.pending)));
		}
		VIEW.players(rows, I18n.format("misty.nearby.title", now.size()));
	}

	// ── the button ──

	@Override
	public void drawButton(final Minecraft minecraft, final int mouseX, final int mouseY, final float partial) {
		if (this.nearby) {
			this.players();
		}
		VIEW.draw(Painter.begin(), Heads::head, View.clock(), Painter.mouseX(), Painter.mouseY());
		Painter.end();
		this.spots.follow();
	}

	@Override
	public boolean mousePressed(final Minecraft minecraft, final int mouseX, final int mouseY) {
		return this.spots.holds(Painter.mouseX(), Painter.mouseY());
	}

	/** What it was clicked on does its work (see the {@code GuiIngameMenuMixin}: the menu would take it for one of its own buttons). */
	public void press() {
		this.spots.click();
	}

	/** {@link Spots} has its own. */
	@Override
	public void playPressSound(final SoundHandler sounds) {
	}
}
