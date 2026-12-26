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
import java.util.HashMap;
import java.util.Map;

/**
 * The outlines of the interface: the Geist font and the icons, from {@code outlines.bin} (made by
 * {@code art/interface.mjs}). Lengths are in thousandths of the font's size for the letters, and
 * of the icon's grid (24 wide) for the icons.
 */
public final class Outlines {
	public static final int REGULAR = 0;
	public static final int MEDIUM = 1;
	public static final int SEMIBOLD = 2;

	/** A shape's lines, one after the other: x, y, x, y… ({@code curve}: this point only bends the line, for the letters). */
	static final class Shape {
		int advance;
		float[][] points;
		boolean[][] curve;
	}

	private static Outlines instance;

	private final float em;
	/** The middle of the capitals above the baseline: where a line of text is centred. */
	final float middle;
	private final Map<Integer, Shape>[] weights;
	private final Shape[][] ascii;
	private final short[] kerning = new short[128 * 128];
	private final Map<String, Shape> icons = new HashMap<>();

	/** Reads the file once; call it early from another thread, so that the first screen finds it ready. */
	public static synchronized Outlines get() {
		if (instance == null) {
			try (InputStream file = Outlines.class.getResourceAsStream("/assets/misty/ui/outlines.bin")) {
				if (file == null) {
					throw new IOException("outlines.bin is not in the jar");
				}
				instance = new Outlines(new DataInputStream(new BufferedInputStream(file, 1 << 16)));
			} catch (IOException e) {
				throw new IllegalStateException("Mistly's font cannot be read", e);
			}
		}
		return instance;
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private Outlines(final DataInputStream in) throws IOException {
		this.em = in.readUnsignedShort();
		float ascent = in.readShort();
		float descent = in.readShort();
		in.readShort();
		this.middle = (ascent + descent) / 2.0F / this.em;
		this.weights = new Map[in.readUnsignedByte()];
		this.ascii = new Shape[this.weights.length][128];
		for (int w = 0; w < this.weights.length; w++) {
			Map<Integer, Shape> letters = new HashMap<>();
			for (int left = in.readUnsignedShort(); left > 0; left--) {
				int letter = in.readUnsignedShort();
				Shape shape = new Shape();
				shape.advance = in.readUnsignedShort();
				shape.points = new float[in.readUnsignedByte()][];
				shape.curve = new boolean[shape.points.length][];
				for (int c = 0; c < shape.points.length; c++) {
					int count = in.readUnsignedByte();
					float[] points = shape.points[c] = new float[count * 2];
					boolean[] curve = shape.curve[c] = new boolean[count];
					for (int p = 0; p < count; p++) {
						int x = in.readShort();
						curve[p] = (x & 1) == 0;
						points[p * 2] = (x >> 1) / this.em;
						points[p * 2 + 1] = in.readShort() / this.em;
					}
				}
				letters.put(letter, shape);
				if (letter < 128) {
					this.ascii[w][letter] = shape;
				}
			}
			this.weights[w] = letters;
		}
		for (int left = in.readUnsignedShort(); left > 0; left--) {
			int pair = in.readUnsignedByte() << 7 | in.readUnsignedByte();
			this.kerning[pair] = in.readShort();
		}
		for (int left = in.readUnsignedByte(); left > 0; left--) {
			byte[] name = new byte[in.readUnsignedByte()];
			in.readFully(name);
			Shape shape = new Shape();
			shape.points = new float[in.readUnsignedByte()][];
			for (int c = 0; c < shape.points.length; c++) {
				float[] points = shape.points[c] = new float[in.readUnsignedByte() * 2];
				for (int p = 0; p < points.length; p++) {
					points[p] = in.readShort() / 24000.0F;
				}
			}
			this.icons.put(new String(name, java.nio.charset.StandardCharsets.ISO_8859_1), shape);
		}
	}

	/** The letter in this weight, or null when the font does not have it. */
	Shape letter(final int weight, final int letter) {
		return letter < 128 ? this.ascii[weight][letter] : this.weights[weight].get(letter);
	}

	Shape icon(final String name) {
		Shape icon = this.icons.get(name);
		if (icon == null) {
			throw new IllegalArgumentException("No icon named " + name);
		}
		return icon;
	}

	float advance(final Shape letter) {
		return letter.advance / this.em;
	}

	/** How much closer these two letters are, in ems (an accent changes nothing: é is e). */
	float kerning(final int before, final int after) {
		int a = plain(before);
		int b = plain(after);
		return a < 128 && b < 128 ? this.kerning[a << 7 | b] / this.em : 0.0F;
	}

	private static final String ACCENTED = "ÀÁÂÃÄÅÇÈÉÊËÌÍÎÏÑÒÓÔÕÖØÙÚÛÜÝàáâãäåçèéêëìíîïñòóôõöøùúûüýÿ’";
	private static final String PLAIN = "AAAAAACEEEEIIIINOOOOOOUUUUYaaaaaaceeeeiiiinoooooouuuuyy'";

	private static int plain(final int letter) {
		if (letter < 128) {
			return letter;
		}
		int at = ACCENTED.indexOf(letter);
		return at < 0 ? letter : PLAIN.charAt(at);
	}
}
