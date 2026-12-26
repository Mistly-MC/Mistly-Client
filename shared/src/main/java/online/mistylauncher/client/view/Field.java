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

import java.util.function.Consumer;
import java.util.function.IntConsumer;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Type;

/**
 * A place to write in. A text box of the game, invisible, takes the keys (and the clipboard, the
 * accents…) and tells it what it holds; the view draws it.
 */
public final class Field extends Spot {
	private static final int CHOSEN = 0x5985ADFF;

	public final int max;
	public String text;
	public final Consumer<String> change;
	/** Between which letters the caret is; {@code anchor} is the other end of what is selected. */
	public int caret;
	public int anchor;
	public boolean writing;
	/** The first click takes all of it: what one types then replaces it. */
	public boolean whole;
	/** Puts the caret of the game's box before this letter. */
	public IntConsumer place;
	/** The mouse was clicked there; under 0: it was not. */
	public float clicked = -1.0F;
	/** Where the caret was drawn, in pixels: the input methods write next to it (Japanese, Chinese…). */
	public float caretX;
	public float caretY;
	private float shift;
	private float since;
	private int before;

	public Field(final String label, final String text, final int max, final Consumer<String> change) {
		super(label, null);
		this.text = text;
		this.max = max;
		this.change = change;
	}

	/** The text on this width, moved so that the caret is always in it; {@code hint} while it is empty. */
	void draw(final Canvas canvas, final Type type, final float x, final float centerY, final float w, final String hint, final float time) {
		int at = Math.min(this.caret, this.text.length());
		float before = canvas.width(type, this.text.substring(0, at));
		float all = canvas.width(type, this.text);
		if (this.writing) {
			this.shift = Ease.clamp(this.shift, before - w + 3.0F, before);
		}
		this.shift = Ease.clamp(this.shift, 0.0F, Math.max(0.0F, all - w + 3.0F));
		if (this.clicked >= 0.0F && this.place != null) {
			this.place.accept(this.letter(canvas, type, this.clicked - x + this.shift));
			this.clicked = -1.0F;
		}
		if (at != this.before) {
			this.before = at;
			this.since = time;
		}
		this.caretX = canvas.pixelX(x - this.shift + before);
		this.caretY = canvas.pixelY(centerY);
		float half = type.size * 0.62F;
		canvas.push();
		canvas.clip(x, centerY - half * 2.0F, w, half * 4.0F);
		if (this.writing && this.anchor != at) {
			float other = canvas.width(type, this.text.substring(0, Math.min(this.anchor, this.text.length())));
			canvas.round(x - this.shift + Math.min(before, other), centerY - half, Math.abs(other - before), half * 2.0F, 4.0F, CHOSEN);
		}
		if (this.text.isEmpty()) {
			canvas.text(type, hint, x, centerY, View.DIM);
		} else {
			canvas.text(type, this.text, x - this.shift, centerY, View.TEXT);
		}
		// it blinks, but stays while one writes
		if (this.writing && (time - this.since) % 1.0F < 0.55F) {
			canvas.rect(x - this.shift + before, centerY - half, 2.0F, half * 2.0F, View.WHITE);
		}
		canvas.pop();
	}

	/** The letter the nearest to this place. */
	private int letter(final Canvas canvas, final Type type, final float x) {
		float left = 0.0F;
		for (int i = 0; i < this.text.length(); i++) {
			float right = canvas.width(type, this.text.substring(0, i + 1));
			if (x < (left + right) / 2.0F) {
				return i;
			}
			left = right;
		}
		return this.text.length();
	}
}
