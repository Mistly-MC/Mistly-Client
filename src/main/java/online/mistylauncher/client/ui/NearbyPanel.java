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

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.net.MistyNetwork;

/**
 * The Mistly players on the same server as you, under the Mistly buttons of the pause menu, even
 * in another game of the network (a minigame while you are in the lobby): a click on one opens
 * their profile, the "+" asks them to be your friend.
 */
public final class NearbyPanel {
	/** At most this many rows (the others are on the site's list only). */
	private static final int MAX_ROWS = 8;
	private static final int ROW = 16;
	private static final int TITLE = 12;
	/** The list is asked again this often while the pause menu is open. */
	private static final long REFRESH_MS = 15_000;

	private static volatile List<MistyNetwork.Nearby> players = List.of();
	private static long askedAt;
	private static boolean asking;

	private NearbyPanel() {
	}

	/** Adds the panel's rows to the pause menu, under {@code top}, at the right edge. */
	public static void add(final Screen screen, final java.util.function.Consumer<AbstractButton> adder, final int right, final int top, final int width) {
		refresh(true);
		for (int i = 0; i < MAX_ROWS; i++) {
			int y = top + TITLE + i * (ROW + 2);
			adder.accept(new Row(right - width, y, width - ROW - 2, i, screen));
			adder.accept(new Add(right - ROW, y, i));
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
	private static final class Row extends AbstractButton {
		private final int index;
		private final Screen screen;

		Row(final int x, final int y, final int width, final int index, final Screen screen) {
			super(x, y, width, ROW, Component.empty());
			this.index = index;
			this.screen = screen;
		}

		@Override
		public void onPress(final InputWithModifiers input) {
			MistyNetwork.Nearby player = at(this.index);
			if (player != null) {
				Versions.setScreen(new ProfileScreen(player.uuid(), player.name(), this.screen));
			}
		}

		@Override
		protected void extractContents(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
			if (this.index == 0) {
				refresh(false);
			}
			MistyNetwork.Nearby player = at(this.index);
			if (player == null) {
				return;
			}
			var font = Minecraft.getInstance().font;
			int x = this.getX();
			int y = this.getY();
			if (this.index == 0) {
				graphics.text(font, Component.translatable("misty.nearby.title", players.size()), x, y - TITLE + 1, Ui.MUTED, true);
			}
			boolean hot = this.isHoveredOrFocused();
			Ui.card(graphics, x, y, this.getWidth(), ROW, hot ? Ui.GLASS_HOVER : Ui.GLASS, hot ? Ui.alpha(Ui.ACCENT, 0.6F) : Ui.BORDER);
			Heads.draw(graphics, player.uuid(), player.name(), x + 2, y + 2, ROW - 4);
			graphics.text(font, Component.literal(player.name()), x + ROW + 2, y + (ROW - 8) / 2, player.friend() ? 0xFF7BE08A : Ui.TEXT, false);
		}

		@Override
		protected void updateWidgetNarration(final NarrationElementOutput output) {
			this.defaultButtonNarrationText(output);
		}
	}

	/** The "+" of a row: asks the player to be your friend ("✓" a friend, "…" asked). */
	private static final class Add extends AbstractButton {
		private final int index;

		Add(final int x, final int y, final int index) {
			super(x, y, ROW, ROW, Component.translatable("misty.nearby.add"));
			this.index = index;
		}

		@Override
		public void onPress(final InputWithModifiers input) {
			MistyNetwork.Nearby player = at(this.index);
			if (player == null || player.friend() || "sent".equals(player.pending())) {
				return;
			}
			MistyNetwork.requestFriend(player.uuid(), status -> {
				if (status != null) {
					// shown at once; the next refresh brings what the site says
					List<MistyNetwork.Nearby> now = new java.util.ArrayList<>(players);
					int i = now.indexOf(player);
					if (i >= 0) {
						boolean friends = "accepted".equals(status) || "friends".equals(status);
						now.set(i, new MistyNetwork.Nearby(player.uuid(), player.name(), friends, friends ? "" : "sent"));
						players = List.copyOf(now);
					}
				}
			});
		}

		@Override
		protected void extractContents(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
			MistyNetwork.Nearby player = at(this.index);
			if (player == null) {
				return;
			}
			var font = Minecraft.getInstance().font;
			boolean open = !player.friend() && !"sent".equals(player.pending());
			boolean hot = open && this.isHoveredOrFocused();
			int x = this.getX();
			int y = this.getY();
			Ui.card(graphics, x, y, ROW, ROW, hot ? Ui.FILL_HOVER : open ? Ui.FILL : Ui.GLASS, Ui.BORDER);
			String mark = player.friend() ? "✓" : "sent".equals(player.pending()) ? "…" : "+";
			Ui.centered(graphics, font, Component.literal(mark), x + ROW / 2, y + (ROW - 8) / 2, open ? Ui.INK : player.friend() ? 0xFF7BE08A : Ui.MUTED);
			if (this.isHovered()) {
				String tip = player.friend() ? "misty.nearby.friend" : "sent".equals(player.pending()) ? "misty.nearby.sent" : "misty.nearby.add";
				Versions.tooltip(this, Component.translatable(tip));
			}
		}

		@Override
		protected void updateWidgetNarration(final NarrationElementOutput output) {
			this.defaultButtonNarrationText(output);
		}
	}
}
