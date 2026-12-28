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
import java.util.List;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Outlines;
import online.mistylauncher.client.draw.Type;

/**
 * A screen of Mistly's interface, drawn with a {@link Canvas} and the same in every version of the
 * game: it knows nothing of Minecraft, whose screens give it the texts, the values and the mouse.
 * Lengths are the pixels of a 1920 × 1080 window ({@link #scale}).
 */
public abstract class View {
	// Mistly's colours in the game: black, white and greys, as on Mist ID
	public static final int BLACK = 0xFF000000;
	public static final int TEXT = 0xFFFAFAFA;
	public static final int MUTED = 0xFFA1A1AA;
	public static final int DIM = 0xFF71717A;
	public static final int CARD = 0xFF131316;
	public static final int CARD_OVER = 0xFF1D1D22;
	public static final int BUTTON = 0xFF1C1C20;
	public static final int BUTTON_OVER = 0xFF2A2A30;
	public static final int WHITE = 0xFFFFFFFF;
	/** On white. */
	public static final int INK = 0xFF09090B;
	public static final int OK = 0xFF8FE0BD;
	public static final int ALERT = 0xFFF87171;

	private static final long START = System.nanoTime();
	private static final Type TIP = medium(18.0F, 0.0F);
	private static final float TIP_WIDE = 440.0F;
	private static final float TIP_LINE = 25.0F;

	/** Everything that can be clicked, the first one on top. */
	public final List<Spot> spots = new ArrayList<>();
	/** The mouse, in units. */
	protected float mouseX = -1.0F;
	protected float mouseY = -1.0F;
	/** Seconds, from a clock that never goes back. */
	protected float time;
	/** Seconds since the frame before; a hitch of the game counts as a short one, nothing jumps. */
	protected float passed;
	/** The explanations stay between these, in units; under 0: the window's edges. */
	protected float tipLeft = -1.0F;
	protected float tipRight = -1.0F;
	private Spot tipOn;
	private float tipSince;
	private String tipText;
	private List<String> tipLines;

	/** Seconds, for the views: never goes back. */
	public static float clock() {
		return (System.nanoTime() - START) / 1.0E9F;
	}

	/** Pixels for one unit in a window of this size: whole on 1920 × 1080 at the usual size, never too small to read. */
	public static float scale(final float pixelsWide, final float pixelsHigh) {
		return Math.max(0.62F, Math.min(pixelsWide / 1920.0F, pixelsHigh / 1080.0F) * Look.size());
	}

	protected static Type regular(final float size, final float tracking) {
		return new Type(Outlines.REGULAR, size, tracking);
	}

	protected static Type medium(final float size, final float tracking) {
		return new Type(Outlines.MEDIUM, size, tracking);
	}

	protected static Type bold(final float size, final float tracking) {
		return new Type(Outlines.SEMIBOLD, size, tracking);
	}

	/** At the start of a frame. {@code time} is in seconds, the mouse in units. */
	protected void frame(final float time, final float mouseX, final float mouseY) {
		this.passed = Ease.clamp(time - this.time, 0.0F, 0.05F);
		this.time = time;
		this.mouseX = mouseX;
		this.mouseY = mouseY;
	}

	/** Once the places are where this frame draws them: which one the mouse is on. */
	protected void hover() {
		boolean found = false;
		for (int i = 0; i < this.spots.size(); i++) {
			Spot spot = this.spots.get(i);
			boolean under = !found && spot.holds(this.mouseX, this.mouseY);
			found |= under;
			spot.over = spot.enabled && (under || spot.focused);
			spot.glow = Ease.mix(spot.glow, spot.over ? 1.0F : 0.0F, Ease.follow(this.passed, 24.0F));
		}
	}

	/** The explanation of what the mouse is on, above everything else: called last. */
	protected void tip(final Canvas canvas) {
		Spot on = null;
		for (int i = 0; i < this.spots.size() && on == null; i++) {
			Spot spot = this.spots.get(i);
			if (spot.shown && spot.h > 0.0F && (spot.focused || spot.holds(this.mouseX, this.mouseY))) {
				on = spot;
			}
		}
		if (on != this.tipOn) {
			this.tipOn = on;
			this.tipSince = this.time;
		}
		if (on == null || on.tip == null || this.time - this.tipSince < on.tipAfter || on instanceof Field && ((Field)on).writing) {
			return;
		}
		if (!on.tip.equals(this.tipText)) {
			this.tipText = on.tip;
			this.tipLines = canvas.wrap(TIP, on.tip, TIP_WIDE);
		}
		float in = Ease.out((this.time - this.tipSince - on.tipAfter) / 0.25F);
		float wide = 0.0F;
		for (int i = 0; i < this.tipLines.size(); i++) {
			wide = Math.max(wide, canvas.width(TIP, this.tipLines.get(i)) + 32.0F);
		}
		float high = this.tipLines.size() * TIP_LINE + 15.0F;
		float left = this.tipLeft < 0.0F ? 16.0F : this.tipLeft;
		float right = this.tipRight < 0.0F ? canvas.width() - 16.0F : this.tipRight;
		float x = Ease.clamp(on.x + (on.w - wide) / 2.0F, left, Math.max(left, right - wide));
		// under it, or over it when the window ends there
		boolean under = on.y + on.h + high + 20.0F < canvas.height();
		float y = under ? on.y + on.h + 10.0F : Math.max(10.0F, on.y - high - 10.0F);
		canvas.push();
		canvas.fade(in);
		canvas.move(0.0F, (1.0F - in) * (under ? -6.0F : 6.0F));
		canvas.round(x, y, wide, high, 12.0F, BUTTON_OVER);
		for (int i = 0; i < this.tipLines.size(); i++) {
			canvas.text(TIP, this.tipLines.get(i), x + 16.0F, y + 20.0F + i * TIP_LINE, TEXT);
		}
		canvas.pop();
	}

	protected <S extends Spot> S add(final S spot) {
		this.spots.add(spot);
		return spot;
	}
}
