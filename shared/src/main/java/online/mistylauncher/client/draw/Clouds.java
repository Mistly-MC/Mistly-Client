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

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Mistly's clouds, made in Blockbench ({@code art/clouds.bbmodel}): the logo that lights up brick by
 * brick while the game loads, and the banks of clouds of the main menu. Every brick is a small
 * picture of {@code clouds.png}, moved and faded: no 3D to draw while the game is busy loading.
 * Lengths are in pixels of that picture; {@code scale} says how many units each one takes.
 */
public final class Clouds {
	public static final int FRONT = 0;
	public static final int LEFT = 1;
	public static final int RIGHT = 2;

	/** The clouds far behind are the same ones, in the colour of the night. */
	public static final int DAY = 0xFFFFFFFF;
	public static final int NIGHT = 0xFF546EB4;

	/** A brick on its way: comes fast, goes a little too far, settles (the keys of the Blockbench model). */
	private static final float[] FLIGHT_TIME = { 0.0F, 0.16F, 0.32F, 0.46F, 0.58F, 0.7F };
	private static final float[] FLIGHT_LEFT = { 1.0F, 0.38F, 0.08F, -0.035F, 0.008F, 0.0F };
	private static final float NOT_YET = Float.NaN;

	private static final class Brick {
		float x;
		float y;
		float w;
		float h;
		float u;
		float v;
		/** The same without the shadows of its neighbours (a brick of the logo), or empty (its bars). */
		float otherU;
		float otherV;
		float middleX;
		float middleY;
		float depth;
		/** The progress it comes at, and where from. */
		float at;
		float fromX;
		float fromY;
		int[] neighbours;
		float since = NOT_YET;
		// the jump into the menu's clouds
		float jumpAt;
		float jumpTime;
		float jumpHigh;
		float landing;
	}

	private static Clouds instance;

	private final float sheetWidth;
	private final float sheetHeight;
	private final float unit;
	private final Brick glass;
	private final Brick[] bars;
	private final Brick[] logo;
	private final Brick[][] banks = new Brick[3][];
	private int texture;
	private boolean jumping;

	/** Reads where each brick goes, once; call it early from another thread. */
	public static synchronized Clouds get() {
		if (instance == null) {
			try (InputStream file = Clouds.class.getResourceAsStream("/assets/misty/ui/clouds.bin")) {
				if (file == null) {
					throw new IOException("clouds.bin is not in the jar");
				}
				instance = new Clouds(new DataInputStream(new BufferedInputStream(file)));
			} catch (IOException e) {
				throw new IllegalStateException("Mistly's clouds cannot be read", e);
			}
		}
		return instance;
	}

	private Clouds(final DataInputStream in) throws IOException {
		this.sheetWidth = in.readUnsignedShort();
		this.sheetHeight = in.readUnsignedShort();
		this.unit = in.readUnsignedShort();
		this.glass = brick(in);
		this.bars = new Brick[in.readUnsignedByte()];
		for (int i = 0; i < this.bars.length; i++) {
			this.bars[i] = brick(in);
			this.bars[i].otherU = in.readUnsignedShort();
			this.bars[i].otherV = in.readUnsignedShort();
			this.bars[i].middleX = in.readShort();
			this.bars[i].middleY = in.readShort();
		}
		this.logo = new Brick[in.readUnsignedByte()];
		for (int i = 0; i < this.logo.length; i++) {
			Brick b = this.logo[i] = brick(in);
			b.otherU = in.readUnsignedShort();
			b.otherV = in.readUnsignedShort();
			b.middleX = in.readShort();
			b.middleY = in.readShort();
			b.at = in.readUnsignedShort() / 10000.0F;
			b.fromX = in.readShort();
			b.fromY = in.readShort();
			b.neighbours = new int[in.readUnsignedByte()];
			for (int n = 0; n < b.neighbours.length; n++) {
				b.neighbours[n] = in.readUnsignedByte();
			}
		}
		for (int bank = 0; bank < this.banks.length; bank++) {
			this.banks[bank] = new Brick[in.readUnsignedByte()];
			for (int i = 0; i < this.banks[bank].length; i++) {
				Brick b = this.banks[bank][i] = brick(in);
				b.middleX = in.readShort();
				b.depth = in.readShort() / 10.0F;
			}
		}
	}

	private static Brick brick(final DataInputStream in) throws IOException {
		Brick b = new Brick();
		b.x = in.readShort();
		b.y = in.readShort();
		b.w = in.readUnsignedShort();
		b.h = in.readUnsignedShort();
		b.u = in.readUnsignedShort();
		b.v = in.readUnsignedShort();
		return b;
	}

	// ── while the game loads ──

	/** The logo is dark again: a new loading starts. */
	public void unlight() {
		for (Brick b : this.logo) {
			b.since = NOT_YET;
		}
		this.jumping = false;
	}

	/**
	 * The logo around its middle: dark glass, its bricks coming as {@code progress} (0 to 1) goes,
	 * and the two strokes under it as the bar. {@code time} is in seconds.
	 */
	public void logo(final Canvas canvas, final float centerX, final float centerY, final float scale, final float progress, final float time) {
		this.choose(canvas, scale);
		float foot = this.foot(centerY, scale);
		this.draw(canvas, this.glass, this.glass.u, this.glass.v, centerX + this.glass.x * scale, foot + this.glass.y * scale, scale, this.glass.w, 1.0F, DAY);
		for (Brick b : this.logo) {
			if (b.since != b.since) {
				if (progress < b.at) {
					continue;
				}
				b.since = time;
			}
			float flown = Ease.still ? 10.0F : time - b.since;
			float left = flight(flown);
			float alpha = Ease.clamp(flown / 0.16F);
			// the shadows its neighbours cast come once they are all there
			float set = settled(b, time);
			for (int n : b.neighbours) {
				set = Math.min(set, settled(this.logo[n], time));
			}
			float x = centerX + (b.x + b.fromX * left) * scale;
			float y = foot + (b.y + b.fromY * left) * scale;
			if (set < 1.0F) {
				this.draw(canvas, b, b.otherU, b.otherV, x, y, scale, b.w, alpha, DAY);
			}
			this.draw(canvas, b, b.u, b.v, x, y, scale, b.w, alpha * set, DAY);
		}
		float length = 0.0F;
		for (Brick b : this.bars) {
			length += b.w;
		}
		float done = Ease.clamp(progress) * length;
		for (Brick b : this.bars) {
			float x = centerX + b.x * scale;
			float y = foot + b.y * scale;
			this.draw(canvas, b, b.otherU, b.otherV, x, y, scale, b.w, 1.0F, DAY);
			this.draw(canvas, b, b.u, b.v, x, y, scale, Ease.clamp(done, 0.0F, b.w), 1.0F, DAY);
			done -= b.w;
		}
	}

	private static float settled(final Brick b, final float time) {
		return b.since != b.since ? 0.0F : Ease.still ? 1.0F : Ease.clamp((time - b.since - 0.26F) / 0.34F);
	}

	/** The part of its way a brick still has to go, this long after it left. */
	private static float flight(final float time) {
		int last = FLIGHT_TIME.length - 1;
		if (time >= FLIGHT_TIME[last]) {
			return 0.0F;
		}
		int i = 0;
		while (i < last - 1 && time > FLIGHT_TIME[i + 1]) {
			i++;
		}
		float a = FLIGHT_LEFT[Math.max(0, i - 1)];
		float b = FLIGHT_LEFT[i];
		float c = FLIGHT_LEFT[i + 1];
		float d = FLIGHT_LEFT[Math.min(last, i + 2)];
		float u = (time - FLIGHT_TIME[i]) / (FLIGHT_TIME[i + 1] - FLIGHT_TIME[i]);
		return 0.5F * (2.0F * b + (c - a) * u + (2.0F * a - 5.0F * b + 4.0F * c - d) * u * u + (3.0F * b - a - 3.0F * c + d) * u * u * u);
	}

	// ── into the menu ──

	/**
	 * Once loaded, the logo comes apart: each brick jumps from where {@link #logo} drew it and dives
	 * into the menu's clouds, between {@code left} and {@code right}, at the height {@code sea}.
	 * {@code time} is the seconds since the jump.
	 */
	public void dive(final Canvas canvas, final float centerX, final float centerY, final float scale, final float left, final float right, final float sea, final float time) {
		if (!this.jumping) {
			this.jumping = true;
			for (int i = 0; i < this.logo.length; i++) {
				Brick b = this.logo[i];
				float across = this.across(b);
				b.jumpAt = 0.1F + 0.17F * (1.0F - across) + 0.07F * (1.0F - Ease.clamp(-b.middleY / this.unit / 13.0F)) + i * 0.618F % 1.0F * 0.06F;
				b.jumpTime = 0.74F;
				b.jumpHigh = 150.0F + 90.0F * (i * 0.382F % 1.0F);
			}
			for (int i = 0; i < this.bars.length; i++) {
				this.bars[i].jumpAt = 0.2F - i * 0.06F;
				this.bars[i].jumpTime = 0.66F;
				this.bars[i].jumpHigh = 60.0F;
			}
		}
		this.choose(canvas, scale);
		float foot = this.foot(centerY, scale);
		for (Brick b : this.logo) {
			b.landing = Ease.mix(left, right, this.across(b));
			this.jump(canvas, b, true, centerX, foot, scale, sea, time);
		}
		for (int i = 0; i < this.bars.length; i++) {
			this.bars[i].landing = Ease.mix(left, right, 0.3F + 0.4F * i);
			this.jump(canvas, this.bars[i], false, centerX, foot, scale, sea, time);
		}
	}

	private void jump(final Canvas canvas, final Brick b, final boolean shaded, final float centerX, final float foot, final float scale, final float sea, final float time) {
		float u = (time - b.jumpAt) / b.jumpTime;
		if (u >= 1.0F) {
			return;
		}
		float t = Ease.clamp(u);
		// it crouches before it jumps
		float crouch = u < 0.0F ? 9.0F * (float)Math.sin(Ease.clamp(time / b.jumpAt) * Math.PI) : 0.0F;
		float x = centerX + b.x * scale + (b.landing - centerX - b.middleX * scale) * t;
		float from = foot + b.y * scale;
		float y = from + (sea - from) * t * t * (1.55F - 0.55F * t) - 5.6F * b.jumpHigh * t * (1.0F - t) * (1.0F - t) + crouch;
		float alone = shaded ? Ease.clamp(u / 0.16F) : 0.0F;
		if (alone < 1.0F) {
			this.draw(canvas, b, b.u, b.v, x, y, scale, b.w, 1.0F, DAY);
		}
		this.draw(canvas, b, b.otherU, b.otherV, x, y, scale, b.w, alone, DAY);
	}

	private float across(final Brick b) {
		return Ease.clamp((b.middleX / this.unit + 10.0F) / 20.0F);
	}

	/** Where the bricks fall, the clouds sink and come back up. */
	private float ripple(final float x, final float time) {
		float y = 0.0F;
		for (Brick b : this.logo) {
			y += ripple(b, x, time);
		}
		for (Brick b : this.bars) {
			y += ripple(b, x, time);
		}
		return y;
	}

	private static float ripple(final Brick b, final float x, final float time) {
		float since = time - b.jumpAt - b.jumpTime;
		if (since <= 0.0F || since >= 1.8F) {
			return 0.0F;
		}
		return 0.512F * (float)(Math.sqrt(b.w) * Math.exp(-Math.abs(x - b.landing) / 170.0F - 3.6F * since) * Math.sin(12.0F * since));
	}

	/**
	 * A bank of clouds, the middle of its base at this place: a slow wave goes through it, and it
	 * slides by ({@code shiftX}, {@code shiftY}) with the mouse, more for what is closer.
	 * {@code fallen} is the seconds since the bricks of the logo jumped (under 0: they did not).
	 */
	public void bank(final Canvas canvas, final int bank, final float x, final float y, final float scale, final float time, final float shiftX, final float shiftY, final int tint, final float fallen) {
		this.choose(canvas, scale);
		boolean ripples = this.jumping && fallen > 0.0F && fallen < 3.2F;
		for (Brick b : this.banks[bank]) {
			float near = 1.0F + b.depth * 0.006F;
			float wave = Ease.still ? 0.0F : (float)Math.sin(time * 1.25664F - b.middleX / this.unit * 0.2F) * 0.16F * this.unit * scale;
			if (ripples) {
				wave += this.ripple(x + b.middleX * scale, fallen);
			}
			this.draw(canvas, b, b.u, b.v, x + b.x * scale + shiftX * near, y + b.y * scale + shiftY * near + wave, scale, b.w, 1.0F, tint);
		}
	}

	// ── drawing ──

	private float foot(final float centerY, final float scale) {
		return centerY + 6.5F * this.unit * scale;
	}

	/** On a small window the clouds are shrunk a lot: from the smaller picture, they stay clean. */
	private void choose(final Canvas canvas, final float scale) {
		this.texture = scale * canvas.pixels() <= 0.55F ? Target.CLOUDS_HALF : Target.CLOUDS;
	}

	/** {@code wide}: only this much of the brick, from its left. */
	private void draw(final Canvas canvas, final Brick b, final float u, final float v, final float x, final float y, final float scale, final float wide, final float alpha, final int tint) {
		if (alpha <= 0.004F || wide <= 0.0F) {
			return;
		}
		canvas.sprite(this.texture, x, y, wide * scale, b.h * scale, u / this.sheetWidth, v / this.sheetHeight, (u + wide) / this.sheetWidth, (v + b.h) / this.sheetHeight, Ease.fade(tint, alpha));
	}
}
