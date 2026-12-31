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
 * One's own world, open to the other Mistly players: its address, who can come in, who is there; and
 * on its second page, the friends to invite.
 */
public final class WorldView extends Panel {
	private static final float ROW_HIGH = 68.0F;
	private static final float BUTTON_HIGH = 60.0F;
	private static final float TABS_HIGH = 56.0F;

	/** A player of a list, and what one can do about them. */
	public static final class Player {
		final String id;
		final String name;
		final Spot act;
		private float width;

		/** No action: it is done. */
		public Player(final String id, final String name, final String label, final Runnable action) {
			this.id = id;
			this.name = name;
			this.act = new Spot(label, action);
			this.act.enabled = action != null;
			this.act.said = label + ": " + name;
		}
	}

	public String title = "";
	public String state = "";
	/** The colour of the dot before the state. */
	public int light = DIM;
	/** The two parts of the address. */
	public String name = "";
	public String domain = "";
	public String who = "";
	/** In place of the list, when nobody is in it. */
	public String empty = "";
	/** The page of the friends: only the list. */
	public boolean inviting;

	private final Spot backSpot = new Spot("", null);
	private final Spot copy = new Spot("", null);
	private final Spot first = new Spot("", null);
	private final Spot second = new Spot("", null);
	private final List<Spot> tabs = new ArrayList<>();
	private final Pill pill = new Pill();
	private final Roll roll = new Roll();
	private final List<Player> players = new ArrayList<>();
	private int chosen;

	/** Empties it: what is added after is all there is. */
	public void clear(final Runnable changed, final String back, final Runnable out) {
		this.changed = changed;
		this.spots.clear();
		this.players.clear();
		this.tabs.clear();
		this.button(this.backSpot, back, out);
		this.backSpot.tip = back;
	}

	private void button(final Spot spot, final String label, final Runnable action) {
		spot.label = label;
		spot.action = action;
		spot.enabled = action != null;
		this.spots.add(spot);
	}

	public void copy(final String label, final Runnable action) {
		this.button(this.copy, label, action);
	}

	public void tab(final String label, final boolean on, final Runnable action) {
		if (on) {
			this.chosen = this.tabs.size();
		}
		Spot spot = new Spot(label, action);
		this.tabs.add(spot);
		this.spots.add(spot);
	}

	public void player(final Player player) {
		this.players.add(player);
		this.spots.add(player.act);
	}

	/** In white. */
	public void first(final String label, final Runnable action) {
		this.button(this.first, label, action);
	}

	public void second(final String label, final Runnable action) {
		this.button(this.second, label, action);
	}

	/** Its places are all there: the screen of the game can follow. */
	public void filled() {
		this.changed.run();
	}

	public void page(final boolean inviting) {
		this.inviting = inviting;
		this.roll.top();
	}

	@Override
	public void scroll(final float ticks) {
		this.roll.wheel(ticks * ROW_HIGH, this.time);
	}

	public void draw(final Canvas canvas, final Faces faces, final float time, final float mouseX, final float mouseY) {
		boolean buttons = this.spots.contains(this.first);
		this.start(canvas, 640.0F, 760.0F, buttons ? SIDE + BUTTON_HIGH + GAP : SIDE, time, mouseX, mouseY);
		float x = this.innerX;
		float w = this.innerW;
		this.backSpot.at(x, this.panelY + 32.0F, 52.0F, 52.0F);
		float address = this.panelY + HEAD + 4.0F;
		float asks = address + 76.0F + 40.0F;
		float choices = asks + 24.0F;
		boolean tabbed = !this.tabs.isEmpty();
		float copyW = buttonW(canvas, "copy", this.copy.label);
		if (!this.inviting) {
			this.copy.at(x + w - copyW - 12.0F, address + 12.0F, copyW, 52.0F);
			for (int i = 0; i < this.tabs.size(); i++) {
				float each = (w - 12.0F) / this.tabs.size();
				this.tabs.get(i).at(x + 6.0F + each * i, choices + 6.0F, each, TABS_HIGH - 12.0F);
			}
			this.top = tabbed ? choices + TABS_HIGH + GAP : address + 76.0F + GAP;
		}
		float under = this.panelY + this.panelH - SIDE - BUTTON_HIGH;
		boolean two = this.spots.contains(this.second);
		float half = two ? (w - 12.0F) / 2.0F : w;
		this.first.at(x, under, half, BUTTON_HIGH);
		this.second.at(x + half + 12.0F, under, half, BUTTON_HIGH);
		this.roll.follow(this.players.size() * ROW_HIGH - (this.bottom - this.top), this.passed, canvas.pixels());
		for (int i = 0; i < this.players.size(); i++) {
			Player player = this.players.get(i);
			if (player.width == 0.0F) {
				player.width = canvas.width(BUTTON_TEXT, player.act.label) + 36.0F;
			}
			this.put(player.act, x + w - player.width, this.top + i * ROW_HIGH - this.roll.at + 11.0F, player.width, 46.0F, this.top);
		}
		this.hover();

		this.panel(canvas, BLACK);
		iconButton(canvas, this.backSpot, "back");
		if (this.inviting) {
			canvas.text(TITLE, this.title, x + 76.0F, this.panelY + 58.0F, TEXT);
		} else {
			canvas.text(ROW, this.title, x + 76.0F, this.panelY + 46.0F, TEXT);
			canvas.disc(x + 82.0F, this.panelY + 73.0F, 6.0F, this.light);
			canvas.text(TEXT_LINE, this.state, x + 98.0F, this.panelY + 73.0F, MUTED);
			canvas.round(x, address, w, 76.0F, ROUND, CARD);
			float room = w - copyW - 48.0F;
			String shown = canvas.cut(ROW, this.name, room);
			canvas.text(ROW, shown, x + 24.0F, address + 38.0F, TEXT);
			float nameW = canvas.width(ROW, shown);
			canvas.text(ROW, canvas.cut(ROW, this.domain, Math.max(0.0F, room - nameW)), x + 24.0F + nameW, address + 38.0F, DIM);
			button(canvas, this.copy, "copy", this.copy.label, false);
			if (tabbed) {
				canvas.text(NAME, this.who, x, asks, TEXT);
				canvas.round(x, choices, w, TABS_HIGH, 18.0F, CARD);
				this.pill.draw(canvas, x, this.tabs.get(this.chosen), 13.0F, this.passed);
				for (int i = 0; i < this.tabs.size(); i++) {
					Spot tab = this.tabs.get(i);
					float on = this.pill.under(x, tab);
					canvas.centered(on > 0.5F ? CHIP_ON : CHIP, tab.label, tab.x + tab.w / 2.0F, tab.y + tab.h / 2.0F, Ease.blend(Ease.blend(MUTED, TEXT, tab.glow), INK, on));
				}
			}
		}
		if (this.players.isEmpty()) {
			canvas.centered(TEXT_LINE, this.empty, x + w / 2.0F, (this.top + this.bottom) / 2.0F, DIM);
		}
		canvas.push();
		canvas.clip(this.panelX, this.top, this.panelW, this.bottom - this.top);
		for (int i = 0; i < this.players.size(); i++) {
			Player player = this.players.get(i);
			float y = this.top + i * ROW_HIGH - this.roll.at;
			if (y + ROW_HIGH < this.top || y > this.bottom) {
				continue;
			}
			head(canvas, faces, player.id, player.name, x, y + 12.0F, 44.0F, BLACK, this.top, this.bottom);
			canvas.text(ROW, player.name, x + 62.0F, y + 34.0F, TEXT);
			Spot act = player.act;
			if (act.enabled) {
				canvas.round(x + w - player.width, y + 11.0F, player.width, 46.0F, 14.0F, Ease.blend(BUTTON, BUTTON_OVER, act.glow));
			}
			canvas.centered(BUTTON_TEXT, act.label, x + w - player.width / 2.0F, y + 34.0F, act.enabled ? TEXT : DIM);
		}
		canvas.pop();
		bar(canvas, this.roll, this.panelX + this.panelW - 12.0F, this.top, this.bottom, this.time);
		if (buttons) {
			button(canvas, this.first, null, this.first.label, true);
		}
		if (two) {
			button(canvas, this.second, null, this.second.label, false);
		}
		this.keyboard(canvas);
		this.end(canvas);
	}
}
