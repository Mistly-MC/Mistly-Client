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

/** What the HUD editor puts over the modules: their frames, and a bar that keeps out of their way. */
public final class EditorView extends View {
	private static final float BAR = 76.0F;
	private static final float HINTS = 74.0F;
	private static final float BUTTON_HIGH = 52.0F;
	/** Where the bar goes, from the top (0) to the bottom (1) of the window: the first one free of modules. */
	private static final float[] PLACES = {0.5F, 0.34F, 0.66F, 0.18F, 0.82F};

	private static final Type TITLE = bold(23.0F, -0.02F);
	private static final Type LABEL = bold(17.0F, -0.01F);
	private static final Type ACTION = bold(19.0F, -0.015F);
	private static final Type HINT = medium(18.0F, -0.01F);

	public final Spot options = new Spot("", null);
	public final Spot reset = new Spot("", null);
	public final Spot done = new Spot("", null);
	private String title = "";
	private String[] hints = {"", ""};
	private float barX;
	private float barY = -1.0F;
	private float barW;
	/** How much the bar is there: it leaves while a module is moved. */
	private float shown = 1.0F;
	private boolean busy;
	/** The places the modules leave free, found again at each frame. */
	private final boolean[] taken = new boolean[PLACES.length];

	public EditorView() {
		this.spots.add(this.options);
		this.spots.add(this.reset);
		this.spots.add(this.done);
	}

	public void clear(final String title, final String hint, final String more) {
		this.title = title;
		this.hints = new String[] {hint, more};
		this.barY = -1.0F;
		this.shown = 0.0F;
	}

	/** At the start of a frame; {@code busy}: a module is being moved, or made bigger. */
	public void start(final Canvas canvas, final float time, final float mouseX, final float mouseY, final boolean busy) {
		this.frame(time, mouseX, mouseY);
		this.busy = busy;
		this.barW = 24.0F + 44.0F + 14.0F + canvas.width(TITLE, this.title) + 40.0F + this.wide(canvas, this.options) + 8.0F + this.wide(canvas, this.reset) + 8.0F
			+ this.wide(canvas, this.done) + 12.0F;
		this.barX = (canvas.width() - this.barW) / 2.0F;
		for (int i = 0; i < PLACES.length; i++) {
			this.taken[i] = false;
		}
	}

	private float wide(final Canvas canvas, final Spot spot) {
		return canvas.width(ACTION, spot.label) + 44.0F;
	}

	/** The mouse is on the bar: what is under it cannot be taken. */
	public boolean onBar(final float x, final float y) {
		return this.shown > 0.5F && !this.busy && x >= this.barX && x < this.barX + this.barW && y >= this.barY && y < this.barY + BAR;
	}

	/** A module: its frame, in white when the mouse is on it, with the handle in its corner. */
	public void module(final Canvas canvas, final float x, final float y, final float w, final float h, final boolean over, final boolean handle, final boolean onHandle) {
		canvas.ring(x - 3.0F, y - 3.0F, w + 6.0F, h + 6.0F, 9.0F, 2.0F, over ? WHITE : 0x80FFFFFF);
		if (handle) {
			canvas.disc(x + w + 1.0F, y + h + 1.0F, onHandle ? 11.0F : 9.0F, INK);
			canvas.disc(x + w + 1.0F, y + h + 1.0F, onHandle ? 8.0F : 6.0F, WHITE);
		}
		for (int i = 0; i < PLACES.length; i++) {
			float top = place(canvas, i);
			this.taken[i] |= x < this.barX + this.barW + 12.0F && x + w > this.barX - 12.0F && y - 56.0F < top + BAR + HINTS && y + h > top - 12.0F;
		}
	}

	private static float place(final Canvas canvas, final int i) {
		return PLACES[i] * canvas.height() - (BAR + HINTS) / 2.0F;
	}

	/** What the module under the mouse is: above it, or under it when it is at the top. */
	public void label(final Canvas canvas, final String text, final float x, final float y, final float w, final float h) {
		float wide = canvas.width(LABEL, text) + 28.0F;
		float left = Ease.clamp(x + (w - wide) / 2.0F, 8.0F, Math.max(8.0F, canvas.width() - wide - 8.0F));
		float top = y - 48.0F >= 6.0F ? y - 48.0F : y + h + 14.0F;
		canvas.round(left, top, wide, 36.0F, 12.0F, INK);
		canvas.text(LABEL, text, left + 14.0F, top + 18.0F, TEXT);
	}

	/** The module is in the middle of the window. */
	public void middle(final Canvas canvas, final boolean across, final boolean down) {
		if (across) {
			canvas.rect(canvas.width() / 2.0F - 1.0F, 0.0F, 2.0F, canvas.height(), 0x80FFFFFF);
		}
		if (down) {
			canvas.rect(0.0F, canvas.height() / 2.0F - 1.0F, canvas.width(), 2.0F, 0x80FFFFFF);
		}
	}

	/** The bar, above everything. */
	public void bar(final Canvas canvas) {
		int free = 0;
		while (free < PLACES.length && this.taken[free]) {
			free++;
		}
		float aim = Math.round(place(canvas, free == PLACES.length ? 0 : free));
		if (!this.busy) {
			// not while one moves a module: it would run away from it
			this.barY = this.barY < 0.0F || this.shown < 0.05F ? aim : Ease.mix(this.barY, aim, Ease.follow(this.passed, 14.0F));
		}
		this.shown = Ease.mix(this.shown, this.busy ? 0.0F : 1.0F, Ease.follow(this.passed, 18.0F));
		float y = this.barY;
		float right = this.barX + this.barW - 12.0F;
		right = this.put(canvas, this.done, right, y);
		right = this.put(canvas, this.reset, right, y);
		this.put(canvas, this.options, right, y);
		this.hover();
		if (this.shown < 0.01F) {
			return;
		}
		canvas.push();
		canvas.fade(this.shown);
		canvas.round(this.barX, y, this.barW, BAR, 26.0F, 0xF2000000);
		canvas.brand(this.barX + 14.0F, y + 14.0F, 48, 1.0F);
		canvas.text(TITLE, this.title, this.barX + 78.0F, y + BAR / 2.0F, TEXT);
		this.action(canvas, this.options, false);
		this.action(canvas, this.reset, false);
		this.action(canvas, this.done, true);
		float middle = canvas.width() / 2.0F;
		for (int i = 0; i < 2; i++) {
			float wide = canvas.width(HINT, this.hints[i]) + 32.0F;
			canvas.round(middle - wide / 2.0F, y + BAR + 8.0F + i * 36.0F, wide, 32.0F, 16.0F, 0x99000000);
			canvas.centered(HINT, this.hints[i], middle, y + BAR + 24.0F + i * 36.0F, i == 0 ? TEXT : MUTED);
		}
		canvas.pop();
	}

	private float put(final Canvas canvas, final Spot spot, final float right, final float y) {
		float w = this.wide(canvas, spot);
		spot.at(right - w, y + (BAR - BUTTON_HIGH) / 2.0F, w, BUTTON_HIGH);
		spot.enabled = !this.busy;
		return right - w - 8.0F;
	}

	private void action(final Canvas canvas, final Spot spot, final boolean white) {
		canvas.round(spot.x, spot.y, spot.w, spot.h, 15.0F, white ? Ease.blend(TEXT, WHITE, spot.glow) : Ease.blend(BUTTON, BUTTON_OVER, spot.glow));
		canvas.centered(ACTION, spot.label, spot.x + spot.w / 2.0F, spot.y + spot.h / 2.0F, white ? INK : TEXT);
		if (spot.focused) {
			canvas.ring(spot.x - 3.0F, spot.y - 3.0F, spot.w + 6.0F, spot.h + 6.0F, 18.0F, 2.0F, WHITE);
		}
	}
}
