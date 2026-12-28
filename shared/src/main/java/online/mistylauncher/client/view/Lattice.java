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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ease;

/**
 * The grid the HUD is laid out on, over the whole window, from its middle: squares as wide as a slot of the
 * game's hotbar. They spread from the dock of the editor when it opens, and light up under the mouse and
 * under what one moves. Lengths are the pixels of the game's interface, as in {@link Magnet}.
 */
final class Lattice {
	/** A slot of the game's hotbar. */
	static final int SLOT = 20;
	/** They are never smaller than this, in units: with a small interface, one is several slots wide. */
	private static final float SMALLEST = 36.0F;
	private static final int LINE = 0xFFFFFFFF;
	private static final int LIGHT = 0xFF7CA2FF;
	/** The two lines through the middle are this much brighter. */
	private static final float MIDDLE = 2.6F;
	/** A square one leaves goes dark in this many seconds. */
	private static final float STAYS = 0.5F;
	/** The light around the mouse, and the ring of a wave, in squares. */
	private static final float AROUND = 5.0F;
	private static final float RING = 1.6F;

	/** A ring of light that leaves a point. */
	private static final class Wave {
		final float x;
		final float y;
		/** How far it goes, in squares, in how many seconds, and how bright it is at first. */
		final float reach;
		final float lasts;
		final float much;
		float age;

		Wave(final float x, final float y, final float reach, final float lasts, final float much) {
			this.x = x;
			this.y = y;
			this.reach = reach;
			this.lasts = lasts;
			this.much = much;
		}
	}

	/** How wide a square is. */
	int cell = SLOT;
	/** The corner of the first one, a little out of the window; the lines through the middle. */
	private int left;
	private int top;
	private int middleX;
	private int middleY;
	private int columns;
	private int rows;
	/** How lit each of them is, row after row. */
	private float[] lights = {};
	private final List<Wave> waves = new ArrayList<>();
	/** The first wave uncovers them. */
	private Wave first;

	/** How wide the squares are when one of our units is this many pixels. */
	static int cell(final float unit) {
		return SLOT * Math.max(1, (int)Math.ceil(SMALLEST * unit / SLOT));
	}

	/** Covers a window of this size, whose middle is there. */
	void cover(final int width, final int height, final int cell, final int x, final int y) {
		int left = Math.floorMod(x, cell);
		int top = Math.floorMod(y, cell);
		this.cell = cell;
		this.middleX = x;
		this.middleY = y;
		this.left = left == 0 ? 0 : left - cell;
		this.top = top == 0 ? 0 : top - cell;
		this.columns = Math.max(1, (width - this.left + cell - 1) / cell);
		this.rows = Math.max(1, (height - this.top + cell - 1) / cell);
		if (this.lights.length != this.columns * this.rows) {
			this.lights = new float[this.columns * this.rows];
		}
	}

	/** They are not there any more: the next wave uncovers them. */
	void close() {
		Arrays.fill(this.lights, 0.0F);
		this.waves.clear();
		this.first = null;
	}

	/** Uncovers them all from there. */
	void open(final float x, final float y) {
		this.first = Ease.still ? null : this.wave(x, y, (float)Math.hypot(this.columns, this.rows), 0.9F, 0.75F);
	}

	Wave wave(final float x, final float y, final float reach, final float lasts, final float much) {
		Wave wave = new Wave(x, y, reach, lasts, much);
		if (!Ease.still) {
			this.waves.add(wave);
		}
		return wave;
	}

	/** Lights the squares this touches. */
	void light(final Magnet.Box box, final float much) {
		int right = Math.min(this.columns - 1, Math.floorDiv(box.x + box.w - 1 - this.left, this.cell));
		int bottom = Math.min(this.rows - 1, Math.floorDiv(box.y + box.h - 1 - this.top, this.cell));
		for (int row = Math.max(0, Math.floorDiv(box.y - this.top, this.cell)); row <= bottom; row++) {
			for (int column = Math.max(0, Math.floorDiv(box.x - this.left, this.cell)); column <= right; column++) {
				int at = row * this.columns + column;
				this.lights[at] = Math.max(this.lights[at], much);
			}
		}
	}

	/** Time goes by: the lights go out, the waves go on. */
	void pass(final float seconds) {
		for (int i = 0; i < this.lights.length; i++) {
			this.lights[i] = Math.max(0.0F, this.lights[i] - Ease.step(seconds, STAYS));
		}
		for (int i = this.waves.size() - 1; i >= 0; i--) {
			Wave wave = this.waves.get(i);
			wave.age += seconds;
			if (wave.age >= wave.lasts) {
				this.waves.remove(i);
				if (wave == this.first) {
					this.first = null;
				}
				continue;
			}
			float gone = wave.age / wave.lasts;
			float front = this.front(wave);
			float much = wave.much * (1.0F - gone);
			for (int at = 0; at < this.lights.length; at++) {
				float near = 1.0F - Math.abs(this.away(at, wave.x, wave.y) - front) / RING;
				if (near > 0.0F) {
					this.lights[at] = Math.max(this.lights[at], near * much);
				}
			}
		}
	}

	/** How far its ring is, in squares. */
	private float front(final Wave wave) {
		float left = 1.0F - Ease.clamp(wave.age / wave.lasts);
		return wave.reach * (1.0F - left * left);
	}

	/** From the middle of this square to there, in squares. */
	private float away(final int at, final float x, final float y) {
		float across = this.left + (at % this.columns + 0.5F) * this.cell - x;
		float down = this.top + (at / this.columns + 0.5F) * this.cell - y;
		return (float)Math.sqrt(across * across + down * down) / this.cell;
	}

	/**
	 * Draws them. {@code unit}: the game's pixels in one of ours; {@code strong}: how much one sees the
	 * lines; they are brighter around (x, y), up to {@code around} times the usual.
	 */
	void draw(final Canvas canvas, final float unit, final float strong, final float x, final float y, final float around) {
		float size = this.cell / unit;
		for (int i = 0; i < this.lights.length; i++) {
			if (this.lights[i] > 0.01F) {
				canvas.rect(this.x(i % this.columns, unit), this.y(i / this.columns, unit), size, size, Ease.fade(LIGHT, this.lights[i] * 0.42F));
			}
		}
		float thin = Math.max(1, Math.round(canvas.scale())) / canvas.scale();
		if (this.first == null) {
			for (int column = 0; column < this.columns; column++) {
				canvas.rect(this.x(column, unit), 0.0F, thin, canvas.height(), Ease.fade(LINE, this.across(column, strong)));
			}
			for (int row = 0; row < this.rows; row++) {
				canvas.rect(0.0F, this.y(row, unit), canvas.width(), thin, Ease.fade(LINE, this.down(row, strong)));
			}
		} else {
			float front = this.front(this.first);
			for (int i = 0; i < this.lights.length; i++) {
				this.corner(canvas, unit, thin, i, strong * Ease.clamp((front - this.away(i, this.first.x, this.first.y)) / RING));
			}
		}
		if (around <= 0.0F) {
			return;
		}
		int right = Math.min(this.columns - 1, (int)Math.floor((x - this.left) / this.cell + AROUND));
		int bottom = Math.min(this.rows - 1, (int)Math.floor((y - this.top) / this.cell + AROUND));
		for (int row = Math.max(0, (int)Math.floor((y - this.top) / this.cell - AROUND)); row <= bottom; row++) {
			for (int column = Math.max(0, (int)Math.floor((x - this.left) / this.cell - AROUND)); column <= right; column++) {
				float near = Ease.clamp(1.0F - this.away(row * this.columns + column, x, y) / AROUND);
				this.corner(canvas, unit, thin, row * this.columns + column, near * near * around);
			}
		}
	}

	/** The line over a square and the one on its left. */
	private void corner(final Canvas canvas, final float unit, final float thin, final int at, final float strong) {
		if (strong > 0.004F) {
			float x = this.x(at % this.columns, unit);
			float y = this.y(at / this.columns, unit);
			float size = this.cell / unit;
			canvas.rect(x, y, size, thin, Ease.fade(LINE, this.down(at / this.columns, strong)));
			canvas.rect(x, y, thin, size, Ease.fade(LINE, this.across(at % this.columns, strong)));
		}
	}

	/** How much one sees of the line on the left of this column. */
	private float across(final int column, final float strong) {
		return this.left + column * this.cell == this.middleX ? Math.min(1.0F, strong * MIDDLE) : strong;
	}

	/** And of the one over this row. */
	private float down(final int row, final float strong) {
		return this.top + row * this.cell == this.middleY ? Math.min(1.0F, strong * MIDDLE) : strong;
	}

	private float x(final int column, final float unit) {
		return (this.left + column * this.cell) / unit;
	}

	private float y(final int row, final float unit) {
		return (this.top + row * this.cell) / unit;
	}
}
