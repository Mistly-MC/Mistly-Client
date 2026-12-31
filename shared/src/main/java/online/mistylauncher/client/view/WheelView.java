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
import online.mistylauncher.client.draw.Picture;
import online.mistylauncher.client.draw.Target;
import online.mistylauncher.client.draw.Type;

/** The emotes in a ring around you, each one its slice: the mouse goes towards one, you do it in the middle, then in the game. */
public final class WheelView extends View {
	/** What the game draws in it. */
	public interface Host {
		/** You doing this emote for so long (under 0: none), your feet at this height; everything is in pixels. */
		void player(int emote, float seconds, float left, float top, float right, float bottom, float feetY);
	}

	private static final class Emote {
		final String name;
		final String icon;
		float glow;

		Emote(final String name, final String icon) {
			this.name = name;
			this.icon = icon;
		}
	}

	/** The ring of slices, from here to there; the space between two of them, and their corners. */
	private static final float INNER = 196.0F;
	private static final float OUTER = 350.0F;
	private static final float MIDDLE = (INNER + OUTER) / 2.0F;
	private static final float GAP = 10.0F;
	private static final float CORNER = 10.0F;
	/** How much the picked slice grows. */
	private static final float GROWN = 0.04F;
	/** The side of the square a slice is drawn in: there are six of them or more, the widest is as wide as the ring's radius. */
	private static final float CELL = 364.0F;
	/** The disc you stand on. */
	private static final float DISC = 174.0F;
	/** Around the middle, no emote is picked. */
	private static final float NONE = 60.0F;

	private static final Type NAME = medium(19.0F, -0.01F);
	private static final Type TITLE = bold(24.0F, -0.02F);
	private static final Type HINT = medium(18.0F, -0.01F);

	/** The slices, from the top one to the bottom one: those of the left are the ones of the right, mirrored. */
	private final Picture slices = new Picture(Target.PICTURES + 16, this::slices);
	private final Picture disc = new Picture(Target.PICTURES + 17, WheelView::disc);
	/** How many emotes there are, for the thread that paints. */
	private volatile int count;

	/** The one the mouse is towards; -1: none. */
	public int picked = -1;
	private final List<Emote> emotes = new ArrayList<>();
	private String hint = "";
	private float opened = -1.0F;
	private float since;

	/** Empties it, to be filled again: it opens at the next frame. */
	public void clear(final String hint) {
		this.emotes.clear();
		this.hint = hint;
		this.picked = -1;
		this.opened = -1.0F;
	}

	public void emote(final String name, final String icon) {
		this.emotes.add(new Emote(name, icon));
	}

	/** {@code host}: null over a menu, where you already are. */
	public void draw(final Canvas canvas, final Host host, final float time, final float mouseX, final float mouseY) {
		this.frame(time, mouseX, mouseY);
		if (this.opened < 0.0F) {
			this.opened = time;
		}
		float centerX = canvas.width() / 2.0F;
		// a little higher than the middle: the hotbar stays in view
		float centerY = canvas.height() / 2.0F - 20.0F;
		int picked = this.at(mouseX - centerX, mouseY - centerY);
		if (picked != this.picked) {
			this.picked = picked;
			this.since = time;
		}
		float in = Ease.out((time - this.opened) / 0.2F);
		canvas.push();
		canvas.fade(in);
		// smaller in a small window
		canvas.zoom(centerX, centerY, Ease.mix(0.85F, 1.0F, in) * Math.min(1.0F, canvas.height() / 930.0F));
		int count = this.emotes.size();
		this.count = count;
		int rows = (count / 2 + 2) / 2;
		float step = (float)(2.0 * Math.PI / count);
		for (int i = 0; i < count; i++) {
			Emote emote = this.emotes.get(i);
			emote.glow = Ease.mix(emote.glow, i == picked ? 1.0F : 0.0F, Ease.follow(this.passed, 26.0F));
			float grown = emote.glow < 0.004F ? 1.0F : 1.0F + emote.glow * GROWN;
			float x = centerX + (float)Math.sin(i * step) * MIDDLE * grown;
			float y = centerY - (float)Math.cos(i * step) * MIDDLE * grown;
			int slice = Math.min(i, count - i);
			this.slices.cell(canvas, slice % 2, slice / 2, 2, rows, CELL, x, y, grown, slice != i, Ease.blend(0xF20B0B0D, TEXT, emote.glow));
			canvas.icon(emote.icon, x, y - 15.0F, 44.0F, 1.9F, Ease.blend(TEXT, INK, emote.glow));
			canvas.centered(NAME, canvas.cut(NAME, emote.name, 170.0F), x, y + 31.0F, Ease.blend(MUTED, INK, emote.glow));
		}
		this.disc.draw(canvas, centerX - DISC, centerY - DISC, DISC * 2.0F, DISC * 2.0F, WHITE);
		if (host != null) {
			canvas.flush();
			host.player(picked, time - this.since, canvas.pixelX(centerX - DISC), canvas.pixelY(centerY - DISC), canvas.pixelX(centerX + DISC), canvas.pixelY(centerY + DISC),
				canvas.pixelY(centerY + 92.0F));
		} else if (picked >= 0) {
			canvas.icon(this.emotes.get(picked).icon, centerX, centerY - 12.0F, 96.0F, 1.6F, WHITE);
		}
		if (picked >= 0) {
			canvas.centered(TITLE, canvas.cut(TITLE, this.emotes.get(picked).name, 200.0F), centerX, centerY + 126.0F, WHITE);
		}
		// how to use it, above the wheel: under it, it would be on the hotbar
		float hintW = canvas.width(HINT, this.hint) + 44.0F;
		float hintY = centerY - OUTER * (1.0F + GROWN) - 66.0F;
		canvas.round(centerX - hintW / 2.0F, hintY, hintW, 46.0F, 23.0F, 0xE6000000);
		canvas.centered(HINT, this.hint, centerX, hintY + 23.0F, MUTED);
		canvas.pop();
	}

	/** The emote towards this place, from the middle; the first is at the top, then clockwise. */
	private int at(final float x, final float y) {
		if (x * x + y * y < NONE * NONE || this.emotes.isEmpty()) {
			return -1;
		}
		double turn = Math.atan2(x, -y) / (2.0 * Math.PI) * this.emotes.size();
		return Math.floorMod((int)Math.round(turn), this.emotes.size());
	}

	/** The slices in white, two on each line, each in the middle of its square. */
	private void slices(final int[] argb, final int width, final int height, final float scale) {
		int count = this.count;
		int side = width / 2;
		float unit = CELL / side;
		float corner = Canvas.square ? 0.0F : CORNER;
		double half = Math.PI / count;
		float sideX = (float)Math.cos(half);
		float sideY = (float)Math.sin(half);
		for (int slice = 0; slice <= count / 2; slice++) {
			float sin = (float)Math.sin(slice * 2.0 * half);
			float cos = (float)Math.cos(slice * 2.0 * half);
			for (int py = 0; py < side && slice / 2 * side + py < height; py++) {
				for (int px = 0; px < side; px++) {
					// from the middle of the wheel, turned so that the slice points up
					float x = (px + 0.5F) * unit - CELL / 2.0F + sin * MIDDLE;
					float y = (py + 0.5F) * unit - CELL / 2.0F - cos * MIDDLE;
					float across = Math.abs(x * cos + y * sin);
					float up = x * sin - y * cos;
					float far = (float)Math.sqrt(x * x + y * y);
					// how far out of the slice it is, its corners aside
					float outX = across * sideX - up * sideY + GAP / 2.0F + corner;
					float outY = Math.max(far - OUTER, INNER - far) + corner;
					float right = Math.max(outX, 0.0F);
					float over = Math.max(outY, 0.0F);
					float out = Math.min(Math.max(outX, outY), 0.0F) + (float)Math.sqrt(right * right + over * over) - corner;
					int alpha = Math.round(255.0F * Ease.clamp(0.5F - out / unit));
					argb[(slice / 2 * side + py) * width + slice % 2 * side + px] = alpha << 24 | 0xFFFFFF;
				}
			}
		}
	}

	/** The colour of the interface, from its dark at the top to its light at the bottom. */
	private static void disc(final int[] argb, final int width, final int height, final float scale) {
		int top = Look.top();
		int bottom = Look.bottom();
		float radius = width / 2.0F;
		int seed = 0;
		for (int py = 0; py < height; py++) {
			float down = (py + 0.5F) / height;
			for (int px = 0; px < width; px++) {
				float x = px + 0.5F - radius;
				float y = py + 0.5F - height / 2.0F;
				int alpha = Math.round(255.0F * Ease.clamp(radius - (float)Math.sqrt(x * x + y * y) + 0.5F));
				int color = alpha << 24;
				for (int shift = 16; shift >= 0; shift -= 8) {
					color |= Math.min(255, Picture.grain(Ease.mix(top >> shift & 255, bottom >> shift & 255, down), seed++)) << shift;
				}
				argb[py * width + px] = color;
			}
		}
	}
}
