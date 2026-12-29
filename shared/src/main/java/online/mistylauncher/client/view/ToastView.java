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
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Type;

/**
 * Mistly's notifications: a friend came online, wrote, or asks to be one. A card that comes down from
 * the top, in the middle, over the game and its menus: one at a time, the others wait. Game thread only.
 */
public final class ToastView extends View {
	private static final Type TITLE = bold(21.0F, -0.02F);
	private static final Type LINE = medium(18.0F, -0.01F);
	private static final float SHOWN = 5.0F;
	private static final float IN = 0.45F;
	private static final float OUT = 0.25F;
	private static final int WAITING = 5;
	private static final float HIGH = 80.0F;
	private static final float TOP = 18.0F;
	private static final float LEFT = 80.0F;
	private static final float RIGHT = 28.0F;
	private static final float NARROW = 320.0F;
	private static final float WIDE = 640.0F;

	private static final class Notice {
		final String title;
		final String line;

		Notice(final String title, final String line) {
			this.title = title;
			this.line = line;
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

	/** Shows it once those before it are gone; too many of them, and it is left out. */
	public void show(final String title, final String line) {
		if (this.waiting.size() < WAITING) {
			this.waiting.add(new Notice(title, line));
		}
	}

	/** Nothing to draw: asked once a frame. */
	public boolean empty() {
		return this.current == null && this.waiting.isEmpty();
	}

	public void draw(final Canvas canvas, final float now) {
		if (this.current != null && now - this.since > SHOWN) {
			this.current = null;
		}
		if (this.current == null) {
			this.current = this.waiting.poll();
			if (this.current == null) {
				return;
			}
			this.since = now;
			this.cutAt = 0.0F;
		}
		if (this.cutAt != canvas.width()) {
			this.cutAt = canvas.width();
			float room = Math.min(WIDE, canvas.width() - TOP * 2.0F) - LEFT - RIGHT;
			this.title = canvas.cut(TITLE, this.current.title, room);
			this.line = canvas.cut(LINE, this.current.line, room);
			this.wide = Math.max(NARROW, LEFT + RIGHT + Math.max(canvas.width(TITLE, this.title), canvas.width(LINE, this.line)));
		}
		float age = now - this.since;
		float left = SHOWN - age;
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
		canvas.pop();
	}
}
