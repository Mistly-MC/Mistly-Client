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

import java.util.function.BooleanSupplier;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.draw.Type;

/**
 * What a module looks like: on its tile, and twice as big on its page. The texts and the icons of all
 * the tiles are drawn first, then all their pictures: each time in one go.
 */
public abstract class Preview {
	/** The icon it is made of; null: it is something else. */
	String icon;
	private static final Type[] VALUE = { View.bold(32.0F, -0.03F), View.bold(64.0F, -0.03F) };
	private static final Type[] UNIT = { View.medium(21.0F, 0.0F), View.medium(42.0F, 0.0F) };
	private static final Type[] NAME = { View.bold(21.0F, -0.01F), View.bold(42.0F, -0.01F) };
	private static final Type[] UNDER = { View.medium(19.0F, 0.0F), View.medium(38.0F, 0.0F) };
	private static final Type[] KEY = { View.bold(17.0F, 0.0F), View.bold(34.0F, 0.0F) };
	private static final int KEY_BACK = 0x61000000;
	private static final int[] BARS = { 0xFFEB5757, 0xFFF2994A, 0xFFE8D44D, 0xFFA5D86A, 0xFF55E07A };
	/** The room for a name next to a picture. */
	private static final float NAMED = 172.0F;
	/** The cover of a song, its colours in steps. */
	private static final int[] COVER = { 0xFFFFD9A0, 0xFFF59A7A, 0xFFC55F86, 0xFF6A3F8F };
	private static final int[] COVER_STEPS = { 3, 5, 7 };

	/** Its texts and icons, centred here, {@code times} their size on a tile. {@code color}: white, pale when it is off. */
	protected void write(final Canvas canvas, final Sprites sprites, final float x, final float y, final int times, final int color, final float lit) {
	}

	/** Its pictures, at the same place. */
	protected void paint(final Canvas canvas, final Sprites sprites, final float x, final float y, final int times, final float lit) {
	}

	/** Below the middle: where a smaller text has its feet on the same line as a bigger one centred on it. */
	private static float level(final Type big, final Type small) {
		return (big.size - small.size) * 0.355F;
	}

	/** A text about a number, made again only when the number changes: a preview asks for its texts at each frame. */
	public static Supplier<String> said(final IntSupplier number, final IntFunction<String> say) {
		return new Supplier<String>() {
			private int now;
			private String said;

			@Override
			public String get() {
				int next = number.getAsInt();
				if (this.said == null || next != this.now) {
					this.now = next;
					this.said = say.apply(next);
				}
				return this.said;
			}
		};
	}

	public static Preview icon(final String name) {
		Preview preview = new Preview() {
			@Override
			protected void write(final Canvas canvas, final Sprites sprites, final float x, final float y, final int times, final int color, final float lit) {
				canvas.icon(name, x, y, 58.0F * times, 1.6F, color);
			}
		};
		preview.icon = name;
		return preview;
	}

	/** A number and what it counts, like the modules of the HUD: "144 FPS". */
	public static Value value(final Supplier<String> value, final String unit) {
		return new Value(value, unit);
	}

	public static final class Value extends Preview {
		private final Supplier<String> value;
		private final String unit;
		private IntSupplier tint;
		private Supplier<String> under;
		private Sprites.Sprite sprite;
		private BooleanSupplier pictured;

		private Value(final Supplier<String> value, final String unit) {
			this.value = value;
			this.unit = unit;
		}

		/** Its colour while it is on. */
		public Value tint(final IntSupplier tint) {
			this.tint = tint;
			return this;
		}

		/** A second line, null when there is none now. */
		public Value under(final Supplier<String> under) {
			this.under = under;
			return this;
		}

		/** After this picture, while {@code pictured}. */
		public Value after(final Sprites.Sprite sprite, final BooleanSupplier pictured) {
			this.sprite = sprite;
			this.pictured = pictured;
			return this;
		}

		private boolean picture() {
			return this.sprite != null && this.pictured.getAsBoolean();
		}

		private float width(final Canvas canvas, final Sprites sprites, final int times, final String value) {
			float wide = canvas.width(VALUE[times - 1], value);
			if (this.unit != null) {
				wide += 8.0F * times + canvas.width(UNIT[times - 1], this.unit);
			}
			return this.picture() ? wide + sprites.width(canvas, this.sprite, times) + 9.0F * times : wide;
		}

		@Override
		protected void write(final Canvas canvas, final Sprites sprites, final float x, final float y, final int times, final int color, final float lit) {
			String value = this.value.get();
			String under = this.under == null ? null : this.under.get();
			Type type = VALUE[times - 1];
			Type small = UNIT[times - 1];
			int main = this.tint == null ? color : Ease.blend(color, 0xFF000000 | this.tint.getAsInt(), lit);
			float middle = under == null ? y : y - 13.0F * times;
			float left = x - this.width(canvas, sprites, times, value) / 2.0F;
			if (this.picture()) {
				left += sprites.width(canvas, this.sprite, times) + 9.0F * times;
			}
			canvas.text(type, value, left, middle, main);
			if (this.unit != null) {
				canvas.text(small, this.unit, left + canvas.width(type, value) + 8.0F * times, middle + level(type, small), Ease.fade(main, 0.7F));
			}
			if (under != null) {
				canvas.centered(UNDER[times - 1], under, x, y + 19.0F * times, Ease.fade(color, 0.7F));
			}
		}

		@Override
		protected void paint(final Canvas canvas, final Sprites sprites, final float x, final float y, final int times, final float lit) {
			if (this.picture()) {
				float left = x - this.width(canvas, sprites, times, this.value.get()) / 2.0F;
				sprites.draw(canvas, this.sprite, times, left + sprites.width(canvas, this.sprite, times) / 2.0F, y, lit);
			}
		}
	}

	/** The clicks of both buttons in a second. */
	public static Preview clicks(final Supplier<String> leftClicks, final Supplier<String> rightClicks, final String unit) {
		return new Preview() {
			@Override
			protected void write(final Canvas canvas, final Sprites sprites, final float x, final float y, final int times, final int color, final float lit) {
				String left = leftClicks.get();
				String right = rightClicks.get();
				Type type = VALUE[times - 1];
				Type small = UNIT[times - 1];
				float bar = canvas.width(small, "|");
				float gap = 9.0F * times;
				float first = canvas.width(type, left);
				float second = canvas.width(type, right);
				float at = x - (first + second + bar + gap * 2.0F + 8.0F * times + canvas.width(small, unit)) / 2.0F;
				canvas.text(type, left, at, y, color);
				canvas.text(small, "|", at + first + gap, y + times, Ease.fade(color, 0.5F));
				at += first + gap * 2.0F + bar;
				canvas.text(type, right, at, y, color);
				canvas.text(small, unit, at + second + 8.0F * times, y + level(type, small), Ease.fade(color, 0.7F));
			}
		};
	}

	/** The four keys to move, in the keyboard's order: up, left, down, right; two of them are held. */
	public static Preview keys(final String... names) {
		return new Preview() {
			@Override
			protected void write(final Canvas canvas, final Sprites sprites, final float x, final float y, final int times, final int color, final float lit) {
				float size = 34.0F * times;
				float step = 39.0F * times;
				for (int i = 0; i < 4; i++) {
					float left = x - size / 2.0F + (i == 0 ? 0 : i - 2) * step;
					float top = y - (size + step) / 2.0F + (i == 0 ? 0.0F : step);
					boolean held = i % 3 == 0;
					canvas.round(left, top, size, size, 8.0F * times, held ? color : KEY_BACK);
					canvas.centered(KEY[times - 1], names[i], left + size / 2.0F, top + size / 2.0F, held ? View.INK : color);
				}
			}
		};
	}

	/** Where you are, and which way you look (null while it is not shown). */
	public static Preview place(final Supplier<String[]> place, final Supplier<String> way) {
		return new Preview() {
			private final String[] letters = { "X", "Y", "Z" };

			@Override
			protected void write(final Canvas canvas, final Sprites sprites, final float x, final float y, final int times, final int color, final float lit) {
				Type type = NAME[times - 1];
				String[] now = place.get();
				String facing = way.get();
				float wide = 0.0F;
				float letter = 0.0F;
				for (int i = 0; i < 3; i++) {
					wide = Math.max(wide, canvas.width(type, now[i]));
					letter = Math.max(letter, canvas.width(type, this.letters[i]));
				}
				letter += 14.0F * times;
				float more = facing == null ? 0.0F : 26.0F * times + canvas.width(VALUE[times - 1], facing);
				float left = x - (letter + wide + more) / 2.0F;
				for (int i = 0; i < 3; i++) {
					float line = y + (i - 1) * 28.35F * times;
					canvas.text(type, this.letters[i], left, line, Ease.fade(color, 0.6F));
					canvas.text(type, now[i], left + letter, line, color);
				}
				if (facing != null) {
					canvas.text(VALUE[times - 1], facing, left + letter + wide + 26.0F * times, y, color);
				}
			}
		};
	}

	/** A few pictures side by side. */
	public static Preview pictures(final Sprites.Sprite... pictures) {
		return new Preview() {
			@Override
			protected void paint(final Canvas canvas, final Sprites sprites, final float x, final float y, final int times, final float lit) {
				float wide = 9.0F * times * (pictures.length - 1);
				for (Sprites.Sprite picture : pictures) {
					wide += sprites.width(canvas, picture, times);
				}
				float left = x - wide / 2.0F;
				for (Sprites.Sprite picture : pictures) {
					float size = sprites.width(canvas, picture, times);
					sprites.draw(canvas, picture, times, left + size / 2.0F, y, lit);
					left += size + 9.0F * times;
				}
			}
		};
	}

	/** A picture, then a name over a smaller line; each of them is null while it is not shown. */
	public static Preview named(final Sprites.Sprite picture, final Supplier<String> name, final Supplier<String> under) {
		return new Preview() {
			/** What was asked for, and what there is room for: the name then the line under it, for each size. */
			private final String[] whole = new String[4];
			private final String[] cut = new String[4];

			private String fit(final Canvas canvas, final Type type, final String text, final int times, final int at) {
				if (text != null && !text.equals(this.whole[at])) {
					this.whole[at] = text;
					this.cut[at] = canvas.cut(type, text, NAMED * times);
				}
				return text == null ? null : this.cut[at];
			}

			private String name(final Canvas canvas, final int times) {
				return this.fit(canvas, NAME[times - 1], name.get(), times, times - 1);
			}

			private String under(final Canvas canvas, final int times) {
				return this.fit(canvas, UNDER[times - 1], under.get(), times, times + 1);
			}

			private float left(final Canvas canvas, final Sprites sprites, final float x, final int times, final String first, final String second) {
				float text = Math.max(first == null ? 0.0F : canvas.width(NAME[times - 1], first), second == null ? 0.0F : canvas.width(UNDER[times - 1], second));
				return x - (sprites.width(canvas, picture, times) + (text > 0.0F ? 13.0F * times + text : 0.0F)) / 2.0F;
			}

			@Override
			protected void write(final Canvas canvas, final Sprites sprites, final float x, final float y, final int times, final int color, final float lit) {
				String first = this.name(canvas, times);
				String second = this.under(canvas, times);
				float left = this.left(canvas, sprites, x, times, first, second) + sprites.width(canvas, picture, times) + 13.0F * times;
				if (first != null) {
					canvas.text(NAME[times - 1], first, left, second == null ? y : y - 12.0F * times, color);
				}
				if (second != null) {
					canvas.text(UNDER[times - 1], second, left, first == null ? y : y + 13.0F * times, Ease.fade(color, 0.7F));
				}
			}

			@Override
			protected void paint(final Canvas canvas, final Sprites sprites, final float x, final float y, final int times, final float lit) {
				float left = this.left(canvas, sprites, x, times, this.name(canvas, times), this.under(canvas, times));
				sprites.draw(canvas, picture, times, left + sprites.width(canvas, picture, times) / 2.0F, y, lit);
			}
		};
	}

	/** The mini-map: a round piece of land seen from above, and you in its middle. */
	public static Preview map(final Sprites sprites) {
		return pictures(sprites.made("map", 112.0F, (argb, width, height, scale) -> {
			// in a ring that lets what is behind through
			float inside = width / 2.0F - 4.0F * scale;
			for (int y = 0; y < height; y++) {
				for (int x = 0; x < width; x++) {
					double fromMiddle = Math.hypot(x + 0.5 - width / 2.0, y + 0.5 - height / 2.0);
					int column = Math.max(0, Math.min(25, (int)((x - width / 2.0F + inside) / inside * 13.0F)));
					int row = Math.max(0, Math.min(25, (int)((y - height / 2.0F + inside) / inside * 13.0F)));
					int land = Ease.blend(0x73000000, 0xFF000000 | land(column, row), Ease.clamp((float)(inside - fromMiddle + 0.5)));
					argb[y * width + x] = Ease.fade(land, (float)(width / 2.0F - fromMiddle + 0.5));
				}
			}
		}));
	}

	/** The colour of this block of the mini-map, 26 × 26: water, sand, grass, trees, and you. */
	private static int land(final int column, final int row) {
		if ((column == 12 || column == 13) && (row == 12 || row == 13)) {
			return 0xFFFFFF;
		}
		return land(column, row, (column + row) % 2 == 0);
	}

	/** A made-up ground; {@code even}: the grass and the trees have two greens. */
	static int land(final double column, final double row, final boolean even) {
		double high = Math.sin(column * 0.42) + Math.cos(row * 0.36 + column * 0.14) + Math.sin((column + row) * 0.23) * 0.8;
		if (high < -0.9) {
			return 0x3F76D8;
		} else if (high < -0.5) {
			return 0xE2D59A;
		} else if (high < 0.7) {
			return even ? 0x6EA84F : 0x66A048;
		}
		return even ? 0x3F7A37 : 0x387032;
	}

	/** A song: its cover, then its title and who plays it. */
	public static Preview song(final Sprites sprites, final Supplier<String> title, final Supplier<String> artist) {
		return named(sprites.made("song", 72.0F, (argb, width, height, scale) -> {
			for (int y = 0; y < height; y++) {
				for (int x = 0; x < width; x++) {
					int step = x * 6 / width + y * 6 / height;
					int color = 0;
					while (color < COVER_STEPS.length && step >= COVER_STEPS[color]) {
						color++;
					}
					argb[y * width + x] = COVER[color];
				}
			}
		}), title, artist);
	}

	/** The bars of a connection, from a bad one to a good one. */
	public static Preview bars() {
		return new Preview() {
			@Override
			protected void write(final Canvas canvas, final Sprites sprites, final float x, final float y, final int times, final int color, final float lit) {
				for (int i = 0; i < BARS.length; i++) {
					float high = (16.0F + i * 9.0F) * times;
					canvas.round(x + (i * 18.0F - 42.0F) * times, y + 26.0F * times - high, 12.0F * times, high, 4.0F * times, Ease.blend(color, BARS[i], lit));
				}
			}
		};
	}
}
