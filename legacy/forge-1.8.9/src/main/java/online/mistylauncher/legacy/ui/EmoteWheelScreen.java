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

import net.minecraft.client.gui.GuiScreen;
import online.mistylauncher.legacy.Keys;
import online.mistylauncher.legacy.features.Emotes;
import org.lwjgl.input.Keyboard;

/**
 * The emote wheel, as in the Fabric versions: the emotes around the middle of the screen, the
 * one in the mouse's direction picked. Held key (B by default): released, it plays the picked
 * emote; a short press keeps the wheel open, to click one. Escape or a right click closes it. The
 * game goes on behind it; in a menu (the title screen, the wardrobe), the menu stays behind it and
 * your player there plays it.
 */
public final class EmoteWheelScreen extends MistyScreen {
	private static final int RADIUS = 66;
	private static final int CARD_WIDTH = 74;
	private static final int CARD_HEIGHT = 20;
	/** Around the middle, no emote is picked. */
	private static final int DEAD_ZONE = 16;
	private static final long OPENING_MS = 140;

	private final long openedAt = System.currentTimeMillis();
	/** The emote in the mouse's direction (-1: none). */
	private int picked = -1;
	/** The key that opened it is still held (released: it plays the picked emote). */
	private boolean held = true;

	/** {@code parent}: the menu it opens over (null: in game). */
	public EmoteWheelScreen(final GuiScreen parent) {
		super(parent);
	}

	@Override
	protected float veil() {
		return 0.25F;
	}

	@Override
	public void drawScreen(final int mouseX, final int mouseY, final float partialTicks) {
		if (this.parent != null) {
			// over a menu: the menu as it is (its player plays the emote once picked), a little veiled
			this.parent.drawScreen(-1, -1, partialTicks);
			// its player preview is drawn in depth: the wheel would go behind it
			org.lwjgl.opengl.GL11.glClear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT);
			Ui.fill(0, 0, this.width, this.height, Ui.alpha(Ui.INK, 0.35F));
		} else {
			Ui.fill(0, 0, this.width, this.height, Ui.alpha(Ui.INK, this.veil()));
		}
		int key = Keys.EMOTES.getKeyCode();
		if (this.held && (key <= 0 || !Keyboard.isKeyDown(key))) {
			this.held = false;
			if (this.picked >= 0) {
				this.play();
				return;
			}
		}

		int centerX = this.width / 2;
		int centerY = this.height / 2;
		this.picked = this.pickedAt(mouseX - centerX, mouseY - centerY);
		// opening: the emotes slide out from the middle
		float t = Math.min(1.0F, Math.max(0.0F, (System.currentTimeMillis() - this.openedAt) / (float)OPENING_MS));
		float radius = RADIUS * (0.55F + 0.45F * (1.0F - (1.0F - t) * (1.0F - t)));

		// a dotted line from the middle to the picked emote
		if (this.picked >= 0) {
			double angle = angle(this.picked);
			for (int d = 12; d < radius - 12; d += 4) {
				int x = centerX + (int)Math.round(Math.cos(angle) * d);
				int y = centerY + (int)Math.round(Math.sin(angle) * d);
				Ui.fill(x - 1, y - 1, x + 1, y + 1, Ui.alpha(Emotes.COLORS[this.picked], 0.8F));
			}
		}

		for (int i = 0; i < Emotes.IDS.length; i++) {
			double angle = angle(i);
			int x = centerX + (int)Math.round(Math.cos(angle) * radius) - CARD_WIDTH / 2;
			int y = centerY + (int)Math.round(Math.sin(angle) * radius) - CARD_HEIGHT / 2;
			boolean on = i == this.picked;
			Ui.card(x, y, CARD_WIDTH, CARD_HEIGHT, on ? Ui.GLASS_HOVER : Ui.GLASS, on ? Emotes.COLORS[i] : Ui.BORDER);
			Ui.fill(x + 6, y + 8, x + 10, y + 12, Emotes.COLORS[i]);
			String name = Emotes.name(i);
			Ui.text(name, x + 14 + (CARD_WIDTH - 18 - Ui.width(name)) / 2, y + 6, on ? Ui.TEXT : Ui.MUTED);
		}

		// the middle: the picked emote's colour, or the accent
		Ui.card(centerX - 22, centerY - 10, 44, 20, Ui.SURFACE, this.picked >= 0 ? Emotes.COLORS[this.picked] : Ui.BORDER);
		int dot = this.picked >= 0 ? Emotes.COLORS[this.picked] : Ui.ACCENT;
		Ui.fill(centerX - 1, centerY - 4, centerX + 1, centerY + 4, dot);
		Ui.fill(centerX - 4, centerY - 1, centerX + 4, centerY + 1, dot);

		// how to use it, above the wheel
		String hint = net.minecraft.client.resources.I18n.format("misty.emote.hint", key > 0 ? Keyboard.getKeyName(key) : "B");
		int hintWidth = Ui.width(hint) + 12;
		int hintY = Math.max(2, centerY - RADIUS - CARD_HEIGHT / 2 - 18);
		Ui.panel(centerX - hintWidth / 2, hintY, hintWidth, 13, Ui.SURFACE);
		Ui.centered(hint, centerX, hintY + 3, Ui.MUTED);
	}

	/** Angle of the emote {@code index} (radians): the first at the top, then clockwise. */
	private static double angle(final int index) {
		return -Math.PI / 2 + index * (2 * Math.PI / Emotes.IDS.length);
	}

	/** The emote in the direction of (dx, dy) from the middle, -1 near the middle. */
	private int pickedAt(final double dx, final double dy) {
		if (dx * dx + dy * dy < DEAD_ZONE * DEAD_ZONE) {
			return -1;
		}
		double step = 2 * Math.PI / Emotes.IDS.length;
		double angle = Math.atan2(dy, dx) + Math.PI / 2 + step / 2;
		angle = (angle % (2 * Math.PI) + 2 * Math.PI) % (2 * Math.PI);
		return (int)(angle / step) % Emotes.IDS.length;
	}

	/** Plays the picked emote and closes the wheel. */
	private void play() {
		int emote = this.picked;
		this.mc.displayGuiScreen(this.parent);
		Emotes.play(emote);
	}

	/** A click: left plays the picked emote, right closes. */
	@Override
	protected void mouseClicked(final int mouseX, final int mouseY, final int button) throws java.io.IOException {
		if (button == 1) {
			this.mc.displayGuiScreen(this.parent);
		} else if (button == 0 && this.picked >= 0) {
			this.play();
		}
	}
}
