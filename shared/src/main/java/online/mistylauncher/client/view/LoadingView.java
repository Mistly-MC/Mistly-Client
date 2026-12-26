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
import online.mistylauncher.client.draw.Clouds;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Picture;
import online.mistylauncher.client.draw.Target;
import online.mistylauncher.client.draw.Type;

/**
 * While the game loads: Mistly's cloud lights up brick by brick, the two strokes of the logo are the
 * bar. Once loaded, {@link MenuView} takes the bricks from the same place and drops them in its clouds.
 */
public final class LoadingView extends View {
	static final float LOGO_SCALE = 0.92F;
	private static final float GLOW_WIDE = 750.0F;
	private static final float GLOW_HIGH = 550.0F;
	private static final Type SIGNATURE = medium(24.0F, -0.01F);

	private final Picture glow = new Picture(Target.PICTURES, LoadingView::glow);
	private float since;
	private float progress;
	private float full = Float.NaN;
	private float hold;

	/** The middle of the logo. */
	static float logoX(final Canvas canvas) {
		return canvas.width() / 2.0F;
	}

	static float logoY(final Canvas canvas) {
		return canvas.height() / 2.0F - 40.0F;
	}

	/** A new loading; the whole logo stays {@code hold} seconds once everything is there. */
	public void start(final float time, final float hold) {
		this.hold = hold;
		this.since = time;
		this.time = time;
		this.progress = 0.0F;
		this.full = Float.NaN;
		Clouds.get().unlight();
	}

	/**
	 * Draws a frame. {@code actual} is how far the game is (0 to 1), {@code done} that it has really
	 * finished.
	 */
	public void draw(final Canvas canvas, final float time, final float actual, final boolean done, final float alpha) {
		this.frame(time, 0.0F, 0.0F);
		float target = done ? 1.0F : Math.min(actual, 0.995F);
		this.progress += (target - this.progress) * Ease.follow(this.passed, 8.0F);
		if (done && this.progress > 0.985F) {
			this.progress = 1.0F;
			if (this.full != this.full) {
				this.full = time;
			}
		}
		float shown = time - this.since;
		canvas.push();
		canvas.fade(alpha);
		canvas.rect(0.0F, 0.0F, canvas.width(), canvas.height(), BLACK);
		this.surroundings(canvas, (0.25F + 0.75F * this.progress) * Ease.clamp(shown / 0.8F), Ease.clamp((shown - 0.2F) / 0.6F));
		canvas.fade(Ease.clamp(shown / 0.5F));
		Clouds.get().logo(canvas, logoX(canvas), logoY(canvas), LOGO_SCALE, this.progress, time);
		canvas.pop();
	}

	/** The seconds since the logo was whole for long enough (under 0: not yet). */
	public float open(final float time) {
		return this.full != this.full ? -1.0F : time - this.full - this.hold;
	}

	/** The glow behind the logo, and the names at the bottom: the menu makes them leave. */
	void surroundings(final Canvas canvas, final float glow, final float signature) {
		if (glow > 0.0F) {
			this.glow.mirrored(canvas, logoX(canvas), logoY(canvas) - 10.0F, GLOW_WIDE, GLOW_HIGH, Ease.fade(WHITE, glow));
		}
		if (signature <= 0.0F) {
			return;
		}
		String network = "Mistly Network";
		String id = "Mist ID";
		float first = canvas.width(SIGNATURE, network);
		float second = canvas.width(SIGNATURE, id);
		float x = (canvas.width() - (25.0F + 13.0F + first + 52.0F + 28.0F + 13.0F + second)) / 2.0F;
		float y = canvas.height() - 79.5F;
		int color = Ease.fade(DIM, signature);
		canvas.icon("signal", x + 12.5F, y, 25.0F, 2.0F, color);
		canvas.text(SIGNATURE, network, x + 38.0F, y, color);
		x += 38.0F + first + 52.0F;
		canvas.text(SIGNATURE, id, x + 41.0F, y, color);
		canvas.brand(x, y - 14.0F, 28, 0.75F * signature);
	}

	/** A quarter of a soft blue light. */
	private static void glow(final int[] argb, final int width, final int height, final float scale) {
		for (int y = 0; y < height; y++) {
			float dy = 1.0F - (y + 0.5F) / height;
			for (int x = 0; x < width; x++) {
				float dx = 1.0F - (x + 0.5F) / width;
				float away = (float)Math.sqrt(dx * dx + dy * dy);
				if (away < 1.0F) {
					argb[y * width + x] = Picture.grain((float)Math.pow(1.0F - away, 1.7) * 92.0F, y * width + x) << 24 | 0x5C82E2;
				}
			}
		}
	}
}
