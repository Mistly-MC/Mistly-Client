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
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Type;

/**
 * While the game loads: Mistly's mark over the night {@link Landscape}, a bar, and what the game takes of
 * the computer. Once loaded, {@link ClassicView} goes on with the same landscape and the same mark, which
 * goes to its place; {@link MenuView} opens over them.
 */
public final class LoadingView extends View {
	/** The grid of the mark ({@link Canvas#mark}). */
	static final float LOGO = 300.0F;
	/** How long it takes to leave under the menu. */
	static final float LEAVES = 0.45F;
	private static final float BAR = 420.0F;
	private static final float BAR_HIGH = 8.0F;
	private static final int GROOVE = 0x40FFFFFF;
	/** What is written on the landscape. */
	private static final int PALE = 0xFFA9B8DC;
	private static final Type VITAL = medium(19.0F, 0.0F);
	private static final Type SIGNATURE = medium(22.0F, -0.01F);

	private final Landscape landscape = new Landscape();
	private final Vitals vitals = new Vitals();
	/** How fast the landscape goes by, how long it has at full speed, and when it was last drawn. */
	float speed = 1.0F;
	private float gone;
	private float seen;
	private float since;
	private float progress;
	private float full = Float.NaN;
	private float hold;

	/** The middle of the mark. */
	static float logoY(final Canvas canvas) {
		return canvas.height() / 2.0F - 84.0F;
	}

	/** A new loading; the full bar stays {@code hold} seconds once everything is there. */
	public void start(final float time, final float hold) {
		this.hold = hold;
		this.since = time;
		this.time = time;
		this.progress = 0.0F;
		this.full = Float.NaN;
	}

	/** The landscape, behind the loading as behind the menus: the same one, which goes on from where it was. */
	void behind(final Canvas canvas, final float time) {
		// after a hitch of the game, or a while in a world: it starts again, it does not jump
		this.gone += Ease.still ? 0.0F : Ease.clamp(time - this.seen, 0.0F, 0.1F) * this.speed;
		this.seen = time;
		this.landscape.draw(canvas, this.gone);
	}

	/** No star shines there: something is written over them. */
	void calm(final float left, final float top, final float right, final float bottom) {
		this.landscape.calm(left, top, right, bottom);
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
		float middle = canvas.width() / 2.0F;
		float y = logoY(canvas);
		this.calm(middle - BAR / 2.0F - 20.0F, y - LOGO / 2.0F, middle + BAR / 2.0F + 20.0F, y + LOGO);
		this.behind(canvas, time);
		float night = 1.0F - Ease.clamp(shown / 0.5F);
		if (night > 0.0F) {
			canvas.rect(0.0F, 0.0F, canvas.width(), canvas.height(), Ease.fade(BLACK, night));
		}
		canvas.mark(middle, y, LOGO, Ease.fade(WHITE, Ease.clamp(shown / 0.35F)));
		this.vitals.follow(time);
		this.surroundings(canvas, Ease.clamp((shown - 0.15F) / 0.5F));
		canvas.pop();
	}

	/** The seconds since the bar was full for long enough (under 0: not yet). */
	public float open(final float time) {
		return this.full != this.full ? -1.0F : time - this.full - this.hold;
	}

	/** The menu opens over it, {@code since} seconds ago: it goes dark. */
	void leave(final Canvas canvas, final float time, final float since) {
		float left = 1.0F - Ease.smooth(since / LEAVES);
		this.behind(canvas, time);
		canvas.rect(0.0F, 0.0F, canvas.width(), canvas.height(), Ease.fade(BLACK, 1.0F - left));
		canvas.push();
		canvas.move(0.0F, (left - 1.0F) * 40.0F);
		canvas.mark(canvas.width() / 2.0F, logoY(canvas), LOGO, Ease.fade(WHITE, left));
		canvas.pop();
		this.surroundings(canvas, 1.0F - since / 0.25F);
	}

	/** Everything around the mark: the bar, what the game takes, and the names at the bottom. The menu makes them leave. */
	void surroundings(final Canvas canvas, final float alpha) {
		if (alpha <= 0.0F) {
			return;
		}
		canvas.push();
		canvas.fade(alpha);
		float x = Math.round((canvas.width() - BAR) / 2.0F);
		float y = logoY(canvas) + 178.0F;
		canvas.round(x, y, BAR, BAR_HIGH, BAR_HIGH / 2.0F, GROOVE);
		canvas.round(x, y, Math.max(BAR_HIGH, BAR * this.progress), BAR_HIGH, BAR_HIGH / 2.0F, WHITE);
		canvas.text(VITAL, this.vitals.memory, x, y + 38.0F, PALE);
		canvas.ending(VITAL, this.vitals.processor, x + BAR, y + 38.0F, PALE);

		String network = "Mistly Network";
		String id = "Mist ID";
		float first = canvas.width(SIGNATURE, network);
		x = (canvas.width() - (38.0F + first + 52.0F + 41.0F + canvas.width(SIGNATURE, id))) / 2.0F;
		y = canvas.height() - 60.0F;
		canvas.icon("signal", x + 12.5F, y, 25.0F, 2.0F, PALE);
		canvas.text(SIGNATURE, network, x + 38.0F, y, PALE);
		x += 38.0F + first + 52.0F;
		canvas.text(SIGNATURE, id, x + 41.0F, y, PALE);
		canvas.brand(x, y - 14.0F, 28, 1.0F);
		canvas.pop();
	}
}
