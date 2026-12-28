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
 * Mistly's clouds, made in Blockbench ({@code art/clouds.bbmodel}): the banks of clouds of the main menu,
 * of the profile and of the wardrobe. Every brick is a small picture of {@code clouds.png}, moved: no 3D
 * to draw. Lengths are in pixels of that picture; {@code scale} says how many units each one takes.
 */
public final class Clouds {
	public static final int FRONT = 0;
	public static final int LEFT = 1;
	public static final int RIGHT = 2;

	/** The clouds far behind are the same ones, in the colour of the night. */
	public static final int DAY = 0xFFFFFFFF;
	public static final int NIGHT = 0xFF546EB4;

	private static final class Brick {
		float x;
		float y;
		float w;
		float h;
		float u;
		float v;
		float middleX;
		float depth;
	}

	private static Clouds instance;

	private final float sheetWidth;
	private final float sheetHeight;
	private final float unit;
	private final Brick[][] banks = new Brick[3][];
	private int texture;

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
		// the logo in bricks that the file starts with: the interface has a flat one (Canvas.mark)
		skip(in, 12);
		skip(in, in.readUnsignedByte() * 20);
		for (int left = in.readUnsignedByte(); left > 0; left--) {
			skip(in, 26);
			skip(in, in.readUnsignedByte());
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

	private static void skip(final DataInputStream in, final int bytes) throws IOException {
		in.readFully(new byte[bytes]);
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

	// ── drawing ──

	/**
	 * A bank of clouds, the middle of its base at this place: a slow wave goes through it, and it
	 * slides by ({@code shiftX}, {@code shiftY}) with the mouse, more for what is closer.
	 */
	public void bank(final Canvas canvas, final int bank, final float x, final float y, final float scale, final float time, final float shiftX, final float shiftY, final int tint) {
		this.choose(canvas, scale);
		for (Brick b : this.banks[bank]) {
			float near = 1.0F + b.depth * 0.006F;
			float wave = Ease.still ? 0.0F : (float)Math.sin(time * 1.25664F - b.middleX / this.unit * 0.2F) * 0.16F * this.unit * scale;
			this.draw(canvas, b, x + b.x * scale + shiftX * near, y + b.y * scale + shiftY * near + wave, scale, tint);
		}
	}

	/** On a small window the clouds are shrunk a lot: from the smaller picture, they stay clean. */
	private void choose(final Canvas canvas, final float scale) {
		this.texture = scale * canvas.pixels() <= 0.55F ? Target.CLOUDS_HALF : Target.CLOUDS;
	}

	private void draw(final Canvas canvas, final Brick b, final float x, final float y, final float scale, final int tint) {
		canvas.sprite(this.texture, x, y, b.w * scale, b.h * scale, b.u / this.sheetWidth, b.v / this.sheetHeight, (b.u + b.w) / this.sheetWidth, (b.v + b.h) / this.sheetHeight, tint);
	}
}
