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
import java.util.Locale;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ease;

/** The mods in the game: their name, their version, what they do. */
public final class ModsView extends Panel {
	/** Its own words, in the player's language. */
	public static final class Words {
		public String title;
		public String back;
		public String search;
		/** Nothing has that name. */
		public String none;
	}

	public static final class Mod {
		private final String name;
		private final String version;
		private final String text;
		private final String plain;
		private float room;
		private String nameCut;
		private String versionCut;
		private List<String> lines;

		public Mod(final String name, final String version, final String text) {
			this.name = name;
			this.version = version;
			this.text = text.replace('\n', ' ').trim();
			this.plain = (name + ' ' + text).toLowerCase(Locale.ROOT);
		}
	}

	private static final float CARD_HIGH = 118.0F;
	private static final float BETWEEN = 12.0F;

	private Words words = new Words();
	private final Spot backSpot = new Spot("", null);
	private final Field search = new Field("", "", 40, text -> this.searched());
	private List<Mod> mods = new ArrayList<>();
	private final List<Mod> found = new ArrayList<>();
	private String count = "";
	private final Roll roll = new Roll();

	public ModsView() {
		this.search.whole = true;
	}

	public void clear(final Words words, final List<Mod> mods, final Runnable back, final Runnable changed) {
		this.words = words;
		this.mods = mods;
		this.changed = changed;
		this.backSpot.label = words.back;
		this.backSpot.tip = words.back;
		this.backSpot.action = back;
		this.search.label = words.search;
		this.search.text = "";
		this.searched();
		this.spots.clear();
		this.spots.add(this.backSpot);
		this.spots.add(this.search);
		changed.run();
	}

	private void searched() {
		String wanted = this.search.text.trim().toLowerCase(Locale.ROOT);
		this.found.clear();
		for (Mod mod : this.mods) {
			if (mod.plain.contains(wanted)) {
				this.found.add(mod);
			}
		}
		this.count = String.valueOf(this.found.size());
		this.roll.top();
	}

	@Override
	public void scroll(final float ticks) {
		this.roll.wheel(ticks * 120.0F, this.time);
	}

	public void draw(final Canvas canvas, final float time, final float mouseX, final float mouseY) {
		this.start(canvas, 1240.0F, 860.0F, 0.0F, time, mouseX, mouseY);
		this.backSpot.at(this.innerX, this.panelY + 30.0F, 56.0F, 56.0F);
		this.search.at(this.innerX + this.innerW - 320.0F, this.panelY + 30.0F, 320.0F, 56.0F);
		int columns = this.innerW > 900.0F ? 2 : 1;
		float w = (this.innerW - BETWEEN * (columns - 1)) / columns;
		int rows = (this.found.size() + columns - 1) / columns;
		this.roll.follow(rows * (CARD_HIGH + BETWEEN) - BETWEEN + 36.0F - (this.bottom - this.top), this.passed, canvas.scale());
		this.hover();

		this.panel(canvas, BLACK);
		this.heading(canvas, this.backSpot, this.words.title);
		canvas.text(TITLE, this.count, this.innerX + 76.0F + canvas.width(TITLE, this.words.title) + 14.0F, this.panelY + 58.0F, DIM);
		canvas.round(this.search.x, this.search.y, this.search.w, 56.0F, 16.0F, Ease.blend(CARD, CARD_OVER, this.search.writing ? 1.0F : this.search.glow));
		canvas.icon("search", this.search.x + 31.5F, this.search.y + 28.0F, 23.0F, 2.0F, DIM);
		this.search.draw(canvas, CHIP, this.search.x + 57.0F, this.search.y + 28.0F, this.search.w - 73.0F, this.words.search, this.time);
		if (this.found.isEmpty()) {
			canvas.centered(EMPTY, this.words.none, this.panelX + this.panelW / 2.0F, (this.top + this.bottom) / 2.0F, MUTED);
		}
		canvas.push();
		canvas.window(this.top, this.bottom, Math.min(10.0F, this.roll.at), Ease.clamp(this.roll.most - this.roll.at, 0.0F, 44.0F));
		int from = Math.max(0, (int)(this.roll.at / (CARD_HIGH + BETWEEN))) * columns;
		int to = Math.min(this.found.size(), from + ((int)((this.bottom - this.top) / (CARD_HIGH + BETWEEN)) + 2) * columns);
		for (int i = from; i < to; i++) {
			canvas.round(this.x(i, columns, w), this.y(i, columns), w, CARD_HIGH, ROUND, CARD);
		}
		for (int i = from; i < to; i++) {
			this.mod(canvas, this.found.get(i), this.x(i, columns, w), this.y(i, columns), w);
		}
		canvas.pop();
		bar(canvas, this.roll, this.panelX + this.panelW - 12.0F, this.top, this.bottom - 24.0F, this.time);
		this.keyboard(canvas);
		this.end(canvas);
	}

	private float x(final int i, final int columns, final float w) {
		return this.innerX + i % columns * (w + BETWEEN);
	}

	private float y(final int i, final int columns) {
		return this.top + i / columns * (CARD_HIGH + BETWEEN) - this.roll.at;
	}

	private void mod(final Canvas canvas, final Mod mod, final float x, final float y, final float w) {
		if (mod.room != w) {
			mod.room = w;
			mod.versionCut = canvas.cut(SMALL, mod.version, w * 0.4F);
			mod.nameCut = canvas.cut(NAME, mod.name, w - 48.0F - canvas.width(SMALL, mod.versionCut) - 16.0F);
			mod.lines = canvas.wrap(SMALL, mod.text, w - 48.0F);
			if (mod.lines.size() > 2) {
				mod.lines = new ArrayList<>(mod.lines.subList(0, 2));
				String last = mod.lines.get(1) + "…";
				mod.lines.set(1, canvas.cut(SMALL, last, w - 48.0F));
			}
		}
		canvas.text(NAME, mod.nameCut, x + 24.0F, y + 32.0F, TEXT);
		canvas.ending(SMALL, mod.versionCut, x + w - 24.0F, y + 32.0F, DIM);
		for (int i = 0; i < mod.lines.size(); i++) {
			canvas.text(SMALL, mod.lines.get(i), x + 24.0F, y + 63.0F + i * 25.0F, MUTED);
		}
	}
}
