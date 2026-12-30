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
import online.mistylauncher.client.draw.Picture;
import online.mistylauncher.client.draw.Type;

/**
 * A view on one black panel, over the game or its menu: the grid, the wardrobe, the conversations…
 * Here is what they share: where the panel is and how it opens, its title, its tabs, what scrolls in
 * it, and what is behind the things that are on or off.
 */
public abstract class Panel extends View {
	/** The heads of the players: the game has their skins. */
	public interface Faces {
		/** The head of this player, in pixels; nothing of it above {@code top} nor under {@code bottom}. */
		void head(String id, String name, float x, float y, float size, float top, float bottom);
	}

	/** What scrolls: it goes where the wheel says, on whole pixels, or what is on it would shake while it moves. */
	static final class Roll {
		/** Where it goes, and where it is. */
		float aim;
		float at;
		/** The height of what scrolls, less what is seen of it. */
		float most;
		/** It starts at the end, and goes back from there: a conversation. */
		boolean fromEnd;
		/** When it last moved. */
		private float moved = -100.0F;
		private float exact;

		/** To where it starts. */
		void top() {
			this.aim = 0.0F;
			this.exact = 0.0F;
			this.at = 0.0F;
		}

		void wheel(final float by, final float time) {
			this.aim -= by;
			this.moved = time;
		}

		/** So much was put before what is seen: it stays where it is. */
		void shift(final float by) {
			this.aim += by;
			this.exact += by;
		}

		void follow(final float most, final float passed, final float scale) {
			this.most = Math.max(0.0F, most);
			this.aim = Ease.clamp(this.aim, 0.0F, this.most);
			this.exact = Math.abs(this.exact - this.aim) * scale < 0.5F ? this.aim : Ease.mix(this.exact, this.aim, Ease.follow(passed, 18.0F));
			this.at = Math.round(this.exact * scale) / scale;
		}
	}

	/** The white pill behind the chosen one of a row: it slides to the next. */
	static final class Pill {
		/** From the left of the row; under 0: not there yet. */
		private float x = -1.0F;
		private float w;

		void lost() {
			this.x = -1.0F;
		}

		/** Draws it on its way to {@code on}, in a row that starts at {@code left}. */
		void draw(final Canvas canvas, final float left, final Spot on, final float radius, final float passed) {
			boolean there = this.x >= 0.0F;
			float part = Ease.follow(passed, 18.0F);
			this.x = there ? Ease.mix(this.x, on.x - left, part) : on.x - left;
			this.w = there ? Ease.mix(this.w, on.w, part) : on.w;
			canvas.round(left + this.x, on.y, this.w, on.h, radius, WHITE);
		}

		/** How much of this one it is under, from 0 to 1. */
		float under(final float left, final Spot one) {
			return Ease.clamp(1.0F - Math.abs(left + this.x - one.x) / one.w);
		}
	}

	/** What the mouse is on: a tile, a line. */
	static final int OVER = 0xFF1F1F24;
	static final int LINE = 0x12FFFFFF;
	/** Behind what is off. */
	static final int GREY_TOP = 0xFF17181D;
	static final int GREY_BOTTOM = 0xFF1F2026;
	/** The writings on what is off. */
	static final int PALE = 0x57FFFFFF;

	static final float SIDE = 36.0F;
	static final float HEAD = 108.0F;
	static final float GAP = 16.0F;
	static final float ROUND = 22.0F;

	static final Type TITLE = bold(36.0F, -0.035F);
	static final Type TAB = medium(22.0F, -0.015F);
	static final Type TAB_ON = bold(22.0F, -0.015F);
	static final Type BUTTON_TEXT = bold(21.0F, -0.015F);
	static final Type NAME = bold(21.0F, -0.02F);
	static final Type ROW = bold(23.0F, -0.02F);
	static final Type TEXT_LINE = regular(19.0F, 0.0F);
	static final Type SMALL = medium(17.0F, -0.01F);
	static final Type SMALL_ON = bold(17.0F, 0.0F);
	static final Type CHIP = medium(19.0F, -0.01F);
	static final Type CHIP_ON = bold(19.0F, -0.01F);
	static final Type EMPTY = regular(24.0F, 0.0F);

	// where things are, in this window
	protected float panelX;
	protected float panelY;
	protected float panelW;
	protected float panelH;
	protected float innerX;
	protected float innerW;
	/** The area under the header, for what scrolls. */
	protected float top;
	protected float bottom;

	/** The screen of the game it was filled for: back from another one, it is as it was left. */
	public Object owner;
	/** Its places to click changed: the screen of the game must follow. */
	protected Runnable changed = () -> { };
	private float opened = -100.0F;
	/** The frames drawn since it opened. */
	private int frames;

	/** It is filled: it opens at the next frame. */
	public void enter() {
		this.frames = 0;
	}

	/** Goes back in the panel (from a page to the grid); false: there is nowhere to go back to, it closes. */
	public boolean back() {
		return false;
	}

	/** The screen of the game goes, for good or for another one. */
	public void leave() {
	}

	/** The wheel turned: over 0, up. */
	public void scroll(final float ticks) {
	}

	/** At the start of a frame: a panel this big at most, with {@code foot} under what scrolls. */
	protected final void start(final Canvas canvas, final float wide, final float high, final float foot, final float time, final float mouseX, final float mouseY) {
		this.frame(time, mouseX, mouseY);
		if (this.frames < 2) {
			// the first frame is a long one, it makes the letters and the pictures: the opening starts after it
			this.frames++;
			this.opened = time - 0.01F;
		}
		this.panelW = Math.min(wide, canvas.width() - 48.0F);
		this.panelH = Math.min(high, canvas.height() - 40.0F);
		this.panelX = Math.round((canvas.width() - this.panelW) / 2.0F);
		this.panelY = Math.round((canvas.height() - this.panelH) / 2.0F);
		this.innerX = this.panelX + SIDE;
		this.innerW = this.panelW - SIDE * 2.0F;
		this.top = this.panelY + HEAD;
		this.bottom = this.panelY + this.panelH - foot;
		this.tipLeft = this.innerX - 14.0F;
		this.tipRight = this.innerX + this.innerW + 14.0F;
	}

	/** How much of it is there, from 0 when it opens to 1. */
	protected final float in() {
		return Ease.out((this.time - this.opened) / 0.34F);
	}

	/** The panel, alone, in this colour; {@link #end} once everything is on it. */
	protected final void panel(final Canvas canvas, final int color) {
		float in = this.in();
		canvas.push();
		canvas.fade(in);
		canvas.zoom(this.panelX + this.panelW / 2.0F, this.panelY + this.panelH / 2.0F, Ease.mix(0.975F, 1.0F, in));
		canvas.move(0.0F, (1.0F - in) * 26.0F);
		canvas.round(this.panelX, this.panelY, this.panelW, this.panelH, 40.0F, color);
	}

	protected final void end(final Canvas canvas) {
		canvas.pop();
		this.tip(canvas);
	}

	/** A frame around the place the keyboard is on. */
	protected final void keyboard(final Canvas canvas) {
		for (int i = 0; i < this.spots.size(); i++) {
			Spot spot = this.spots.get(i);
			if (spot.focused && spot.shown && spot.h > 0.0F) {
				canvas.ring(spot.x - 3.0F, spot.y - 3.0F, spot.w + 6.0F, spot.h + 6.0F, 20.0F, 2.0F, WHITE);
			}
		}
	}

	/** A place to click, less what is out of the area. One that is out keeps its place, with no height: the arrow keys go through it. */
	protected final void put(final Spot spot, final float x, final float y, final float w, final float h, final float from) {
		float high = y + h <= from ? y : Math.max(y, from);
		spot.shown = true;
		spot.at(x, high, w, y + h <= from ? 0.0F : Math.max(0.0F, Math.min(y + h, this.bottom) - high));
	}

	/** Where one is in what scrolls, for a moment after it moved: a thin bar on the left of {@code right}. */
	static void bar(final Canvas canvas, final Roll roll, final float right, final float from, final float to, final float time) {
		float alpha = 1.0F - Ease.clamp((time - roll.moved - 0.7F) / 0.4F);
		if (roll.most <= 0.0F || alpha <= 0.0F) {
			return;
		}
		float room = to - from - 24.0F;
		float high = Math.max(60.0F, room * room / (room + roll.most));
		float part = roll.fromEnd ? 1.0F - roll.at / roll.most : roll.at / roll.most;
		canvas.round(right - 5.0F, from + 8.0F + (room - high) * part, 5.0F, high, 2.5F, Ease.fade(0x40FFFFFF, alpha));
	}

	/** At the top left: the way back, and what the panel is. */
	protected final void heading(final Canvas canvas, final Spot back, final String title) {
		iconButton(canvas, back, "back");
		canvas.text(TITLE, title, this.innerX + 76.0F, this.panelY + 58.0F, TEXT);
	}

	/** A player's head on this plain colour, its corners round. */
	protected static void head(final Canvas canvas, final Faces faces, final String id, final String name, final float x, final float y, final float size, final int under,
		final float top, final float bottom) {
		if (canvas.alpha() > 0.9F && y + size > top && y < bottom) {
			canvas.flush();
			faces.head(id, name, canvas.pixelX(x), canvas.pixelY(y), size * canvas.pixels(), canvas.pixelY(top), canvas.pixelY(bottom));
			canvas.around(x, y, size, size, size * 0.22F, under);
		}
	}

	/** A round button with an icon alone, as big as its place. */
	static void iconButton(final Canvas canvas, final Spot spot, final String icon) {
		canvas.round(spot.x, spot.y, spot.w, spot.h, 16.0F, Ease.blend(BUTTON, BUTTON_OVER, spot.glow));
		canvas.icon(icon, spot.x + spot.w / 2.0F, spot.y + spot.h / 2.0F, 25.0F, 2.0F, TEXT);
	}

	/** How wide {@link #button} is with this icon (null: none) and this text. */
	static float buttonW(final Canvas canvas, final String icon, final String text) {
		return (icon == null ? 26.0F : 61.0F) + canvas.width(BUTTON_TEXT, text) + 26.0F;
	}

	/** A button with a text: white, the one that matters; grey, the others. */
	static void button(final Canvas canvas, final Spot spot, final String icon, final String text, final boolean white) {
		float glow = spot.enabled ? spot.glow : 0.0F;
		canvas.push();
		canvas.fade(spot.enabled ? 1.0F : 0.4F);
		canvas.round(spot.x, spot.y, spot.w, spot.h, 16.0F, white ? Ease.blend(TEXT, WHITE, glow) : Ease.blend(BUTTON, BUTTON_OVER, glow));
		int color = white ? INK : TEXT;
		float middle = spot.y + spot.h / 2.0F;
		float wide = buttonW(canvas, icon, text) - 52.0F;
		float x = spot.x + (spot.w - wide) / 2.0F;
		if (icon != null) {
			canvas.icon(icon, x + 11.0F, middle, 23.0F, 2.0F, color);
			x += 35.0F;
		}
		canvas.text(BUTTON_TEXT, text, x, middle, color);
		canvas.pop();
	}

	/** The small button in the corner of a tile the mouse is on. */
	static void corner(final Canvas canvas, final String icon, final float x, final float y, final float shown, final float over) {
		canvas.round(x, y, 42.0F, 42.0F, 12.0F, Ease.fade(Ease.blend(0x73000000, 0xCC000000, over), shown));
		canvas.icon(icon, x + 21.0F, y + 21.0F, 21.0F, 2.0F, Ease.fade(WHITE, shown));
	}

	/** The top of a tile that is off: grey, round at the top only. */
	static void grey(final Canvas canvas, final float x, final float y, final float w, final float h) {
		canvas.push();
		canvas.clip(x, y, w, h);
		canvas.round(x, y, w, h + ROUND + 2.0F, ROUND, GREY_TOP, GREY_BOTTOM);
		canvas.pop();
	}

	// ── the pictures ──

	/** Behind what is on: night blue, or the colour the player chose, a light from above; round at the top, or all around. */
	static void light(final int[] argb, final int width, final int height, final float scale, final boolean around) {
		int top = Look.top();
		int bottom = Look.bottom();
		int glow = Look.glow();
		for (int y = 0; y < height; y++) {
			float down = (y + 0.5F) / height;
			float dy = (down - 0.2F) * height / (130.0F * scale);
			for (int x = 0; x < width; x++) {
				float dx = (x + 0.5F - width / 2.0F) / (220.0F * scale);
				float light = 0.35F * Math.max(0.0F, 1.0F - (float)Math.sqrt(dx * dx + dy * dy));
				int at = y * width + x;
				argb[at] = round(x, y, width, height, ROUND * scale, around)
					| Picture.grain(lit(top, bottom, glow, 16, down, light), at * 3) << 16
					| Picture.grain(lit(top, bottom, glow, 8, down, light), at * 3 + 1) << 8
					| Picture.grain(lit(top, bottom, glow, 0, down, light), at * 3 + 2);
			}
		}
	}

	/** The red, green or blue of this light, {@code down} the picture. */
	private static float lit(final int top, final int bottom, final int glow, final int shift, final float down, final float light) {
		return Ease.mix(Ease.mix(top >> shift & 0xFF, bottom >> shift & 0xFF, down), glow >> shift & 0xFF, light);
	}

	/** The alpha of this pixel in a picture with round corners, unless the player wants them square. */
	static int round(final int x, final int y, final int width, final int height, final float radius, final boolean around) {
		if (Canvas.square) {
			return 0xFF000000;
		}
		float dx = Math.max(0.0F, radius - Math.min(x + 0.5F, width - x - 0.5F));
		float dy = Math.max(0.0F, radius - (around ? Math.min(y + 0.5F, height - y - 0.5F) : y + 0.5F));
		return Math.round(255.0F * Ease.clamp(radius + 0.5F - (float)Math.sqrt(dx * dx + dy * dy))) << 24;
	}
}
