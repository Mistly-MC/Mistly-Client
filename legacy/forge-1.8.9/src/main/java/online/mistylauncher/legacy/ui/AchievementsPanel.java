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

package online.mistylauncher.legacy.ui;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import net.minecraft.client.resources.I18n;
import online.mistylauncher.legacy.achievements.Achievements;
import online.mistylauncher.legacy.achievements.Catalog;
import online.mistylauncher.legacy.achievements.Game;
import online.mistylauncher.legacy.net.MistyNetwork;

/**
 * The Achievements category of the settings: the Minecraft advancements and achievements got in
 * any version, tab by tab as in the game, each with the versions it was got in (and when, and
 * where, under the mouse). Those the version played does not have are shown too, with the versions
 * that have them. The last button turns to the achievements (of 1.7 to 1.11); with them, the
 * first one turns back to the advancements (of 1.12 and later).
 */
final class AchievementsPanel {
	private static final int TABS_H = 16;
	private static final int CARD_H = 30;
	private static final int GAP = 4;
	private static final int GOT = 0xFF7FD69B;
	private static final int LATER = 0xFFE0B060;
	private static final int CHALLENGE = 0xFFB98CFF;

	/** Kept while the screen comes back: the kind this version has first. */
	private static String tab = Game.ADVANCEMENTS ? Catalog.TABS.get(0) : Catalog.ACHIEVEMENTS;
	private static int scroll;

	private int x;
	private int y;
	private int w;
	private int listY;
	private int listH;
	private int maxScroll;

	/** Lays the panel out in this box; the tabs, to add to the screen. */
	List<MistyButton> init(final int x, final int y, final int w, final int h, final Runnable rebuild) {
		this.x = x;
		this.y = y;
		this.w = w;
		this.listY = y + TABS_H + 18;
		this.listH = y + h - this.listY;
		final boolean old = tab.equals(Catalog.ACHIEVEMENTS);
		List<MistyButton> buttons = new ArrayList<MistyButton>();
		// the button to the other kind, as wide as its name needs; the tabs share the rest
		String other = I18n.format(old ? "misty.achievements.mode.progress" : "misty.achievements.mode.achievements");
		int tabs = Catalog.TABS.size();
		int otherW = Math.max((w - tabs * 2) / (tabs + 1), Ui.width(other) + 14);
		int last = w - otherW;
		int tabW = (last - tabs * 2) / tabs;
		if (old) {
			// the achievements are one list: back to the advancements on the left, the achievements
			// chosen on the right, where their button always is
			buttons.add(new MistyButton(x, y, otherW, TABS_H, other, new Runnable() {
				@Override
				public void run() {
					tab = Catalog.TABS.get(0);
					scroll = 0;
					rebuild.run();
				}
			}));
			buttons.add(new MistyButton(x + last, y, otherW, TABS_H, I18n.format("misty.achievements.mode.achievements"), new Runnable() {
				@Override
				public void run() {
				}
			}).selectedWhen(new MistyButton.Selected() {
				@Override
				public boolean get() {
					return true;
				}
			}));
		} else {
			for (int i = 0; i < tabs; i++) {
				final String name = Catalog.TABS.get(i);
				int tw = i == tabs - 1 ? last - 2 - i * (tabW + 2) : tabW;
				buttons.add(new MistyButton(x + i * (tabW + 2), y, tw, TABS_H, tabName(name), new Runnable() {
					@Override
					public void run() {
						tab = name;
						scroll = 0;
						rebuild.run();
					}
				}).selectedWhen(new MistyButton.Selected() {
					@Override
					public boolean get() {
						return tab.equals(name);
					}
				}));
			}
			buttons.add(new MistyButton(x + last, y, otherW, TABS_H, other, new Runnable() {
				@Override
				public void run() {
					tab = Catalog.ACHIEVEMENTS;
					scroll = 0;
					rebuild.run();
				}
			}));
		}
		int rows = (Catalog.tab(tab).size() + 1) / 2;
		this.maxScroll = Math.max(0, rows * (CARD_H + GAP) - GAP - this.listH);
		scroll = Ui.clamp(scroll, 0, this.maxScroll);
		MistyNetwork.refreshAchievements();
		return buttons;
	}

	/** A tab's name: the game's where it has the advancements, else the mod's copy. */
	private static String tabName(final String tab) {
		Catalog.Entry root = Catalog.find(tab + "/root");
		return root == null ? tab : root.title();
	}

	/** The mouse wheel over the list ({@code direction} > 0: up); whether it scrolled. */
	boolean scrolled(final int mouseY, final int direction) {
		if (this.maxScroll == 0 || mouseY < this.listY || mouseY > this.listY + this.listH) {
			return false;
		}
		scroll = Ui.clamp(scroll - Integer.signum(direction) * (CARD_H + GAP), 0, this.maxScroll);
		return true;
	}

	void render(final int mouseX, final int mouseY) {
		Map<String, List<Achievements.Got>> mine = Achievements.mine();

		// the progress over every tab (advancements or achievements), and whether the site has it
		boolean old = tab.equals(Catalog.ACHIEVEMENTS);
		int total = 0;
		int got = 0;
		for (Catalog.Entry entry : Catalog.all()) {
			if (entry.achievement() == old) {
				total++;
				if (mine.containsKey(entry.id)) {
					got++;
				}
			}
		}
		int lineY = this.y + TABS_H + 5;
		String count = I18n.format(old ? "misty.achievements.countOld" : "misty.achievements.count", got, total);
		Ui.text(count, this.x, lineY, Ui.TEXT);
		String status = this.status();
		int statusX = this.x + this.w - Ui.width(status);
		Ui.text(status, statusX, lineY, Ui.DIM);
		// the bar, between the two texts when there is room for it
		int barX = this.x + Ui.width(count) + 8;
		int barW = Math.min(Math.min(120, this.w / 4), statusX - 8 - barX);
		if (barW >= 20) {
			Ui.fill(barX, lineY + 3, barX + barW, lineY + 5, Ui.TRACK);
			Ui.fill(barX, lineY + 3, barX + barW * got / Math.max(1, total), lineY + 5, Ui.ACCENT);
		}

		List<Catalog.Entry> entries = Catalog.tab(tab);
		int colW = (this.w - GAP - 4) / 2;
		Catalog.Entry hovered = null;
		Ui.scissor(this.x, this.listY, this.w, this.listH);
		for (int i = 0; i < entries.size(); i++) {
			Catalog.Entry entry = entries.get(i);
			int cx = this.x + i % 2 * (colW + GAP);
			int cy = this.listY + i / 2 * (CARD_H + GAP) - scroll;
			if (cy + CARD_H < this.listY || cy > this.listY + this.listH) {
				continue;
			}
			this.card(entry, mine.get(entry.id), cx, cy, colW);
			if (mouseX >= cx && mouseX < cx + colW && mouseY >= Math.max(cy, this.listY) && mouseY < Math.min(cy + CARD_H, this.listY + this.listH)) {
				hovered = entry;
			}
		}
		Ui.endScissor();

		// the scroll bar
		if (this.maxScroll > 0) {
			int sx = this.x + this.w - 2;
			int barH = Math.max(12, this.listH * this.listH / (this.listH + this.maxScroll));
			int sy = this.listY + (this.listH - barH) * scroll / this.maxScroll;
			Ui.fill(sx, this.listY, sx + 2, this.listY + this.listH, Ui.alpha(Ui.ACCENT, 0.2F));
			Ui.fill(sx, sy, sx + 2, sy + barH, Ui.ACCENT);
		}

		if (hovered != null) {
			this.tooltip(hovered, mine.get(hovered.id), mouseX, mouseY);
		}
	}

	private String status() {
		String account = Game.account();
		int waiting = account == null ? 0 : Achievements.waiting(account);
		if (waiting > 0) {
			return I18n.format("misty.achievements.waiting", waiting);
		}
		if (Achievements.synced()) {
			return I18n.format("misty.achievements.synced");
		}
		return I18n.format(MistyNetwork.signedIn() || MistyNetwork.signingIn() ? "misty.achievements.syncing" : "misty.achievements.offline");
	}

	private void card(final Catalog.Entry entry, final List<Achievements.Got> where, final int cx, final int cy, final int colW) {
		boolean got = where != null && !where.isEmpty();
		boolean secret = entry.hidden && !got;
		boolean here = entry.here();
		int border = got ? (entry.challenge() ? CHALLENGE : Ui.ACCENT) : Ui.BORDER;
		Ui.card(cx, cy, colW, CARD_H, got ? 0xF0182544 : (here ? Ui.GLASS : 0x80111A30), got ? Ui.alpha(border, 0.6F) : border);
		if (secret) {
			Ui.centered("?", cx + 15, cy + 11, Ui.DIM);
		} else {
			Game.drawIcon(entry, cx + 7, cy + 7);
		}
		int textX = cx + 29;
		int room = colW - 29 - 6;
		String title = secret ? I18n.format("misty.achievements.secret") : entry.title();
		Ui.text(cut(title, room), textX, cy + 5, got ? Ui.TEXT : (here ? Ui.MUTED : Ui.DIM));
		String second;
		int color;
		if (got) {
			StringBuilder versions = new StringBuilder();
			for (Achievements.Got g : where) {
				versions.append(versions.length() == 0 ? "" : ", ").append(g.version);
			}
			second = I18n.format("misty.achievements.got", versions.toString());
			color = GOT;
		} else if (entry.gone()) {
			second = I18n.format("misty.achievements.until", entry.until);
			color = LATER;
		} else if (!here) {
			second = I18n.format("misty.achievements.since", entry.since);
			color = LATER;
		} else {
			second = secret ? I18n.format("misty.achievements.secret.text") : entry.description();
			color = Ui.DIM;
		}
		Ui.text(cut(second, room), textX, cy + 17, color);
	}

	/** Under the mouse: its name, what to do, and each version it was got in (when, where). */
	private void tooltip(final Catalog.Entry entry, final List<Achievements.Got> where, final int mouseX, final int mouseY) {
		boolean got = where != null && !where.isEmpty();
		boolean secret = entry.hidden && !got;
		int maxW = 230;
		List<String> lines = new ArrayList<String>();
		List<Integer> colors = new ArrayList<Integer>();
		lines.add(secret ? I18n.format("misty.achievements.secret") : entry.title());
		colors.add(Ui.TEXT);
		// a raw List in 1.7.10
		for (Object line : Ui.font().listFormattedStringToWidth(secret ? I18n.format("misty.achievements.secret.text") : entry.description(), maxW)) {
			lines.add((String)line);
			colors.add(Ui.MUTED);
		}
		if (got) {
			DateFormat date = DateFormat.getDateInstance(DateFormat.SHORT);
			for (Achievements.Got g : where) {
				String line = I18n.format("misty.achievements.gotIn", g.version, date.format(new Date(g.date * 1000)), place(g.place));
				for (Object part : Ui.font().listFormattedStringToWidth(line, maxW)) {
					lines.add((String)part);
					colors.add(GOT);
				}
			}
		} else if (entry.gone()) {
			lines.add(I18n.format("misty.achievements.notHereOld", entry.until));
			colors.add(LATER);
		} else if (!entry.here()) {
			lines.add(I18n.format("misty.achievements.notHere", entry.since));
			colors.add(LATER);
		} else {
			lines.add(I18n.format("misty.achievements.notYet"));
			colors.add(Ui.DIM);
		}
		int width = 0;
		for (String line : lines) {
			width = Math.max(width, Ui.width(line));
		}
		int height = lines.size() * 10 + 6;
		int screenW = Game.screenWidth();
		int screenH = Game.screenHeight();
		int tx = mouseX + 10 + width + 8 > screenW ? mouseX - width - 18 : mouseX + 10;
		int ty = Ui.clamp(mouseY - 4, 2, Math.max(2, screenH - height - 2));
		// above the items of the cards
		Game.front(true);
		Ui.card(tx, ty, width + 8, height, Ui.SURFACE, Ui.alpha(Ui.ACCENT, 0.5F));
		for (int i = 0; i < lines.size(); i++) {
			Ui.text(lines.get(i), tx + 4, ty + 4 + i * 10, colors.get(i));
		}
		Game.front(false);
	}

	/** "solo:My world" → "Solo (My world)"; a server's address as it is. */
	private static String place(final String place) {
		if (place.equals("solo")) {
			return I18n.format("misty.achievements.soloPlain");
		}
		if (place.startsWith("solo:")) {
			return I18n.format("misty.achievements.solo", place.substring(5));
		}
		return place;
	}

	/** The text, cut with "…" to fit. */
	private static String cut(final String text, final int room) {
		if (Ui.width(text) <= room) {
			return text;
		}
		return Ui.font().trimStringToWidth(text, room - Ui.width("…")) + "…";
	}
}
