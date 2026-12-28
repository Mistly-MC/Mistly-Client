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

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

/**
 * Small square pictures side by side in one texture, so that a page full of them is drawn in one go:
 * the game's own items, with sharp pixels whatever the window's size, and pictures made in code. Each
 * has a grey copy, for what is turned off.
 */
public final class Sprites {
	/** Where the game's pictures come from. Called on the pictures' thread. */
	public interface Source {
		Pixels open(String name) throws IOException;
	}

	/** One of them; {@link Sprites#item} and {@link Sprites#made} make it. */
	public static final class Sprite {
		private final int index;
		final float size;
		private final Picture.Painter painter;
		private final String[] layers;
		private final int[] tints;

		private Sprite(final int index, final float size, final Picture.Painter painter, final String[] layers, final int[] tints) {
			this.index = index;
			this.size = size;
			this.painter = painter;
			this.layers = layers;
			this.tints = tints;
		}
	}

	/** All of them at one size, in one texture: in colour above, in grey below. */
	private static final class Sheet {
		final int texture;
		final int times;
		/** What it was made for; 0: not made yet. */
		float scale;
		boolean coming;
		int width;
		int height;
		int[] left = {};
		int[] top = {};
		int[] sizes = {};

		Sheet(final int texture, final int times) {
			this.texture = texture;
			this.times = times;
		}
	}

	/** The widest texture that every graphics card takes, by far. */
	private static final int WIDEST = 4096;

	private final Source source;
	private final Sheet[] sheets;
	private final List<Sprite> all = new ArrayList<>();
	/** Those asked for so far: the same one asked again is the same sprite. */
	private final Map<String, Sprite> known = new HashMap<>();

	/** {@code textures}: the numbers of the textures for the normal size, for twice that size, and so on. */
	public Sprites(final Source source, final int... textures) {
		this.source = source;
		this.sheets = new Sheet[textures.length];
		for (int i = 0; i < textures.length; i++) {
			this.sheets[i] = new Sheet(textures[i], i + 1);
		}
	}

	/** One of the game's pictures, about this big in units: its pixels stay whole. */
	public Sprite item(final float size, final String name) {
		return this.sprite(name + ' ' + size, index -> new Sprite(index, size, null, new String[] { name }, new int[] { 0xFFFFFF }));
	}

	/** One made of two: {@code under} in this colour, then {@code over} as it is (a potion and its bottle). */
	public Sprite item(final float size, final String under, final int tint, final String over) {
		return this.sprite(under + ' ' + tint + ' ' + over + ' ' + size, index -> new Sprite(index, size, null, new String[] { under, over }, new int[] { tint, 0xFFFFFF }));
	}

	/** One made in code, under a name of its own. */
	public Sprite made(final String name, final float size, final Picture.Painter painter) {
		return this.sprite(name, index -> new Sprite(index, size, painter, null, null));
	}

	private Sprite sprite(final String name, final IntFunction<Sprite> make) {
		Sprite sprite = this.known.get(name);
		if (sprite == null) {
			sprite = make.apply(this.all.size());
			this.all.add(sprite);
			this.known.put(name, sprite);
		}
		return sprite;
	}

	/** The game's pictures changed (another resource pack): they are read again when they are next drawn. */
	public void forget() {
		for (Sheet sheet : this.sheets) {
			sheet.scale = 0.0F;
		}
	}

	/** Makes them all now, at their normal size, for them to be there when the first one is drawn. */
	public void ready(final Canvas canvas) {
		Sheet sheet = this.sheets[0];
		if (sheet.scale != canvas.scale() && !sheet.coming) {
			this.make(canvas, sheet);
		}
	}

	/** How wide it is on screen, in units, {@code times} its normal size. */
	public float width(final Canvas canvas, final Sprite sprite, final int times) {
		Sheet sheet = this.sheets[times - 1];
		return sprite.index < sheet.sizes.length ? sheet.sizes[sprite.index] / canvas.scale() : sprite.size * times;
	}

	/** Draws it centred here, from grey ({@code lit} 0) to its colours (1). */
	public void draw(final Canvas canvas, final Sprite sprite, final int times, final float centerX, final float centerY, final float lit) {
		Sheet sheet = this.sheets[times - 1];
		if ((sheet.scale != canvas.scale() || sprite.index >= sheet.sizes.length) && !sheet.coming) {
			this.make(canvas, sheet);
		}
		if (sprite.index >= sheet.sizes.length || sheet.sizes[sprite.index] == 0) {
			return;
		}
		int size = sheet.sizes[sprite.index];
		float u0 = sheet.left[sprite.index] / (float)sheet.width;
		float u1 = (sheet.left[sprite.index] + size) / (float)sheet.width;
		float top = sheet.top[sprite.index];
		float grey = top + sheet.height / 2;
		if (lit < 1.0F) {
			canvas.stamp(sheet.texture, centerX, centerY, size, u0, grey / sheet.height, u1, (grey + size) / sheet.height, 0xFFFFFFFF);
		}
		if (lit > 0.0F) {
			canvas.stamp(sheet.texture, centerX, centerY, size, u0, top / sheet.height, u1, (top + size) / sheet.height, Ease.fade(0xFFFFFFFF, lit));
		}
	}

	private void make(final Canvas canvas, final Sheet sheet) {
		sheet.coming = true;
		float scale = canvas.scale();
		List<Sprite> all = new ArrayList<>(this.all);
		canvas.later(() -> {
			int count = all.size();
			int[] left = new int[count];
			int[] top = new int[count];
			int[] sizes = new int[count];
			Pixels[][] layers = new Pixels[count][];
			all.parallelStream().filter(sprite -> sprite.painter == null).forEach(sprite -> layers[sprite.index] = this.read(sprite));
			int width = 1;
			int pen = 0;
			int row = 0;
			int high = 1;
			for (Sprite sprite : all) {
				float wanted = sprite.size * sheet.times * scale;
				int size = Math.max(1, Math.round(wanted));
				if (sprite.painter == null) {
					int own = layers[sprite.index].length == 0 ? 0 : layers[sprite.index][0].width;
					// a whole number of pixels for one of its own, unless it has more than there are here
					size = own == 0 ? 0 : own <= wanted * 1.3F ? own * Math.max(1, Math.round(wanted / own)) : size;
				}
				if (pen + size > WIDEST) {
					pen = 0;
					row = high;
				}
				left[sprite.index] = pen;
				top[sprite.index] = row;
				sizes[sprite.index] = size;
				pen += size + 1;
				width = Math.max(width, pen);
				high = Math.max(high, row + size + 1);
			}
			int wide = width;
			int whole = high * 2;
			int[] argb = new int[wide * whole];
			// each has a part of the picture of its own
			all.parallelStream().forEach(sprite -> {
				int size = sizes[sprite.index];
				int from = left[sprite.index];
				int above = top[sprite.index];
				if (sprite.painter != null) {
					int[] made = new int[size * size];
					sprite.painter.paint(made, size, size, scale * sheet.times);
					for (int y = 0; y < size; y++) {
						System.arraycopy(made, y * size, argb, (above + y) * wide + from, size);
					}
				} else if (size > 0) {
					for (Pixels layer : layers[sprite.index]) {
						layer.shrink(argb, wide, from, above, size, size);
					}
				}
			});
			for (int i = 0; i < argb.length / 2; i++) {
				int color = argb[i];
				int grey = Math.round(((color >> 16 & 0xFF) * 0.2126F + (color >> 8 & 0xFF) * 0.7152F + (color & 0xFF) * 0.0722F) * 0.55F);
				argb[argb.length / 2 + i] = color & 0xFF000000 | grey * 0x10101;
			}
			canvas.bring(sheet.texture, argb, wide, whole, () -> {
				sheet.left = left;
				sheet.top = top;
				sheet.sizes = sizes;
				sheet.width = wide;
				sheet.height = whole;
				sheet.scale = scale;
				sheet.coming = false;
			});
		});
	}

	/** Its layers, in their colours; none when the game does not have it. */
	private Pixels[] read(final Sprite sprite) {
		Pixels[] layers = new Pixels[sprite.layers.length];
		for (int i = 0; i < layers.length; i++) {
			try {
				Pixels file = this.source.open(sprite.layers[i]);
				// the first square of a picture that moves
				int[] argb = new int[file.width * file.width];
				for (int at = 0; at < Math.min(argb.length, file.argb.length); at++) {
					int color = file.argb[at];
					int tint = sprite.tints[i];
					argb[at] = color & 0xFF000000 | (color >> 16 & 0xFF) * (tint >> 16 & 0xFF) / 255 << 16
						| (color >> 8 & 0xFF) * (tint >> 8 & 0xFF) / 255 << 8 | (color & 0xFF) * (tint & 0xFF) / 255;
				}
				layers[i] = new Pixels(file.width, file.width, argb);
			} catch (IOException e) {
				return new Pixels[0];
			}
		}
		return layers;
	}
}
