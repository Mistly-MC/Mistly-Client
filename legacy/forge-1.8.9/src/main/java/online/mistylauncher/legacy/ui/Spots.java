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

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.view.Field;
import online.mistylauncher.client.view.Slide;
import online.mistylauncher.client.view.Spot;
import online.mistylauncher.client.view.View;
import online.mistylauncher.legacy.compat.Painter;
import online.mistylauncher.legacy.compat.Pointer;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/**
 * The mouse and the keyboard on the places of a {@link View}: the clicks and their sound, the
 * sliders, what one writes, and Tab from a place to the next. A box of the game that is never drawn
 * takes the keys of the field one writes in (and its clipboard).
 */
public final class Spots {
	/** Two clicks as close as this take the whole text. */
	private static final long TWICE_MS = 250L;

	private final View view;
	/** The place the keyboard is on. */
	private Spot on;
	/** The keys were used after the mouse: the place they are on has a frame. */
	private boolean keyboard;
	/** The place with that frame. */
	private Spot framed;
	/** The slider under the button of the mouse. */
	private Slide held;
	/** The field one writes in, and the box that takes its keys. */
	private Field field;
	private GuiTextField box;
	/** The next letter the mouse shows ends what is selected, instead of starting it. */
	private boolean extend;
	/** The button went down in the field, there; under 0: it did not. */
	private float pressed = -1.0F;
	private long clickedAt;
	private float mouseX;
	private float mouseY;

	public Spots(final View view) {
		this.view = view;
	}

	/** One can click it, or write in it: the others only explain something. */
	private static boolean usable(final Spot spot) {
		return spot.action != null || spot instanceof Slide || spot instanceof Field;
	}

	/** The place the keyboard is on, null: none. */
	public Spot focused() {
		return this.on;
	}

	/** One writes in a field: the keys are its letters. */
	public boolean writing() {
		return this.field != null;
	}

	/** The keyboard goes there. */
	public void focus(final Spot spot) {
		this.on = spot;
		this.write(spot instanceof Field ? (Field)spot : null);
	}

	// ── the mouse ──

	/** Whether a click there is for one of the places. */
	public boolean holds(final float x, final float y) {
		return this.under(x, y) != null;
	}

	private Spot under(final float x, final float y) {
		List<Spot> spots = this.view.spots;
		for (int i = 0; i < spots.size(); i++) {
			Spot spot = spots.get(i);
			if (usable(spot) && spot.holds(x, y)) {
				return spot;
			}
		}
		return null;
	}

	/** The left button went down. False: not on one of the places. */
	public boolean click() {
		float x = Painter.mouseX();
		float y = Painter.mouseY();
		Spot spot = this.under(x, y);
		this.keyboard = false;
		if (spot == null || !spot.enabled || !spot.takes(x, y, View.clock())) {
			this.focus(null);
			return spot != null;
		}
		if (spot instanceof Field) {
			this.clicked((Field)spot, x);
			return true;
		}
		this.focus(spot);
		if (spot instanceof Slide) {
			this.held = (Slide)spot;
			this.slide(x);
		} else {
			Ui.click();
			spot.action.run();
		}
		return true;
	}

	private void slide(final float x) {
		this.held.put(Ease.clamp((x - this.held.x) / this.held.w));
	}

	private void clicked(final Field field, final float x) {
		boolean all = field.whole && !field.writing;
		this.focus(field);
		long now = Minecraft.getSystemTime();
		if (all || now - this.clickedAt < TWICE_MS) {
			this.box.setCursorPosition(field.text.length());
			this.box.setSelectionPos(0);
			this.pressed = -1.0F;
		} else {
			this.extend = GuiScreen.isShiftKeyDown();
			field.clicked = Math.max(0.0F, x);
			this.pressed = x;
		}
		this.clickedAt = now;
	}

	/** After each frame: what the mouse and the box did since the last one. */
	public void follow() {
		float x = Painter.mouseX();
		float y = Painter.mouseY();
		Spot under = this.held != null ? this.held : this.under(x, y);
		if (under != null && under.enabled) {
			Pointer.ask(under instanceof Field ? Pointer.TEXT : under instanceof Slide ? Pointer.SIDES : Pointer.HAND);
		}
		boolean down = Mouse.isButtonDown(0);
		if (Math.abs(x - this.mouseX) + Math.abs(y - this.mouseY) > 1.0F) {
			this.mouseX = x;
			this.mouseY = y;
			this.keyboard = false;
			if (down && this.held != null) {
				this.slide(x);
			}
			if (down && this.pressed >= 0.0F && this.field != null && Math.abs(x - this.pressed) > 4.0F) {
				this.extend = true;
				this.field.clicked = Math.max(0.0F, x);
			}
		}
		if (!down) {
			if (this.held != null) {
				this.held = null;
				Ui.click();
			}
			this.pressed = -1.0F;
		}
		if (this.on != null && !this.view.spots.contains(this.on)) {
			this.focus(null);
		}
		if (this.field != null) {
			this.write();
		}
		Spot framed = this.keyboard ? this.on : null;
		if (framed != this.framed) {
			if (this.framed != null) {
				this.framed.focused = false;
			}
			if (framed != null) {
				framed.focused = true;
			}
			this.framed = framed;
		}
	}

	// ── writing ──

	/** One writes in this field from now on; null: in none. */
	private void write(final Field to) {
		if (to == this.field) {
			return;
		}
		if (this.field != null) {
			this.field.writing = false;
			this.field.place = null;
			this.field.clicked = -1.0F;
		}
		this.field = to;
		this.box = null;
		if (to == null) {
			return;
		}
		GuiTextField box = new GuiTextField(0, Minecraft.getMinecraft().fontRendererObj, 0, 0, 200, 20);
		box.setMaxStringLength(to.max);
		box.setText(to.text);
		box.setFocused(true);
		to.place = letter -> {
			int other = box.getSelectionEnd();
			box.setCursorPosition(letter);
			if (this.extend) {
				box.setSelectionPos(other);
			}
		};
		this.box = box;
		this.write();
	}

	/** The field shows what the box holds, unless the view gave it another text. */
	private void write() {
		if (!this.box.getText().equals(this.field.text)) {
			this.box.setText(this.field.text);
		}
		this.field.caret = this.box.getCursorPosition();
		this.field.anchor = this.box.getSelectionEnd();
		this.field.writing = true;
	}

	// ── the keyboard ──

	/** A key went down. False: it is not for one of the places. */
	public boolean typed(final char typed, final int key) {
		if (key == Keyboard.KEY_TAB) {
			this.next(GuiScreen.isShiftKeyDown() ? -1 : 1);
			return true;
		}
		if (this.field != null) {
			// the view gave it another text since the last frame
			this.write();
			if (!this.box.textboxKeyTyped(typed, key)) {
				return false;
			}
			String text = this.box.getText();
			if (!text.equals(this.field.text)) {
				this.field.text = text;
				this.field.change.accept(text);
			}
			return true;
		}
		Spot spot = this.on;
		if (!this.keyboard || spot == null || !spot.shown || !spot.enabled) {
			return false;
		}
		if (spot instanceof Slide && (key == Keyboard.KEY_LEFT || key == Keyboard.KEY_RIGHT)) {
			((Slide)spot).step(key == Keyboard.KEY_LEFT ? -1 : 1);
			return true;
		}
		if (spot.action != null && (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER || key == Keyboard.KEY_SPACE)) {
			Ui.click();
			spot.action.run();
			return true;
		}
		return false;
	}

	/** From a place to the next one, or to the one before. */
	private void next(final int way) {
		List<Spot> spots = this.view.spots;
		int count = spots.size();
		int from = spots.indexOf(this.on);
		if (from < 0 && way < 0) {
			from = count;
		}
		for (int i = 1; i <= count; i++) {
			Spot spot = spots.get(Math.floorMod(from + i * way, count));
			if (usable(spot) && spot.shown && spot.enabled) {
				this.focus(spot);
				this.keyboard = true;
				return;
			}
		}
	}
}
