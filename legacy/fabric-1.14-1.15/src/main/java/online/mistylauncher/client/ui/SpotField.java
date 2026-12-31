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

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.util.Mth;
import net.minecraft.Util;
import online.mistylauncher.client.compat.Painter;
import online.mistylauncher.client.view.Field;

/**
 * The game's text box on a {@link Field} of a view: it takes the keys, the clipboard and the accents.
 * Its own letters are not as wide as the ones the view draws: where the mouse clicks, the view says
 * before which letter it is.
 */
final class SpotField extends EditBox implements SpotWidget {
	private static final long TWICE_MS = 250L;
	/** The mouse selects once it moved this far from where it clicked, in units. */
	private static final float DRAG = 4.0F;

	private final Field field;
	/** The next letter pointed at is the other end of what is selected, not a new place for the caret. */
	private boolean extend;
	private float pressedX;
	private long clickedAt;

	SpotField(final Field field) {
		super(Minecraft.getInstance().font, 0, 0, 0, 0, field.label);
		this.field = field;
		int caret = field.caret;
		int anchor = field.anchor;
		this.setMaxLength(field.max);
		this.setValue(field.text);
		this.setCursorPosition(caret);
		this.setHighlightPos(anchor);
		this.setResponder(text -> {
			if (!text.equals(field.text)) {
				field.text = text;
				field.change.accept(text);
			}
		});
		field.place = letter -> {
			this.setCursorPosition(letter);
			if (!this.extend) {
				this.setHighlightPos(letter);
			}
		};
	}

	@Override
	public void size(final int width, final int height) {
		this.width = width;
		this.height = height;
	}

	@Override
	public void refresh() {
		if (!this.getValue().equals(this.field.text)) {
			// the view gave it another text: a message was sent, a search ended
			this.setValue(this.field.text);
		}
		this.field.caret = this.getCursorPosition();
		this.field.writing = this.isFocused();
	}

	/** The other end of what is selected: the game's box does not say it. */
	@Override
	public void setHighlightPos(final int position) {
		super.setHighlightPos(position);
		if (this.field != null) {
			this.field.anchor = Mth.clamp(position, 0, this.getValue().length());
		}
	}

	private boolean clicked(final boolean taken, final boolean extend) {
		if (taken) {
			long now = Util.getMillis();
			this.pressedX = Painter.mouseX();
			if (now - this.clickedAt < TWICE_MS || this.field.whole && !this.field.writing) {
				// twice: all of it
				this.setCursorPosition(this.getValue().length());
				this.setHighlightPos(0);
			} else {
				this.extend = extend;
				this.field.clicked = Math.max(0.0F, this.pressedX);
			}
			this.clickedAt = now;
		}
		return taken;
	}

	private boolean dragged(final boolean taken) {
		if (taken && Math.abs(Painter.mouseX() - this.pressedX) > DRAG) {
			this.extend = true;
			this.field.clicked = Math.max(0.0F, Painter.mouseX());
		}
		return taken;
	}

	@Override
	public boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
		return this.clicked(super.mouseClicked(mouseX, mouseY, button), net.minecraft.client.gui.screens.Screen.hasShiftDown());
	}

	@Override
	public boolean mouseDragged(final double mouseX, final double mouseY, final int button, final double dragX, final double dragY) {
		return this.dragged(super.mouseDragged(mouseX, mouseY, button, dragX, dragY));
	}

	@Override
	public void renderButton(final int mouseX, final int mouseY, final float a) {
	}
}
