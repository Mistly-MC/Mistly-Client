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

/** Who a player is: their head over a piece of the night, what they play on, and what one can do about it. */
public final class ProfileView extends Panel {
	/** What the dot on their head says. */
	public static final int AWAY = 0;
	public static final int LAUNCHER = 1;
	public static final int PLAYING = 2;

	private static final float BANNER = 190.0F;
	private static final float FACE = 112.0F;
	private static final float BOX = 104.0F;
	private static final float BUTTON_HIGH = 60.0F;

	private static final Type WHO = bold(36.0F, -0.035F);
	private static final Type STATE = medium(20.0F, -0.01F);

	public String name = "";
	/** Under the name: since when they play, or why nothing is known of them. */
	public String state = "";
	public int light;
	/** The box: what it is about, and what they play on. Null: not known yet; empty: nothing is known, there is no box. */
	public String about = "";
	public String playing;
	/** {@link #playing} is a place, not the reason why there is none. */
	public boolean place;
	/** The friends one has in common with them; empty: not said. */
	public String mutual = "";

	private final Picture night = new Picture(Target.PICTURES + 13, ProfileView::night);
	private String id = "";
	private final Spot backSpot = new Spot("", null);
	/** The check after the name: they are of the team. */
	private final Spot team = new Spot("", null);
	private final Spot join = new Spot("", null);
	private final Spot first = new Spot("", null);
	private final Spot second = new Spot("", null);
	/** {@link #playing} in the room it has. */
	private String cut;
	private String cutFrom;
	private String firstIcon;
	private String secondIcon;

	/** Empties it for this player. */
	public void clear(final String id, final String name, final String back, final Runnable out, final Runnable changed) {
		this.id = id;
		this.name = name;
		this.changed = changed;
		this.backSpot.label = back;
		this.backSpot.tip = back;
		this.backSpot.action = out;
		this.state = "";
		this.light = AWAY;
		this.playing = null;
		this.place = false;
		this.mutual = "";
		this.actions();
	}

	/** Nothing to click but the way back. */
	public void actions() {
		this.spots.clear();
		this.spots.add(this.backSpot);
		this.team.tip = null;
		this.changed.run();
	}

	public void team(final String says) {
		this.team.tip = says;
		this.spots.add(this.team);
	}

	/** On the box of what they play on; no action: one is there too. */
	public void join(final String label, final Runnable action) {
		this.put(this.join, label, action);
	}

	/** What one would do first, in white, and the other; no action: it is done. */
	public void first(final String icon, final String label, final Runnable action) {
		this.firstIcon = icon;
		this.put(this.first, label, action);
	}

	public void second(final String icon, final String label, final Runnable action) {
		this.secondIcon = icon;
		this.put(this.second, label, action);
	}

	private void put(final Spot spot, final String label, final Runnable action) {
		spot.label = label;
		spot.action = action;
		spot.enabled = action != null;
		this.spots.add(spot);
	}

	public void draw(final Canvas canvas, final Faces faces, final float time, final float mouseX, final float mouseY) {
		this.start(canvas, 640.0F, 656.0F, 0.0F, time, mouseX, mouseY);
		float x = this.panelX + 16.0F;
		float y = this.panelY + 16.0F;
		float w = this.panelW - 32.0F;
		float under = y + BANNER;
		float box = under + 160.0F;
		float buttons = this.panelY + this.panelH - SIDE - BUTTON_HIGH;
		boolean joins = this.spots.contains(this.join);
		boolean one = this.spots.contains(this.first);
		boolean two = this.spots.contains(this.second);
		this.backSpot.at(x + 16.0F, y + 16.0F, 52.0F, 52.0F);
		float nameW = canvas.width(WHO, this.name);
		this.team.at(this.innerX + nameW + 10.0F, under + 72.0F, 30.0F, 30.0F);
		float joinW = joins ? buttonW(canvas, null, this.join.label) : 0.0F;
		this.join.at(this.innerX + this.innerW - joinW - 20.0F, box + (BOX - 56.0F) / 2.0F, joinW, 56.0F);
		float half = two ? (this.innerW - 12.0F) / 2.0F : this.innerW;
		this.first.at(this.innerX, buttons, half, BUTTON_HIGH);
		this.second.at(this.innerX + half + 12.0F, buttons, half, BUTTON_HIGH);
		this.hover();

		this.panel(canvas, BLACK);
		Clouds clouds = Clouds.get();
		canvas.push();
		canvas.clip(x, y, w, BANNER);
		this.night.draw(canvas, x, y, w, BANNER, WHITE);
		clouds.bank(canvas, Clouds.LEFT, x + 40.0F, under + 30.0F, 0.42F, this.time + 1.0F, 0.0F, 0.0F, Clouds.NIGHT, -1.0F);
		clouds.bank(canvas, Clouds.RIGHT, x + w - 40.0F, under + 10.0F, 0.46F, this.time + 2.4F, 0.0F, 0.0F, Clouds.NIGHT, -1.0F);
		clouds.bank(canvas, Clouds.FRONT, x + w * 0.6F, under + 92.0F, 0.5F, this.time, 0.0F, 0.0F, Clouds.DAY, -1.0F);
		canvas.pop();
		canvas.around(x, y, w, BANNER, 28.0F, BLACK);
		canvas.round(this.backSpot.x, this.backSpot.y, 52.0F, 52.0F, 16.0F, Ease.blend(0x73000000, 0xB3000000, this.backSpot.glow));
		canvas.icon("back", this.backSpot.x + 26.0F, this.backSpot.y + 26.0F, 25.0F, 2.0F, TEXT);

		float faceY = under - FACE + 34.0F;
		canvas.round(this.innerX - 8.0F, faceY - 8.0F, FACE + 16.0F, FACE + 16.0F, 32.0F, BLACK);
		head(canvas, faces, this.id, this.name, this.innerX, faceY, FACE, BLACK, 0.0F, canvas.height());
		float dotX = this.innerX + FACE - 6.0F;
		float dotY = faceY + FACE - 6.0F;
		canvas.disc(dotX, dotY, 17.0F, BLACK);
		canvas.disc(dotX, dotY, 10.0F, this.light == PLAYING ? OK : this.light == LAUNCHER ? 0xFF85ADFF : DIM);

		canvas.text(WHO, this.name, this.innerX, under + 87.0F, TEXT);
		if (this.team.tip != null) {
			canvas.disc(this.team.x + 13.0F, this.team.y + 15.0F, 13.0F, 0xFF85ADFF);
			canvas.icon("check", this.team.x + 13.0F, this.team.y + 15.0F, 16.0F, 3.0F, INK);
		}
		canvas.text(STATE, this.state, this.innerX, under + 126.0F, this.light == PLAYING ? OK : MUTED);

		boolean known = this.playing != null && !this.playing.isEmpty();
		if (known || this.playing == null) {
			canvas.round(this.innerX, box, this.innerW, BOX, ROUND, CARD);
		}
		if (known) {
			if (!this.playing.equals(this.cutFrom)) {
				this.cutFrom = this.playing;
				this.cut = canvas.cut(this.place ? ROW : STATE, this.playing, this.innerW - 48.0F - (joins ? joinW + 20.0F : 0.0F));
			}
			canvas.text(SMALL, this.about, this.innerX + 24.0F, box + 36.0F, MUTED);
			canvas.text(this.place ? ROW : STATE, this.cut, this.innerX + 24.0F, box + 68.0F, this.place ? TEXT : MUTED);
		}
		if (joins) {
			button(canvas, this.join, null, this.join.label, true);
		}
		if (!this.mutual.isEmpty()) {
			canvas.icon("users", this.innerX + 11.0F, box + BOX + 36.0F, 22.0F, 2.0F, DIM);
			canvas.text(TEXT_LINE, this.mutual, this.innerX + 34.0F, box + BOX + 36.0F, MUTED);
		}
		if (one) {
			button(canvas, this.first, this.firstIcon, this.first.label, this.first.enabled);
		}
		if (two) {
			button(canvas, this.second, this.secondIcon, this.second.label, false);
		}
		this.keyboard(canvas);
		this.end(canvas);
	}

	private static void night(final int[] argb, final int width, final int height, final float scale) {
		MenuView.night(argb, width, height, scale);
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				argb[y * width + x] = argb[y * width + x] & 0xFFFFFF | round(x, y, width, height, 28.0F * scale, true);
			}
		}
	}
}
