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

import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Type;

/**
 * The game's chat, moved and made selectable: where it goes from the game's place, and what one has
 * selected in it. Everything is in the game's pixels, the chat's own first (where the game thinks it
 * is), then moved. The game draws the messages, this only the selection over them.
 */
public final class ChatSelection {
	/** The messages, line by line: 0 is the newest. A line is known by its object, its number changes at each new one. */
	public interface Log {
		int size();

		/** The first line shown: one can go back up. */
		int scroll();

		/** How many lines are shown. */
		int page();

		Object line(int index);

		/** This line goes on with the message of the line above. */
		boolean goesOn(int index);

		/** What is written on it, without its colours. */
		String text(Object line);

		/** Where each of its characters starts, then where the last one ends, in the chat's pixels. */
		float[] edges(Object line);

		void copy(String text);

		/** Puts this on the line one writes on. */
		void write(String text);
	}

	private static final Type HINT = View.medium(18.0F, 0.0F);
	private static final float SAID = 1.4F;
	private static final float TWICE = 0.3F;
	/** Room for the line one writes on. */
	private static final float INPUT = 16.0F;

	/** From the game's place to the chosen one: {@code size} times, then as much further. */
	public float size = 1.0F;
	public float x;
	public float y;

	/** The game's place: the start of the texts, the foot of the newest line, the size of the chat, a line's height and the texts' width. */
	private float left;
	private float bottom;
	private float scale = 1.0F;
	private float line = 9.0F;
	private float width;

	/** The two ends of the selection: where one pressed, and where the mouse went. */
	private Object from;
	private int fromAt;
	private Object to;
	private int toAt;
	private boolean held;
	private boolean wasLeft = true;
	private boolean wasRight = true;
	private Object pressed;
	private float pressedAt = -10.0F;
	private float copiedAt = -10.0F;
	private Object owner;
	private String written = "";
	/** What one was writing when one pressed: the game answers to a click on a name by writing to that player. */
	private String before;

	// ── its place ──

	/** Where the game puts it. */
	public void home() {
		this.size = 1.0F;
		this.x = 0.0F;
		this.y = 0.0F;
	}

	/**
	 * Its box goes to ({@code boxX}, {@code boxY}), {@code times} as big. The box is {@code high} high; while
	 * one writes, the chat takes {@code open} and stays on the screen, over the line one writes on.
	 */
	public void move(final float boxX, final float boxY, final float times, final float high, final float open, final float foot, final float screen) {
		float down = boxY + times * high;
		if (open > 0.0F) {
			down = Math.min(Math.max(down, times * open), screen - INPUT);
		}
		this.size = times;
		this.x = boxX;
		this.y = down - times * foot;
	}

	/** From the screen to where the game thinks it is. */
	public double gameX(final double at) {
		return (at - this.x) / this.size;
	}

	public double gameY(final double at) {
		return (at - this.y) / this.size;
	}

	/** Where the game writes it, before it is moved. */
	public void lines(final float left, final float bottom, final float scale, final float line, final float width) {
		this.left = left;
		this.bottom = bottom;
		this.scale = scale;
		this.line = line;
		this.width = width;
	}

	// ── what is selected ──

	private boolean any() {
		return this.from != null && (this.from != this.to || this.fromAt != this.toAt);
	}

	public void clear() {
		this.from = null;
		this.to = null;
		this.held = false;
	}

	private static int find(final Log log, final Object line) {
		for (int i = 0; i < log.size(); i++) {
			if (log.line(i) == line) {
				return i;
			}
		}
		return -1;
	}

	/** Copies what is selected; false: nothing is. */
	public boolean copy(final Log log) {
		if (!this.any()) {
			return false;
		}
		int first = find(log, this.from);
		int last = find(log, this.to);
		if (first < 0 || last < 0) {
			this.clear();
			return false;
		}
		boolean down = first > last || first == last && this.fromAt < this.toAt;
		int top = down ? first : last;
		int end = down ? last : first;
		StringBuilder all = new StringBuilder();
		for (int i = top; i >= end; i--) {
			String text = log.text(log.line(i));
			int start = i == top ? down ? this.fromAt : this.toAt : 0;
			int stop = i == end ? down ? this.toAt : this.fromAt : text.length();
			String part = text.substring(Math.min(start, text.length()), Math.min(stop, text.length()));
			if (i < top) {
				// a message cut by the width of the chat is whole again
				all.append(!log.goesOn(i) ? "\n" : part.startsWith(" ") ? "" : " ");
			} else if (start == 0 && log.goesOn(i) && part.startsWith(" ")) {
				part = part.substring(1);
			}
			all.append(part);
		}
		// the pictures in the texts (the cloud before a name) are letters nothing else can show
		log.copy(all.toString().replaceAll("[\\uE000-\\uF8FF] ?", ""));
		return true;
	}

	/** Selects the whole message of this line. */
	private void message(final Log log, final int index) {
		int top = index;
		while (top + 1 < log.size() && log.goesOn(top)) {
			top++;
		}
		int end = index;
		while (end > 0 && log.goesOn(end - 1)) {
			end--;
		}
		this.from = log.line(top);
		this.fromAt = 0;
		this.to = log.line(end);
		this.toAt = log.text(this.to).length();
	}

	/** Said on the selection for a moment. */
	public void copied(final float time) {
		this.copiedAt = time;
	}

	// ── a frame ──

	/**
	 * While one writes, over the chat. The mouse and {@code unit}, the size of one of the canvas', are in
	 * the game's pixels; {@code screen}: the one it is on; {@code writing}: what one is writing.
	 */
	public void draw(final Canvas canvas, final Log log, final Object screen, final String writing, final float unit, final float mouseX, final float mouseY,
		final boolean left, final boolean right, final float time, final String hint, final String copied) {
		if (this.owner != screen) {
			this.owner = screen;
			this.written = writing;
			this.before = null;
			this.wasLeft = true;
			this.wasRight = true;
			this.copiedAt = -10.0F;
			this.clear();
		} else if (!writing.equals(this.written)) {
			if (left) {
				this.before = this.before == null ? this.written : this.before;
			} else {
				// what one selects in the text one writes is copied, not an old selection
				this.clear();
			}
			this.written = writing;
		}
		int shown = Math.min(log.page(), log.size() - log.scroll());
		float across = (float)this.gameX(mouseX);
		int row = (int)Math.floor((this.bottom - this.gameY(mouseY)) / (this.scale * this.line));
		boolean over = row >= 0 && row < shown && across >= 0.0F && across <= this.left + this.width;
		if (left && !this.wasLeft) {
			this.clear();
			if (over) {
				Object line = log.line(log.scroll() + row);
				if (line == this.pressed && time - this.pressedAt < TWICE) {
					this.message(log, log.scroll() + row);
				} else {
					this.from = line;
					this.fromAt = this.at(log, line, across);
					this.to = line;
					this.toAt = this.fromAt;
					this.held = true;
				}
				this.pressed = line;
				this.pressedAt = time;
			}
		} else if (left && this.held && shown > 0) {
			this.to = log.line(log.scroll() + Math.max(0, Math.min(shown - 1, row)));
			this.toAt = this.at(log, this.to, across);
			if (this.any() && this.before != null) {
				// it was not a click
				log.write(this.before);
				this.written = this.before;
				this.before = null;
			}
		} else if (!left) {
			this.held = false;
			this.before = null;
		}
		if (right && !this.wasRight && over) {
			this.message(log, log.scroll() + row);
			if (this.copy(log)) {
				this.copied(time);
			}
		}
		this.wasLeft = left;
		this.wasRight = right;
		if (this.any()) {
			this.selection(canvas, log, shown, unit, time - this.copiedAt < SAID ? copied : hint);
		}
	}

	/** The end of a character the mouse is closest to. */
	private int at(final Log log, final Object line, final float across) {
		float[] edges = log.edges(line);
		float x = (across - this.left) / this.scale;
		int best = 0;
		for (int i = 1; i < edges.length; i++) {
			if (Math.abs(edges[i] - x) < Math.abs(edges[best] - x)) {
				best = i;
			}
		}
		return best;
	}

	private void selection(final Canvas canvas, final Log log, final int shown, final float unit, final String hint) {
		int first = find(log, this.from);
		int last = find(log, this.to);
		if (first < 0 || last < 0) {
			this.clear();
			return;
		}
		boolean down = first > last || first == last && this.fromAt < this.toAt;
		int top = down ? first : last;
		int end = down ? last : first;
		int color = Ease.fade(Look.top(), 0.4F);
		float high = this.line * this.scale * this.size / unit;
		for (int i = Math.max(end, log.scroll()); i <= Math.min(top, log.scroll() + shown - 1); i++) {
			float[] edges = log.edges(log.line(i));
			float start = edges[i == top ? Math.min(edges.length - 1, down ? this.fromAt : this.toAt) : 0];
			// an empty line of the selection still shows
			float stop = i == end ? edges[Math.min(edges.length - 1, down ? this.toAt : this.fromAt)] : Math.max(3.0F, edges[edges.length - 1]);
			canvas.rect(this.screenX(this.left + start * this.scale) / unit, this.foot(i - log.scroll()) / unit - high, (stop - start) * this.scale * this.size / unit, high, color);
		}
		if (this.held) {
			return;
		}
		float wide = canvas.width(HINT, hint) + 28.0F;
		float x = Math.min(this.screenX(this.left + this.width + 12.0F * this.scale) / unit + 10.0F, canvas.width() - wide - 10.0F);
		float y = this.foot(Math.max(0, Math.min(shown - 1, end - log.scroll()))) / unit - high / 2.0F;
		y = Ease.clamp(y, 24.0F, canvas.height() - 60.0F);
		canvas.round(x, y - 18.0F, wide, 36.0F, 12.0F, View.BLACK);
		canvas.text(HINT, hint, x + 14.0F, y, View.TEXT);
	}

	private float screenX(final float at) {
		return at * this.size + this.x;
	}

	/** The foot of the line shown at this row, from the bottom. */
	private float foot(final int row) {
		return (this.bottom - row * this.line * this.scale) * this.size + this.y;
	}
}
