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

package online.mistylauncher.client.draw;

/**
 * A soft picture made in code (a glow, a night sky) at the exact size it has on screen, with a
 * grain finer than what the eye sees: no steps in its gradients. It is made on another thread; the
 * one of the size before is stretched until the new one is there.
 */
public final class Picture {
	/** Fills an ARGB picture of this size; {@code scale} is the pixels for one unit. */
	public interface Painter {
		void paint(int[] argb, int width, int height, float scale);
	}

	/** How many times what the pictures are made from changed: a colour of the interface. */
	private static int changes;

	private final int texture;
	private final Painter painter;
	/** It is always this big, in pixels: {@link #part} draws what is in it. */
	private final boolean fixed;
	private int width;
	private int height;
	private boolean coming;
	/** {@link #changes} when it was made. */
	private int made;
	/** It was made at least once. */
	private boolean ready;

	/** {@code texture}: its number, from {@link Target#PICTURES}. */
	public Picture(final int texture, final Painter painter) {
		this.texture = texture;
		this.painter = painter;
		this.fixed = false;
	}

	/** One of this many pixels, whatever the window's size: several things in it, drawn with {@link #part}. */
	public Picture(final int texture, final int width, final int height, final Painter painter) {
		this.texture = texture;
		this.painter = painter;
		this.fixed = true;
		this.width = width;
		this.height = height;
	}

	/** A colour they are made with changed: those that fit the size of the window are made again. */
	public static void changed() {
		changes++;
	}

	/** Has it made at this size, in units, when it is not yet. */
	public void ask(final Canvas canvas, final float w, final float h) {
		if (this.fixed) {
			throw new IllegalStateException("drawn by parts only");
		}
		int wide = Math.max(1, Math.round(w * canvas.scale()));
		int high = Math.max(1, Math.round(h * canvas.scale()));
		if (this.coming || wide == this.width && high == this.height && this.made == changes) {
			return;
		}
		this.made = changes;
		this.coming = true;
		this.make(canvas, wide, high, () -> this.coming = false);
	}

	/** Has a picture of a fixed size made, when it is not yet. */
	public void ask(final Canvas canvas) {
		if (!this.coming) {
			// for good: it only changes when it is forgotten
			this.coming = true;
			this.make(canvas, this.width, this.height, null);
		}
	}

	/** One of a fixed size: what it is made from changed. It is made again when it is next asked for, and drawn as it was until then. */
	public void forget() {
		this.coming = false;
	}

	/** There is something to draw. */
	public boolean ready() {
		return this.ready;
	}

	private void make(final Canvas canvas, final int wide, final int high, final Runnable then) {
		this.width = wide;
		this.height = high;
		float scale = canvas.scale();
		canvas.later(() -> {
			int[] argb = new int[wide * high];
			this.painter.paint(argb, wide, high, scale);
			canvas.bring(this.texture, argb, wide, high, () -> {
				this.ready = true;
				if (then != null) {
					then.run();
				}
			});
		});
	}

	/** This part of a picture of a fixed size, in its pixels, drawn there. It is made at the first call, and shows a little later. */
	public void part(final Canvas canvas, final float x, final float y, final float w, final float h, final float left, final float top, final float wide, final float high, final int color) {
		this.ask(canvas);
		canvas.picture(this.texture, x, y, w, h, left / this.width, top / this.height, (left + wide) / this.width, (top + high) / this.height, color);
	}

	public void draw(final Canvas canvas, final float x, final float y, final float w, final float h, final int color) {
		this.ask(canvas, w, h);
		canvas.picture(this.texture, x, y, w, h, 0.0F, 0.0F, 1.0F, 1.0F, color);
	}

	/**
	 * One of the {@code columns} × {@code rows} equal parts of the picture, each {@code size} wide and high when it is
	 * made, centred there {@code grown} times as big; {@code mirrored}: its left side on the right.
	 */
	public void cell(final Canvas canvas, final int column, final int row, final int columns, final int rows, final float size, final float centerX, final float centerY,
		final float grown, final boolean mirrored, final int color) {
		this.ask(canvas, size * columns, size * rows);
		float half = size * grown / 2.0F;
		float u0 = (column + (mirrored ? 1.0F : 0.0F)) / columns;
		float u1 = (column + (mirrored ? 0.0F : 1.0F)) / columns;
		float v0 = (float)row / rows;
		float v1 = (row + 1.0F) / rows;
		if (grown == 1.0F) {
			canvas.picture(this.texture, centerX - half, centerY - half, half * 2.0F, half * 2.0F, u0, v0, u1, v1, color);
		} else {
			canvas.sprite(this.texture, centerX - half, centerY - half, half * 2.0F, half * 2.0F, u0, v0, u1, v1, color);
		}
	}

	/** The picture is the top left quarter of the whole, {@code w} × {@code h}: drawn four times, mirrored. */
	public void mirrored(final Canvas canvas, final float centerX, final float centerY, final float w, final float h, final int color) {
		this.ask(canvas, w, h);
		canvas.picture(this.texture, centerX - w, centerY - h, w, h, 0.0F, 0.0F, 1.0F, 1.0F, color);
		canvas.picture(this.texture, centerX, centerY - h, w, h, 1.0F, 0.0F, 0.0F, 1.0F, color);
		canvas.picture(this.texture, centerX - w, centerY, w, h, 0.0F, 1.0F, 1.0F, 0.0F, color);
		canvas.picture(this.texture, centerX, centerY, w, h, 1.0F, 1.0F, 0.0F, 0.0F, color);
	}

	/** For the painters: a whole number near this one, the grain that hides the steps of a gradient. {@code seed} must change at each call. */
	public static int grain(final float value, final int seed) {
		int h = seed * 0x9E3779B9;
		h ^= h >>> 15;
		h *= 0x85EBCA6B;
		h ^= h >>> 13;
		h *= 0xC2B2AE35;
		return (int)(value + ((h ^ h >>> 16) >>> 8) / 16777216.0F);
	}
}
