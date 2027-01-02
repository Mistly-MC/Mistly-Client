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

package online.mistylauncher.client.view;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Type;

/**
 * Mistly's notifications: a friend came online, wrote, or asks to be one. A card that comes down from
 * the top, in the middle, over the game and its menus: one at a time, the others wait. One that
 * invites somewhere has a button. Game thread only.
 */
public final class ToastView extends View {
	private static final Type TITLE = bold(21.0F, -0.02F);
	private static final Type LINE = medium(18.0F, -0.01F);
	private static final Type BUTTON_TEXT = bold(19.0F, -0.015F);
	private static final Type KEY = bold(16.0F, 0.0F);
	private static final float SHOWN = 5.0F;
	/** One that asks for an answer stays longer. */
	private static final float ASKS = 12.0F;
	private static final float IN = 0.45F;
	private static final float OUT = 0.25F;
	private static final int WAITING = 5;
	private static final float HIGH = 80.0F;
	private static final float TOP = 18.0F;
	private static final float LEFT = 80.0F;
	private static final float RIGHT = 28.0F;
	private static final float NARROW = 320.0F;
	private static final float WIDE = 640.0F;
	private static final float BUTTON_HIGH = 48.0F;

	private static final class Notice {
		final String title;
		final String line;
		/** Its button, and what it does; null: none. */
		final String button;
		final Runnable action;

		Notice(final String title, final String line, final String button, final Runnable action) {
			this.title = title;
			this.line = line;
			this.button = button;
			this.action = action;
		}

		float shown() {
			return this.action == null ? SHOWN : ASKS;
		}
	}

	private final Deque<Notice> waiting = new ArrayDeque<>();
	private Notice current;
	private float since;
	/** The texts as they fit, for the size of the window they were cut at. */
	private String title;
	private String line;
	private float wide;
	private float cutAt;
	/** The key written on the button; null: none. */
	private String key;
	private float buttonX;
	private float buttonW;
	private float glow;
	private float drawn;

	/** Shows it once those before it are gone; too many of them, and it is left out. */
	public void show(final String title, final String line) {
		this.show(title, line, null, null);
	}

	/** The same with a button, that the mouse or a key presses. */
	public void show(final String title, final String line, final String button, final Runnable action) {
		if (this.waiting.size() < WAITING) {
			this.waiting.add(new Notice(title, line, button, action));
		}
	}

	/** The mouse clicks there: whether it was on the button. */
	public boolean click(final float x, final float y) {
		return this.on(x, y) && this.press();
	}

	/** Presses the button of the one that is shown; false: it has none. */
	public boolean press() {
		if (!this.asks()) {
			return false;
		}
		Runnable action = this.current.action;
		this.close();
		action.run();
		return true;
	}

	/** Sends the one that asks something away; false: there is none. */
	public boolean refuse() {
		if (!this.asks()) {
			return false;
		}
		this.close();
		return true;
	}

	private boolean asks() {
		return this.current != null && this.current.action != null && this.drawn - this.since < ASKS - OUT;
	}

	private void close() {
		this.since = this.drawn - ASKS + OUT;
	}

	private boolean on(final float x, final float y) {
		return this.asks() && x >= this.buttonX && x < this.buttonX + this.buttonW && y >= TOP + 16.0F && y < TOP + 16.0F + BUTTON_HIGH;
	}

	/** Nothing to draw: asked once a frame. */
	public boolean empty() {
		return this.current == null && this.waiting.isEmpty();
	}

	public void draw(final Canvas canvas, final float now) {
		this.draw(canvas, now, null, -1.0F, -1.0F);
	}

	/** {@code key}: the one that presses the button, while the mouse cannot; null: the mouse does. */
	public void draw(final Canvas canvas, final float now, final String key, final float mouseX, final float mouseY) {
		float passed = Math.min(0.1F, Math.max(0.0F, now - this.drawn));
		this.drawn = now;
		if (this.current != null && now - this.since > this.current.shown()) {
			this.current = null;
		}
		if (this.current == null) {
			this.current = this.waiting.poll();
			if (this.current == null) {
				return;
			}
			this.since = now;
			this.cutAt = 0.0F;
			this.glow = 0.0F;
		}
		boolean asks = this.current.action != null;
		if (this.cutAt != canvas.width() || asks && !Objects.equals(key, this.key)) {
			this.cutAt = canvas.width();
			this.key = key;
			this.buttonW = !asks ? 0.0F : 44.0F + canvas.width(BUTTON_TEXT, this.current.button) + (key == null ? 0.0F : this.keyW(canvas) + 12.0F);
			float beside = asks ? this.buttonW + 24.0F - RIGHT + 16.0F : 0.0F;
			float room = Math.min(WIDE, canvas.width() - TOP * 2.0F) - LEFT - RIGHT - beside;
			this.title = canvas.cut(TITLE, this.current.title, room);
			this.line = canvas.cut(LINE, this.current.line, room);
			this.wide = Math.max(NARROW, LEFT + RIGHT + beside + Math.max(canvas.width(TITLE, this.title), canvas.width(LINE, this.line)));
		}
		float age = now - this.since;
		float left = this.current.shown() - age;
		float there = left < OUT ? Ease.smooth(left / OUT) : Ease.out(age / IN);
		float x = (canvas.width() - this.wide) / 2.0F;
		canvas.push();
		canvas.move(0.0F, (there - 1.0F) * (HIGH + TOP));
		canvas.fade(there);
		canvas.round(x, TOP, this.wide, HIGH, 26.0F, 0xF2000000);
		canvas.ring(x, TOP, this.wide, HIGH, 26.0F, 1.5F, BUTTON_OVER);
		canvas.brand(x + 16.0F, TOP + 16.0F, 48, 1.0F);
		canvas.text(TITLE, this.title, x + LEFT, TOP + 29.0F, TEXT);
		canvas.text(LINE, this.line, x + LEFT, TOP + 54.0F, MUTED);
		if (asks) {
			this.buttonX = x + this.wide - 16.0F - this.buttonW;
			this.button(canvas, Ease.follow(passed, 20.0F), this.on(mouseX, mouseY));
		}
		canvas.pop();
	}

	private float keyW(final Canvas canvas) {
		return Math.max(28.0F, canvas.width(KEY, this.key) + 16.0F);
	}

	private void button(final Canvas canvas, final float part, final boolean over) {
		this.glow = Ease.mix(this.glow, over ? 1.0F : 0.0F, part);
		float middle = TOP + HIGH / 2.0F;
		canvas.round(this.buttonX, TOP + 16.0F, this.buttonW, BUTTON_HIGH, 16.0F, Ease.blend(TEXT, 0xFFD4D4D8, this.glow));
		float x = this.buttonX + 22.0F;
		if (this.key != null) {
			float wide = this.keyW(canvas);
			canvas.round(x - 6.0F, middle - 14.0F, wide, 28.0F, 9.0F, INK);
			canvas.centered(KEY, this.key, x - 6.0F + wide / 2.0F, middle, TEXT);
			x += wide + 6.0F;
		}
		canvas.text(BUTTON_TEXT, this.current.button, x, middle, INK);
	}
}
