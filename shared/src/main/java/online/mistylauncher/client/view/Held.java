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
import java.util.function.BooleanSupplier;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Picture;
import online.mistylauncher.client.draw.Pixels;
import online.mistylauncher.client.draw.Target;

/**
 * What one has in front of the eyes in the game, over a picture of it: a shield, a sword, and the
 * fire when one burns, each as low or as short as its option makes it.
 */
final class Held {
	private static final String FOLDER = "/assets/misty/ui/pvp/";
	/** The picture of the game, which the others were taken over. */
	static final int WIDE = 960;
	static final int HIGH = 276;

	// where each of them is in that picture
	private static final int[] SHIELD = { 220, 180, 243, 96 };
	private static final int[] SWORD = { 610, 83, 169, 193 };
	private static final int[] SHORT = { 615, 148, 112, 128 };
	/** The fire: 17 pictures in a file, one under the other, 10 a second; here, half as big, three on a line. */
	private static final int[] FIRE = { 120, 28, 720, 171 };
	private static final int FIRES = 17;
	private static final int FIRE_FILE = 199;
	private static final int FIRE_W = FIRE[2] / 2;
	private static final int FIRE_H = FIRE[3] / 2;
	/** Where the fire's file starts in the picture, and how much lower the options put the fire and the shield, in heights of the picture. */
	private static final float FIRE_TOP = 76.4F;
	private static final float FIRE_DROP = 0.4288F;
	private static final float SHIELD_DROP = 0.2033F;
	/** How long it takes to go from one to the other. */
	private static final float MOVE = 0.3F;

	// the sheet: the fires, then the others side by side
	private static final int SHEET_W = 3 * (FIRE_W + 2);
	private static final int OTHERS = (FIRES + 2) / 3 * (FIRE_H + 2);
	private static final int SHEET_H = OTHERS + SWORD[3] + 2;
	private static final int SWORD_AT = SHIELD[2] + 2;
	private static final int SHORT_AT = SWORD_AT + SWORD[2] + 2;

	/** Made once, the first time one of these pages is opened. */
	private static final Picture SHEET = new Picture(Target.PICTURES + 8, SHEET_W, SHEET_H, Held::paint);

	private final BooleanSupplier fire;
	/** Null: a game without shields. */
	private final BooleanSupplier shield;
	private final BooleanSupplier sword;
	private float low = -1.0F;
	private float lowShield;
	private float shorter;

	Held(final BooleanSupplier fire, final BooleanSupplier shield, final BooleanSupplier sword) {
		this.fire = fire;
		this.shield = shield;
		this.sword = sword;
	}

	/** Over the middle of the picture of the game, which has this place. */
	void draw(final Canvas canvas, final float x, final float y, final float w, final float h, final float time, final float passed) {
		if (this.low < 0.0F) {
			// it opens as it is
			this.low = this.fire.getAsBoolean() ? 1.0F : 0.0F;
			this.lowShield = this.shield != null && this.shield.getAsBoolean() ? 1.0F : 0.0F;
			this.shorter = this.sword.getAsBoolean() ? 1.0F : 0.0F;
		}
		this.low = towards(this.low, this.fire, passed);
		this.shorter = towards(this.shorter, this.sword, passed);
		float unit = h / HIGH;
		float left = x - (WIDE * unit - w) / 2.0F;
		canvas.push();
		canvas.clip(x, y, w, h);
		if (this.shield != null) {
			this.lowShield = towards(this.lowShield, this.shield, passed);
			part(canvas, SHIELD, 0, OTHERS, 1, left, y + Ease.smooth(this.lowShield) * SHIELD_DROP * h, unit, 1.0F);
		}
		float shorter = Ease.smooth(this.shorter);
		part(canvas, SWORD, SWORD_AT, OTHERS, 1, left, y, unit, 1.0F - shorter);
		part(canvas, SHORT, SHORT_AT, OTHERS, 1, left, y, unit, shorter);
		int now = (int)(time * 10.0F) % FIRES;
		part(canvas, FIRE, now % 3 * (FIRE_W + 2), now / 3 * (FIRE_H + 2), 2, left, y + (FIRE_TOP + Ease.smooth(this.low) * FIRE_DROP * HIGH) * unit, unit, 1.0F);
		canvas.pop();
	}

	private static float towards(final float now, final BooleanSupplier on, final float passed) {
		return Ease.clamp(now + (on.getAsBoolean() ? passed : -passed) / MOVE);
	}

	/** {@code times}: how many times smaller it is in the sheet. */
	private static void part(final Canvas canvas, final int[] place, final int left, final int top, final int times, final float x, final float y, final float unit, final float alpha) {
		int wide = place[2] / times;
		int high = place[3] / times;
		SHEET.part(canvas, x + place[0] * unit, y + place[1] * unit, wide * times * unit, high * times * unit, left, top, wide, high, Ease.fade(View.WHITE, alpha));
	}

	private static void paint(final int[] argb, final int width, final int height, final float scale) {
		try {
			copy(argb, "shield.png", SHIELD, 0);
			copy(argb, "sword.png", SWORD, SWORD_AT);
			copy(argb, "sword_short.png", SHORT, SHORT_AT);
			Pixels fires = Pixels.read(FOLDER + "fire.png");
			int[] one = new int[FIRE_W * 2 * FIRE_H * 2];
			for (int i = 0; i < FIRES; i++) {
				for (int row = 0; row < FIRE_H * 2; row++) {
					System.arraycopy(fires.argb, (i * FIRE_FILE + FIRE[1] + row) * fires.width + FIRE[0], one, row * FIRE_W * 2, FIRE_W * 2);
				}
				new Pixels(FIRE_W * 2, FIRE_H * 2, one).shrink(argb, SHEET_W, i % 3 * (FIRE_W + 2), i / 3 * (FIRE_H + 2), FIRE_W, FIRE_H);
			}
		} catch (IOException e) {
			throw new IllegalStateException("Mistly's pictures of the fights cannot be read", e);
		}
	}

	private static void copy(final int[] argb, final String file, final int[] place, final int left) throws IOException {
		Pixels all = Pixels.read(FOLDER + file);
		for (int row = 0; row < place[3]; row++) {
			System.arraycopy(all.argb, (place[1] + row) * all.width + place[0], argb, (OTHERS + row) * SHEET_W + left, place[2]);
		}
	}

	/** The middle of the picture of the game, of this shape. */
	static Pixels game(final int width, final int height) {
		Pixels all;
		try {
			all = Pixels.read(FOLDER + "scene.png");
		} catch (IOException e) {
			throw new IllegalStateException("Mistly's picture of the game cannot be read", e);
		}
		int wide = Math.min(all.width, Math.round(all.height * (float)width / height));
		int left = (all.width - wide) / 2;
		int[] part = new int[wide * all.height];
		for (int y = 0; y < all.height; y++) {
			System.arraycopy(all.argb, y * all.width + left, part, y * wide, wide);
		}
		return new Pixels(wide, all.height, part);
	}
}
