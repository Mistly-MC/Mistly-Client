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
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import online.mistylauncher.client.view.View;
import online.mistylauncher.client.view.WheelView;
import online.mistylauncher.legacy.Keys;
import online.mistylauncher.legacy.compat.Painter;
import online.mistylauncher.legacy.features.Emotes;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

/**
 * The emote wheel ({@link WheelView}): the emotes around the middle of the screen, the one in the
 * mouse's direction picked. Held key (B by default): released, it plays the picked emote; a short
 * press keeps the wheel open, to click one. Escape or a right click closes it. The game goes on
 * behind it; in a menu (the title screen, the wardrobe), the menu stays behind it and your player
 * there plays it.
 */
public final class EmoteWheelScreen extends MistyScreen {
	private static final WheelView VIEW = new WheelView();
	/** An emote shown in the wheel starts again after this long. */
	private static final float AGAIN = 3.0F;

	private final PlayerFigure figure = new PlayerFigure();
	/** The key that opened it is still held (released: it plays the picked emote). */
	private boolean held = true;

	/** {@code parent}: the menu it opens over (null: in game). */
	public EmoteWheelScreen(final GuiScreen parent) {
		super(parent);
		int key = Keys.EMOTES.getKeyCode();
		VIEW.clear(I18n.format("misty.emote.hint", key != 0 ? GameSettings.getKeyDisplayString(key) : "B"));
		for (int i = 0; i < Emotes.IDS.length; i++) {
			VIEW.emote(Emotes.name(i), Emotes.IDS[i]);
		}
		this.figure.wings = false;
	}

	@Override
	public void drawScreen(final int mouseX, final int mouseY, final float partial) {
		int key = Keys.EMOTES.getKeyCode();
		if (this.held && (key <= 0 || !Keyboard.isKeyDown(key))) {
			this.held = false;
			if (this.playPicked()) {
				return;
			}
		}
		if (this.parent != null) {
			// over a menu: the menu as it is (its player plays the emote once picked), a little veiled
			this.parent.drawScreen(-1, -1, partial);
			// its player is drawn in depth: the wheel would go behind it
			GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
		}
		Ui.fill(0, 0, this.width, this.height, Ui.alpha(View.BLACK, this.parent != null ? 0.45F : 0.3F));
		// over a menu, the player there is the one who plays it
		VIEW.draw(Painter.begin(), this.parent == null ? this::you : null, View.clock(), Painter.mouseX(), Painter.mouseY());
		Painter.end();
	}

	/** You in the middle, doing the emote the mouse is towards. */
	private void you(final int emote, final float seconds, final float left, final float top, final float right, final float bottom, final float feetY) {
		float unit = 1.0F / Painter.pixels();
		this.figure.emote = emote < 0 ? null : new Emotes.Playing(emote, seconds % AGAIN);
		this.figure.draw((left + right) / 2.0F * unit, feetY * unit, (feetY - top) * 0.46F * unit,
			Math.round(left * unit), Math.round(top * unit), Math.round(right * unit), Math.round(bottom * unit));
	}

	/** Plays the picked emote and closes the wheel. False: nothing picked. */
	private boolean playPicked() {
		int emote = VIEW.picked;
		if (emote < 0) {
			return false;
		}
		this.close();
		Emotes.play(emote);
		return true;
	}

	/** A click: left plays the picked emote, right closes. */
	@Override
	protected void mouseClicked(final int mouseX, final int mouseY, final int button) {
		if (button == 1) {
			this.close();
		} else if (button == 0) {
			this.playPicked();
		}
	}
}
