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

import java.io.IOException;
import java.util.stream.IntStream;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Picture;
import online.mistylauncher.client.draw.Pixels;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.draw.Target;

/**
 * The panorama of the game's own title screen, as the player's resource packs have it, soft and dark
 * behind the classic menu: it turns slowly. It is unrolled and blurred once, in one picture. The
 * game's blur would do it again at each frame, only exists since 1.20.5, and works once a frame.
 */
public final class Panorama {
	/** A whole turn, in pixels: enough for something this soft. */
	private static final int TURN = 2048;
	private static final int HIGH = 384;
	/** One more column on each side, the first and the last again: no seam where the turn ends. */
	private static final int WIDE = TURN + 2;
	/** How high it goes above the horizon, one step away from it: the camera looks a little down. */
	private static final float ABOVE = 0.47F;
	/** Seconds for a turn, as in the game. */
	private static final float SECONDS = 180.0F;
	private static final int SOFT = 2;
	private static final float LIGHT = 0.47F;
	private static final float GREY = 0.18F;

	private final Picture picture;
	/** How much of it is there: it comes slowly over the black. */
	private float in;
	private float turned;
	private float time;
	/** The speed of the turn; 0: it stands still (an option of the game). */
	public float speed = 1.0F;

	public Panorama(final Sprites.Source source) {
		this.picture = new Picture(Target.PICTURES + 14, WIDE, HIGH, (argb, width, height, scale) -> paint(argb, source));
	}

	/** Has it made ahead of the menu, once the game's pictures can be read. */
	public void prepare(final Canvas canvas) {
		this.picture.ask(canvas);
	}

	/** The game's pictures changed (another resource pack): it is made again, this one stays until then. */
	public void forget() {
		this.picture.forget();
	}

	/** Draws it over the whole window, on black. {@code ready}: the game's pictures can be read. */
	public void draw(final Canvas canvas, final float time, final boolean ready) {
		float passed = Ease.clamp(time - this.time, 0.0F, 0.05F);
		this.time = time;
		float width = canvas.width();
		float height = canvas.height();
		canvas.rect(0.0F, 0.0F, width, height, View.BLACK);
		if (ready) {
			this.picture.ask(canvas);
		}
		if (!this.picture.ready()) {
			return;
		}
		this.in = Math.min(1.0F, this.in + passed / 0.6F);
		this.turned = (this.turned + passed * this.speed / SECONDS) % 1.0F;
		int color = Ease.fade(View.WHITE, Ease.smooth(this.in));
		// as high as the window; its end, then its start again
		float turn = height * TURN / HIGH;
		for (float x = -this.turned * turn; x < width; x += turn) {
			float left = Math.max(0.0F, x);
			float right = Math.min(width, x + turn);
			if (right > left) {
				this.picture.part(canvas, left, 0.0F, right - left, height, 1.0F + (left - x) / turn * TURN, 0.0F, (right - left) / turn * TURN, HIGH, color);
			}
		}
	}

	// ── the picture ──

	private static void paint(final int[] argb, final Sprites.Source source) {
		Pixels[] faces = new Pixels[6];
		try {
			// one after the other: in some packs, all of them at once would fill the memory
			for (int i = 0; i < 6; i++) {
				faces[i] = smaller(source.open("gui/title/background/panorama_" + i));
			}
		} catch (IOException | RuntimeException e) {
			night(argb);
			return;
		}
		float[][] colors = new float[3][TURN * HIGH];
		unroll(faces, colors);
		for (float[] color : colors) {
			for (int pass = 0; pass < 3; pass++) {
				soften(color);
			}
		}
		for (int y = 0; y < HIGH; y++) {
			for (int x = 0; x < WIDE; x++) {
				int from = y * TURN + (x + TURN - 1) % TURN;
				float grey = 0.2126F * colors[0][from] + 0.7152F * colors[1][from] + 0.0722F * colors[2][from];
				int at = y * WIDE + x;
				argb[at] = 0xFF000000 | Picture.grain(Ease.mix(colors[0][from], grey, GREY) * LIGHT, at * 3) << 16
					| Picture.grain(Ease.mix(colors[1][from], grey, GREY) * LIGHT, at * 3 + 1) << 8 | Picture.grain(Ease.mix(colors[2][from], grey, GREY) * LIGHT, at * 3 + 2);
			}
		}
	}

	/** A side of the cube is a quarter of the turn: one that is as wide as the whole turn has more than what is kept of it. */
	private static Pixels smaller(final Pixels face) {
		Pixels smaller = face;
		while (smaller.width >= TURN && smaller.height > 1) {
			int from = smaller.width;
			int width = from / 2;
			int height = smaller.height / 2;
			int[] argb = new int[width * height];
			for (int y = 0; y < height; y++) {
				for (int x = 0; x < width; x++) {
					int at = (y * from + x) * 2;
					argb[y * width + x] = mean(smaller.argb[at], smaller.argb[at + 1], smaller.argb[at + from], smaller.argb[at + from + 1]);
				}
			}
			smaller = new Pixels(width, height, argb);
		}
		return smaller;
	}

	private static int mean(final int one, final int two, final int three, final int four) {
		int redBlue = (one & 0xFF00FF) + (two & 0xFF00FF) + (three & 0xFF00FF) + (four & 0xFF00FF);
		int green = (one & 0xFF00) + (two & 0xFF00) + (three & 0xFF00) + (four & 0xFF00);
		return redBlue >> 2 & 0xFF00FF | green >> 2 & 0xFF00;
	}

	/** A resource pack has another title screen, without them, or one cannot be read: the night of the other menu. */
	private static void night(final int[] argb) {
		for (int y = 0; y < HIGH; y++) {
			float down = (y + 0.5F) / HIGH;
			for (int x = 0; x < WIDE; x++) {
				int at = y * WIDE + x;
				argb[at] = 0xFF000000 | Picture.grain(Ease.mix(7.0F, 24.0F, down), at * 3) << 16
					| Picture.grain(Ease.mix(12.0F, 40.0F, down), at * 3 + 1) << 8 | Picture.grain(Ease.mix(26.0F, 82.0F, down), at * 3 + 2);
			}
		}
	}

	/** The six sides of the cube around the camera, on a cylinder: four looks for each pixel. */
	private static void unroll(final Pixels[] faces, final float[][] colors) {
		double step = Math.PI * 2.0 / TURN;
		IntStream.range(0, TURN).parallel().forEach(x -> {
			for (int part = 0; part < 2; part++) {
				double angle = (x + 0.25 + part * 0.5) * step;
				float right = (float)Math.sin(angle);
				float front = (float)Math.cos(angle);
				for (int i = 0; i < HIGH * 2; i++) {
					int color = look(faces, right, ABOVE - (float)((i + 0.5) / 2.0 * step), front);
					int at = i / 2 * TURN + x;
					colors[0][at] += (color >> 16 & 0xFF) / 4.0F;
					colors[1][at] += (color >> 8 & 0xFF) / 4.0F;
					colors[2][at] += (color & 0xFF) / 4.0F;
				}
			}
		});
	}

	/** Each pixel becomes the mean of those around it, along the rows (which are a turn), then along the columns. */
	private static void soften(final float[] color) {
		float[] line = new float[TURN];
		for (int y = 0; y < HIGH; y++) {
			System.arraycopy(color, y * TURN, line, 0, TURN);
			for (int x = 0; x < TURN; x++) {
				float sum = 0.0F;
				for (int i = -SOFT; i <= SOFT; i++) {
					sum += line[x + i & TURN - 1];
				}
				color[y * TURN + x] = sum / (2 * SOFT + 1);
			}
		}
		for (int x = 0; x < TURN; x++) {
			for (int y = 0; y < HIGH; y++) {
				line[y] = color[y * TURN + x];
			}
			for (int y = 0; y < HIGH; y++) {
				float sum = 0.0F;
				for (int i = -SOFT; i <= SOFT; i++) {
					sum += line[Math.max(0, Math.min(HIGH - 1, y + i))];
				}
				color[y * TURN + x] = sum / (2 * SOFT + 1);
			}
		}
	}

	private static int look(final Pixels[] faces, final float right, final float up, final float front) {
		float x = Math.abs(right);
		float y = Math.abs(up);
		float z = Math.abs(front);
		if (y > x && y > z) {
			return pixel(faces[up > 0.0F ? 4 : 5], right / y, up > 0.0F ? front / y : -front / y);
		}
		return z >= x ? pixel(faces[front > 0.0F ? 0 : 2], front > 0.0F ? right / z : -right / z, -up / z)
			: pixel(faces[right > 0.0F ? 1 : 3], right > 0.0F ? -front / x : front / x, -up / x);
	}

	/** From -1 to 1, from the left and from the top. */
	private static int pixel(final Pixels face, final float across, final float down) {
		int x = Math.max(0, Math.min(face.width - 1, (int)((across + 1.0F) / 2.0F * face.width)));
		int y = Math.max(0, Math.min(face.height - 1, (int)((down + 1.0F) / 2.0F * face.height)));
		return face.argb[y * face.width + x];
	}
}
