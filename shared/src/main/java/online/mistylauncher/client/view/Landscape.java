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

/**
 * Mistly's night landscape, the one of the launcher and of the website: the stars, four ridges with
 * their fir trees and the mist between them. It goes by slowly, what is near faster than what is far.
 * It is made of plain squares, no picture: they are sharp whatever the window's size.
 */
public final class Landscape {
	/** How high the top of a ridge is, column after column: 0 at the top of the scene, one digit each. */
	private static final String DIGITS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
	private static final String[] TOPS = {
		"ZZZZYYZYYYXXWWVVVVVVUUVVVWWWWXXXXYXWWWXWWWVUVWWVWWWVVVVUUUSSRRQQQPPOOMMMLLLMMMNOOOPPPQQQQQQQQRSSSSSTSTTUVWVVWXXYYYXXVVVUUUUTTTTTTTTUUUUWVVWWXXXYYYYYXXXXXXYYYZZZaaabbbccbbbaZYYXXXWWVVUTUUTTTSSSTSSSRRRQ",
		"VWWXYYYZaaabbbcccdefgggggffeeddddddddddeeffffeeeeeeffeefgggfeccbbbaaZZZXXWWWWVVVUUUUUUVXYZababbbbbbbaaaabcccddddddcccccccdeefgghhhiiihhhgggggggffeccbaZYXXWWWXWWXXXYYYZZYYYYZZZaaabbbbaZZYYWXYYXXZZababb",
		"ihghkkkkkllkjknnnnnmnmmkigfgiiigfggfffgggedegigedegdcdeeffgfeeffeecbceijjjijlkkkihikllllkhfefhjjkkkkihikjihghjjjjifefgffeeeffgggfefhgfgjkihiklkhfefhfefhjjjihijjkkkkkkljhghjihhgdcdgghecbcefffedeghgghgg",
		"nmmkihikmnnnnooopomlmoqrrrqqqqpnljijlnoooonnmkihikmnoonmlmmmlklnppqqonoqrpppoppmkihikmmmmkihikmmmmmmnkigfgikmnoopqqpnlklnonoppoopqqqqomlmoppppmlmomllkigfgijijmmnnnlklljijlqomlmoonorrssrrrqqpomlmnnmmmm" };
	/** Under the branches of some fir trees, one sees through: which column, from there, to there. */
	private static final int[][] HOLES = {
		{},
		{},
		{ 13, 48, 49, 43, 43, 44, 44, 43, 44, 46, 43, 44, 51, 41, 42, 68, 41, 42, 69, 41, 43, 89, 44, 46, 90, 44, 46, 93, 44, 45, 100, 46, 47,
			114, 43, 44, 143, 44, 45, 144, 44, 45, 167, 46, 47, 176, 41, 42, 182, 41, 42, 183, 41, 42 },
		{ 7, 49, 50, 8, 49, 50, 31, 50, 51, 45, 49, 50, 46, 49, 50, 48, 49, 50, 49, 49, 50, 50, 49, 50, 79, 49, 51, 80, 49, 51, 81, 49, 50,
			101, 47, 48, 107, 47, 48, 119, 52, 53, 120, 52, 53, 142, 50, 51, 169, 49, 50, 170, 49, 50 } };
	/** The stars, each where it is and how big; those of the second list twinkle. */
	private static final String STARS = "248,0,1 300,0,1 348,4,1 796,4,2 160,8,1 788,8,1 128,16,1 320,16,1 476,16,1 568,16,2 192,20,1 592,20,1 740,20,2 196,24,1 "
		+ "428,24,1 172,28,1 580,28,2 604,28,1 424,36,2 252,40,1 380,40,2 416,40,1 480,40,1 504,40,1 532,40,1 700,44,1 36,48,2 184,48,1 116,52,1 508,52,2 "
		+ "632,52,1 752,56,1 228,60,1 540,64,1 628,64,1 632,64,1 392,68,2 668,68,1 264,72,1 12,76,1 628,80,1 84,84,1 476,84,1 488,84,2 104,88,1 224,88,2 "
		+ "232,88,1 324,92,1 332,92,2 560,92,1 604,92,2 700,92,1 756,92,1 16,96,1 328,96,1 532,96,1 564,96,2 796,96,1 96,100,1";
	private static final String TWINKLES = "752,4,1 480,8,1 188,12,2 304,12,1 692,12,1 100,16,1 124,20,1 676,20,1 712,20,1 768,20,2 332,28,1 784,28,1 608,36,1 "
		+ "228,48,1 784,48,1 464,52,1 88,56,2 148,56,1 588,56,1 616,60,1 148,72,2 652,72,1 272,76,1 392,76,1 212,80,1 164,88,1 532,88,1 80,92,1 264,96,1 "
		+ "376,96,1 404,96,1";

	/** The scene, in squares: each half is the other one mirrored, so that it goes round without a seam. */
	private static final int HALF = 200;
	private static final int HIGH = 55;
	private static final int[] RIDGES = { 0xFF24345A, 0xFF1A2748, 0xFF121C36, 0xFF0D1528 };
	/** Squares in a second. */
	private static final float[] SPEEDS = { 0.5F, 0.875F, 1.375F, 2.125F };
	private static final float STARS_SPEED = 0.1875F;
	public static final int SKY_TOP = 0xFF0A0F1D;
	private static final int SKY_BOTTOM = 0xFF17264D;
	private static final int STAR = 0x8CDBE7FF;
	private static final int MIST = 0x29D6E4FF;
	private static final int GROUND = 0xFF070B16;
	private static final int GROUND_FADE = 12;
	/** The stars are this high, in squares of theirs (four on the side of one of the ridges'). */
	private static final int STARS_HIGH = 104;
	/** Beside the calm area, how far from it they are as bright as elsewhere. */
	private static final float FADES = 48.0F;

	/** Of each ridge, what to fill: from this column, to this one, from this height, to that one. */
	private final int[][] runs = new int[TOPS.length][];
	private float calmLeft = Float.MAX_VALUE;
	private float calmTop;
	private float calmRight;
	private float calmBottom;
	private final int[] stars = read(STARS);
	private final int[] twinkles = read(TWINKLES);

	public Landscape() {
		for (int i = 0; i < TOPS.length; i++) {
			this.runs[i] = runs(TOPS[i], HOLES[i]);
		}
	}

	private static int[] runs(final String tops, final int[] holes) {
		List<Integer> runs = new ArrayList<>();
		int from = 0;
		for (int x = 1; x <= HALF * 2; x++) {
			if (x == HALF * 2 || top(tops, x) != top(tops, from) || hole(holes, x) >= 0 || hole(holes, from) >= 0) {
				int hole = hole(holes, from);
				int top = top(tops, from);
				if (hole >= 0) {
					add(runs, from, x, top, holes[hole + 1]);
					top = holes[hole + 2];
				}
				add(runs, from, x, top, HIGH);
				from = x;
			}
		}
		return runs.stream().mapToInt(Integer::intValue).toArray();
	}

	private static void add(final List<Integer> runs, final int... run) {
		for (int one : run) {
			runs.add(one);
		}
	}

	private static int top(final String tops, final int x) {
		return DIGITS.indexOf(tops.charAt(x < HALF ? x : HALF * 2 - 1 - x));
	}

	private static int hole(final int[] holes, final int x) {
		for (int i = 0; i < holes.length; i += 3) {
			if (holes[i] == (x < HALF ? x : HALF * 2 - 1 - x)) {
				return i;
			}
		}
		return -1;
	}

	private static int[] read(final String stars) {
		String[] all = stars.split("[ ,]");
		int[] read = new int[all.length];
		for (int i = 0; i < all.length; i++) {
			read[i] = Integer.parseInt(all[i]);
		}
		return read;
	}

	/** How big a square of the landscape is in this window, in units: a whole number of pixels. */
	public static float cell(final Canvas canvas) {
		float cell = 8.0F * Math.max(canvas.width() / 1600.0F, canvas.height() * 0.74F / 440.0F);
		return Math.max(1, Math.round(cell * canvas.scale())) / canvas.scale();
	}

	/** No star shines there, in units: something is written over them. */
	void calm(final float left, final float top, final float right, final float bottom) {
		this.calmLeft = left;
		this.calmTop = top;
		this.calmRight = right;
		this.calmBottom = bottom;
	}

	/** Draws it over the whole window. */
	public void draw(final Canvas canvas, final float now) {
		float time = Ease.still ? 0.0F : now;
		float width = canvas.width();
		float height = canvas.height();
		float cell = cell(canvas);
		float dot = cell / 4.0F;
		float top = height - HIGH * cell;
		canvas.gradient(0.0F, 0.0F, width, height, SKY_TOP, SKY_BOTTOM);
		// the scene does not reach the top of the window: more of its stars there
		int twinkle = Ease.fade(View.WHITE, 0.625F + 0.375F * (float)Math.sin(time / 8.0F * Math.PI * 2.0));
		for (float up = top; up > -STARS_HIGH * dot; up -= STARS_HIGH * dot) {
			float along = up == top ? 0.0F : HALF * 1.7F * dot;
			this.stars(canvas, this.stars, time, along, up, dot, STAR);
			this.stars(canvas, this.twinkles, time, along, up, dot, twinkle);
		}
		for (int i = 0; i < RIDGES.length; i++) {
			float gone = time * SPEEDS[i] % (HALF * 2);
			canvas.push();
			canvas.move(gone * cell, 0.0F);
			canvas.place(0.0F, top);
			this.ridge(canvas, this.runs[i], gone, cell, height - top, RIDGES[i]);
			canvas.pop();
			if (i < RIDGES.length - 1) {
				float band = top + (30 + i * 7) * cell;
				canvas.gradient(0.0F, band, width, cell * 4.0F, MIST & 0xFFFFFF, MIST);
				canvas.gradient(0.0F, band + cell * 4.0F, width, cell * 4.0F, MIST, MIST & 0xFFFFFF);
			}
		}
		canvas.gradient(0.0F, height - GROUND_FADE * cell, width, GROUND_FADE * cell, GROUND & 0xFFFFFF, GROUND);
	}

	private void ridge(final Canvas canvas, final int[] runs, final float gone, final float cell, final float down, final int color) {
		int wide = (int)Math.ceil(canvas.width() / cell) + 2;
		for (int round = -2 * HALF; round < wide; round += 2 * HALF) {
			for (int i = 0; i < runs.length; i += 4) {
				float left = round + runs[i];
				float right = round + runs[i + 1];
				if (right + gone > -2.0F && left + gone < wide) {
					float from = runs[i + 2] * cell;
					canvas.rect(left * cell, from, (right - left) * cell, (runs[i + 3] == HIGH ? down : runs[i + 3] * cell) - from, color);
				}
			}
		}
	}

	private void stars(final Canvas canvas, final int[] stars, final float time, final float along, final float top, final float dot, final int color) {
		float round = HALF * 8 * dot;
		float gone = (time * STARS_SPEED * 4.0F * dot + along) % round;
		canvas.push();
		canvas.move(gone, 0.0F);
		canvas.place(0.0F, top);
		for (int i = 0; i < stars.length; i += 3) {
			float size = stars[i + 2] * dot;
			float x = stars[i] * dot;
			this.star(canvas, x, gone, round, top, stars[i + 1] * dot, size, color);
			this.star(canvas, round - x - size, gone, round, top, stars[i + 1] * dot, size, color);
		}
		canvas.pop();
	}

	private void star(final Canvas canvas, final float x, final float gone, final float round, final float top, final float y, final float size, final int color) {
		float at = x + gone < canvas.width() ? x : x - round;
		if (at + size + gone > 0.0F) {
			float across = Math.max(this.calmLeft - at - gone - size, at + gone - this.calmRight);
			float down = Math.max(this.calmTop - top - y - size, top + y - this.calmBottom);
			canvas.rect(at, y, size, size, Ease.fade(color, Ease.clamp(Math.max(across, down) / FADES)));
		}
	}
}
