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
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import online.mistylauncher.legacy.net.MistyNetwork;

/**
 * The Mistly players on the same server as you, under the Mistly buttons of the pause menu, even
 * in another game of the network (a minigame while you are in the lobby): a click on one opens
 * their profile, the "+" asks them to be your friend.
 */
public final class NearbyPanel {
	private static final int MAX_ROWS = 8;
	private static final int ROW = 16;
	private static final int TITLE = 12;
	/** The list is asked again this often while the pause menu is open. */
	private static final long REFRESH_MS = 15_000;

	private static volatile List<MistyNetwork.Nearby> players = Collections.emptyList();
	private static long askedAt;
	private static boolean asking;

	private NearbyPanel() {
	}

	/** Adds the panel's rows to the pause menu, under {@code top}, at the right edge. */
	public static void add(final GuiScreen menu, final List<GuiButton> buttons, final int right, final int top, final int width) {
		refresh(true);
		for (int i = 0; i < MAX_ROWS; i++) {
			int y = top + TITLE + i * (ROW + 2);
			buttons.add(new Row(right - width, y, width - ROW - 2, i, menu));
			buttons.add(new Add(right - ROW, y, i));
		}
	}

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

	private static MistyNetwork.Nearby at(final int index) {
		List<MistyNetwork.Nearby> list = players;
		return index < list.size() ? list.get(index) : null;
	}

	/** One player: head and name; a click opens the profile. The first row writes the title above. */
	private static final class Row extends MistyButton {
		private final int index;

		Row(final int x, final int y, final int width, final int index, final GuiScreen menu) {
			super(x, y, width, ROW, "", () -> {
				MistyNetwork.Nearby player = at(index);
				if (player != null) {
					Minecraft.getMinecraft().displayGuiScreen(new ProfileScreen(player.uuid, player.name, menu));
				}
			});
			this.index = index;
		}

		@Override
		protected void drawContents(final int mouseX, final int mouseY) {
			if (this.index == 0) {
				refresh(false);
			}
			MistyNetwork.Nearby player = at(this.index);
			this.enabled = player != null;
			if (player == null) {
				return;
			}
			int x = this.xPosition;
			int y = this.yPosition;
			if (this.index == 0) {
				Ui.text(I18n.format("misty.nearby.title", players.size()), x, y - TITLE + 2, Ui.MUTED);
			}
			boolean hot = this.field_146123_n;
			Ui.card(x, y, this.width, ROW, hot ? Ui.GLASS_HOVER : Ui.GLASS, hot ? Ui.alpha(Ui.ACCENT, 0.6F) : Ui.BORDER);
			Heads.draw(player.uuid, player.name, x + 2, y + 2, ROW - 4);
			Ui.text(player.name, x + ROW + 2, y + (ROW - 8) / 2, player.friend ? 0xFF7BE08A : Ui.TEXT);
		}
	}

	/** The "+" of a row: asks the player to be your friend ("✓" a friend, "…" asked). */
	private static final class Add extends MistyButton {
		private final int index;

		Add(final int x, final int y, final int index) {
			super(x, y, ROW, ROW, "+", () -> befriend(index));
			this.index = index;
		}

		@Override
		protected void drawContents(final int mouseX, final int mouseY) {
			MistyNetwork.Nearby player = at(this.index);
			this.enabled = player != null && !player.friend && !"sent".equals(player.pending);
			if (player == null) {
				return;
			}
			boolean open = this.enabled;
			boolean hot = open && this.field_146123_n;
			int x = this.xPosition;
			int y = this.yPosition;
			Ui.card(x, y, ROW, ROW, hot ? Ui.FILL_HOVER : open ? Ui.FILL : Ui.GLASS, Ui.BORDER);
			String mark = player.friend ? "\u2714" : "sent".equals(player.pending) ? "..." : "+";
			Ui.centered(mark, x + ROW / 2, y + (ROW - 8) / 2, open ? Ui.INK : player.friend ? 0xFF7BE08A : Ui.MUTED);
		}
	}

	private static void befriend(final int index) {
		final MistyNetwork.Nearby player = at(index);
		if (player == null || player.friend || "sent".equals(player.pending)) {
			return;
		}
		MistyNetwork.requestFriend(player.uuid, status -> {
			if (status != null) {
				// shown at once; the next refresh brings what the site says
				List<MistyNetwork.Nearby> now = new ArrayList<MistyNetwork.Nearby>(players);
				int i = now.indexOf(player);
				if (i >= 0) {
					boolean friends = "accepted".equals(status) || "friends".equals(status);
					now.set(i, new MistyNetwork.Nearby(player.uuid, player.name, friends, friends ? "" : "sent"));
					players = Collections.unmodifiableList(now);
				}
			}
		});
	}
}
