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

import java.util.List;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Type;
import online.mistylauncher.client.map.Waypoint;

/**
 * The waypoints in the world, seen through what is in front of them: the icon and the distance of each
 * one, a light from there down to its place, and its name when one looks at it. They are drawn flat, over
 * the world and under the HUD: where each one is on the screen is worked out from the camera.
 */
public final class MarksView {
	private static final int MOST = 200;
	private static final Type FAR = View.medium(18.0F, 0.0F);
	private static final Type NAME = View.bold(22.0F, -0.02F);
	private static final Type NAME_FAR = View.medium(22.0F, -0.01F);
	private static final float CHIP = 38.0F;
	/** As close as this to the middle of the screen: one looks at it. */
	private static final float LOOKED = 46.0F;
	/** The light: how far down it is, and how strong there. */
	private static final float[] DOWN = { 0.0F, 0.75F, 1.0F };
	private static final int[] LIGHT = { 0x78, 0x50, 0x00 };

	private double eyeX;
	private double eyeY;
	private double eyeZ;
	private float sinYaw;
	private float cosYaw;
	private float sinPitch;
	private float cosPitch;
	private float fov = 70.0F;
	private float last;

	// those that are in front, the furthest first
	private final Waypoint[] points = new Waypoint[MOST];
	private final float[] blocks = new float[MOST];
	private final float[] places = new float[MOST * 4];
	private int count;
	private final float[] spot = new float[2];

	/** Where the camera is and where it looks, in degrees, as the game says it; its field of view is from top to bottom. */
	public void look(final double x, final double y, final double z, final float yaw, final float pitch, final float fov) {
		this.eyeX = x;
		this.eyeY = y;
		this.eyeZ = z;
		this.sinYaw = (float)Math.sin(Math.toRadians(yaw));
		this.cosYaw = (float)Math.cos(Math.toRadians(yaw));
		this.sinPitch = (float)Math.sin(Math.toRadians(pitch));
		this.cosPitch = (float)Math.cos(Math.toRadians(pitch));
		this.fov = fov;
	}

	/** Where a point of the world is on the screen, in {@link #spot}; false: behind. */
	private boolean find(final Canvas canvas, final double x, final double y, final double z) {
		float toX = (float)(x - this.eyeX);
		float toY = (float)(y - this.eyeY);
		float toZ = (float)(z - this.eyeZ);
		// along the ground where one looks, then up and down
		float along = -toX * this.sinYaw + toZ * this.cosYaw;
		float depth = along * this.cosPitch - toY * this.sinPitch;
		if (depth < 0.1F) {
			return false;
		}
		float half = canvas.height() / 2.0F;
		float per = half / (float)Math.tan(Math.toRadians(this.fov) / 2.0) / depth;
		this.spot[0] = canvas.width() / 2.0F - (toX * this.cosYaw + toZ * this.sinYaw) * per;
		this.spot[1] = half - (along * this.sinPitch + toY * this.cosPitch) * per;
		return true;
	}

	/** {@code light}: with the light that goes down to each one. {@code time}: seconds. */
	public void draw(final Canvas canvas, final List<Waypoint> all, final String dimension, final boolean light, final float time) {
		float passed = Ease.clamp(time - this.last, 0.0F, 0.05F);
		this.last = time;
		this.sort(canvas, all, dimension);
		int looked = -1;
		float nearest = LOOKED;
		for (int i = 0; i < this.count; i++) {
			float away = (float)Math.hypot(this.places[i * 4] - canvas.width() / 2.0F, this.places[i * 4 + 1] - canvas.height() / 2.0F);
			if (away < nearest) {
				nearest = away;
				looked = i;
			}
		}
		for (int i = 0; i < this.count; i++) {
			Waypoint point = this.points[i];
			point.open = Ease.mix(point.open, i == looked ? 1.0F : 0.0F, Ease.follow(passed, 16.0F));
			if (i != looked) {
				this.mark(canvas, i, light);
			}
		}
		// over the others
		if (looked >= 0) {
			this.mark(canvas, looked, light);
		}
	}

	private void sort(final Canvas canvas, final List<Waypoint> all, final String dimension) {
		this.count = 0;
		for (int i = 0; i < all.size() && this.count < MOST; i++) {
			Waypoint point = all.get(i);
			if (!point.shown || !point.dimension.equals(dimension)) {
				continue;
			}
			float blocks = (float)point.from(this.eyeX, this.eyeY, this.eyeZ);
			// as high on the screen from near and from far
			if (blocks < 1.0F || !this.find(canvas, point.x + 0.5, point.y + 1.2 + blocks * 0.19, point.z + 0.5)) {
				continue;
			}
			float x = this.spot[0];
			float y = this.spot[1];
			if (x < -40.0F || x > canvas.width() + 40.0F || y < -60.0F || y > canvas.height() + 60.0F) {
				continue;
			}
			boolean down = this.find(canvas, point.x + 0.5, point.y, point.z + 0.5);
			int at = this.count++;
			while (at > 0 && this.blocks[at - 1] < blocks) {
				this.points[at] = this.points[at - 1];
				this.blocks[at] = this.blocks[at - 1];
				System.arraycopy(this.places, at * 4 - 4, this.places, at * 4, 4);
				at--;
			}
			this.points[at] = point;
			this.blocks[at] = blocks;
			this.places[at * 4] = x;
			this.places[at * 4 + 1] = y;
			this.places[at * 4 + 2] = down ? this.spot[0] : x;
			this.places[at * 4 + 3] = down ? this.spot[1] : y;
		}
	}

	private void mark(final Canvas canvas, final int at, final boolean light) {
		Waypoint point = this.points[at];
		float x = this.places[at * 4];
		float y = this.places[at * 4 + 1];
		String far = point.said(this.blocks[at]);
		canvas.push();
		// it goes when one gets there
		canvas.fade((this.blocks[at] - 1.0F) / 2.0F);
		float open = point.open < 0.01F ? 0.0F : point.open > 0.99F ? 1.0F : point.open;
		if (light) {
			light(canvas, x, y, Ease.mix(CHIP / 2.0F + 31.0F, 27.0F, open), this.places[at * 4 + 2], this.places[at * 4 + 3], point.color & 0xFFFFFF);
		}
		if (open < 1.0F) {
			canvas.push();
			canvas.fade(1.0F - open);
			float wide = canvas.width(FAR, far) + 18.0F;
			canvas.round(x - wide / 2.0F, y + CHIP / 2.0F + 6.0F, wide, 25.0F, 9.0F, 0xC00A0A0C);
			canvas.centered(FAR, far, x, y + CHIP / 2.0F + 18.5F, 0xFFD4D4D8);
			canvas.pop();
		}
		float chip = x;
		if (open > 0.0F) {
			String name = canvas.cut(NAME, point.name, 360.0F);
			float named = canvas.width(NAME, name);
			float wide = 8.0F + CHIP + 12.0F + named + 12.0F + canvas.width(NAME_FAR, far) + 16.0F;
			chip = Ease.mix(x, x - wide / 2.0F + 8.0F + CHIP / 2.0F, open);
			canvas.push();
			canvas.fade(open);
			float left = chip - CHIP / 2.0F - 8.0F;
			canvas.round(left, y - 27.0F, wide, 54.0F, 16.0F, 0xE00A0A0C);
			canvas.text(NAME, name, left + 58.0F, y, View.TEXT);
			canvas.text(NAME_FAR, far, left + 70.0F + named, y, View.MUTED);
			canvas.pop();
		}
		MapView.chip(canvas, point.icon, point.color, chip, y, CHIP);
		canvas.pop();
	}

	/** The light, from under its mark to its place: a line that leans when one looks up or down, in pieces. */
	private static void light(final Canvas canvas, final float x, final float y, final float under, final float toX, final float toY, final int rgb) {
		float high = toY - y - under;
		if (high < 4.0F) {
			return;
		}
		float fromX = Ease.mix(x, toX, under / (toY - y));
		for (int i = 0; i < DOWN.length - 1; i++) {
			float part = DOWN[i + 1] - DOWN[i];
			// a pixel aside from one to the next
			int pieces = Math.max(1, Math.min(60, (int)(Math.abs(toX - fromX) * part * canvas.scale())));
			for (int j = 0; j < pieces; j++) {
				float start = DOWN[i] + part * j / pieces;
				float end = DOWN[i] + part * (j + 1) / pieces;
				int top = Math.round(Ease.mix(LIGHT[i], LIGHT[i + 1], (float)j / pieces)) << 24 | rgb;
				int bottom = Math.round(Ease.mix(LIGHT[i], LIGHT[i + 1], (j + 1.0F) / pieces)) << 24 | rgb;
				float middle = Ease.mix(fromX, toX, (start + end) / 2.0F);
				float pieceY = y + under + high * start;
				// twice: softer on its sides
				canvas.gradient(middle - 5.0F, pieceY, 10.0F, high * (end - start), top, bottom);
				canvas.gradient(middle - 3.0F, pieceY, 6.0F, high * (end - start), top, bottom);
			}
		}
	}
}
