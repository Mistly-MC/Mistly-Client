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
import online.mistylauncher.client.draw.Type;

/** The emotes in a circle around you: the mouse goes to one, you do it there, then in the game. */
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

	/** From the middle to the middle of a card, and the card's. */
	private static final float RADIUS = 268.0F;
	private static final float CARD_RADIUS = 66.0F;
	/** Around the middle, no emote is picked. */
	private static final float NONE = 60.0F;

	private static final Type NAME = medium(16.5F, -0.01F);
	private static final Type TITLE = bold(24.0F, -0.02F);
	private static final Type HINT = medium(18.0F, -0.01F);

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
		float centerY = canvas.height() / 2.0F;
		int picked = this.at(mouseX - centerX, mouseY - centerY);
		if (picked != this.picked) {
			this.picked = picked;
			this.since = time;
		}
		float in = Ease.out((time - this.opened) / 0.2F);
		if (host != null) {
			host.player(picked, time - this.since, canvas.pixelX(centerX - 170.0F), canvas.pixelY(centerY - 170.0F), canvas.pixelX(centerX + 170.0F),
				canvas.pixelY(centerY + 170.0F), canvas.pixelY(centerY + 128.0F));
		}
		canvas.push();
		canvas.fade(in);
		// smaller in a small window
		canvas.zoom(centerX, centerY, Ease.mix(0.8F, 1.0F, in) * Math.min(1.0F, canvas.height() / 850.0F));
		float step = (float)(2.0 * Math.PI / this.emotes.size());
		for (int i = 0; i < this.emotes.size(); i++) {
			Emote emote = this.emotes.get(i);
			emote.glow = Ease.mix(emote.glow, i == picked ? 1.0F : 0.0F, Ease.follow(this.passed, 26.0F));
			float x = centerX + (float)Math.sin(i * step) * RADIUS;
			float y = centerY - (float)Math.cos(i * step) * RADIUS;
			canvas.disc(x, y, CARD_RADIUS + emote.glow * 7.0F, Ease.blend(0xE6131316, WHITE, emote.glow));
			int color = Ease.blend(TEXT, INK, emote.glow);
			canvas.icon(emote.icon, x, y - 15.0F, 38.0F, 1.9F, color);
			canvas.centered(NAME, emote.name, x, y + 27.0F, Ease.blend(MUTED, INK, emote.glow));
		}
		// how to use it, above the wheel: under it, it would be on the hotbar
		float hintW = canvas.width(HINT, this.hint) + 44.0F;
		float hintY = centerY - RADIUS - CARD_RADIUS - 74.0F;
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
}
