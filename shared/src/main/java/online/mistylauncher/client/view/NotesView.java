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

/** What each version brought: the versions on the left, the notes of the chosen one on the right. */
public final class NotesView extends Panel {
	/** Its own words, in the player's language. */
	public static final class Words {
		public String title;
		public String back;
		/** On the version one plays with. */
		public String installed;
	}

	public static final class Release {
		private final String version;
		private final String date;
		private final boolean installed;
		/** A line that starts with "# " is a title, with "• " something of a list. */
		private final List<String> notes;
		private final Spot row;
		private List<Line> lines;
		private float room;
		private float high;

		public Release(final String version, final String date, final boolean installed, final List<String> notes) {
			this.version = version;
			this.date = date;
			this.installed = installed;
			this.notes = notes;
			this.row = new Spot(version, null);
		}
	}

	private static final class Line {
		final String text;
		final float y;
		final boolean title;
		/** The first line of something of a list: the dot is before it. */
		final boolean dot;
		final float x;

		Line(final String text, final float x, final float y, final boolean title, final boolean dot) {
			this.text = text;
			this.x = x;
			this.y = y;
			this.title = title;
			this.dot = dot;
		}
	}

	private static final float LIST = 260.0F;
	private static final float ROW_HIGH = 70.0F;
	private static final float TOP = 104.0F;
	private static final float LINE_HIGH = 31.0F;

	private static final Type BODY = regular(20.0F, -0.005F);
	private static final Type VERSION = bold(34.0F, -0.035F);

	/** In place of the notes: they come, or cannot be read. Null: they are there. */
	public String instead;

	private Words words = new Words();
	private final Spot backSpot = new Spot("", null);
	private List<Release> releases = new ArrayList<>();
	private Release open;
	private final Roll list = new Roll();
	private final Roll roll = new Roll();
	/** The width of the list: at least that of the title above it. */
	private float listW;
	private String said;
	private List<String> saidLines;

	public void clear(final Words words, final Runnable back, final Runnable changed) {
		this.words = words;
		this.changed = changed;
		this.backSpot.label = words.back;
		this.backSpot.tip = words.back;
		this.backSpot.action = back;
		this.list.top();
		this.releases(new ArrayList<>());
	}

	/** The versions, the last one first: it is the one shown. */
	public void releases(final List<Release> releases) {
		this.releases = releases;
		this.open = releases.isEmpty() ? null : releases.get(0);
		this.roll.top();
		this.spots.clear();
		this.spots.add(this.backSpot);
		for (Release release : releases) {
			release.row.action = () -> this.open(release);
			this.spots.add(release.row);
		}
		this.changed.run();
	}

	private void open(final Release release) {
		if (release != this.open) {
			this.open = release;
			this.roll.top();
		}
	}

	@Override
	public void scroll(final float ticks) {
		(this.mouseX < this.innerX + this.listW ? this.list : this.roll).wheel(ticks * 110.0F, this.time);
	}

	public void draw(final Canvas canvas, final float time, final float mouseX, final float mouseY) {
		this.start(canvas, 1240.0F, 860.0F, 24.0F, time, mouseX, mouseY);
		this.listW = Math.max(LIST, 76.0F + canvas.width(TITLE, this.words.title));
		float x = this.innerX + this.listW + 24.0F;
		float y = this.panelY + 24.0F;
		float w = this.panelX + this.panelW - 24.0F - x;
		float end = this.panelY + this.panelH - 24.0F;
		this.backSpot.at(this.innerX, this.panelY + 30.0F, 56.0F, 56.0F);
		this.list.follow(this.releases.size() * (ROW_HIGH + 6.0F) - 6.0F + 24.0F - (this.bottom - this.top), this.passed, canvas.scale());
		for (int i = 0; i < this.releases.size(); i++) {
			Spot row = this.releases.get(i).row;
			float at = i * (ROW_HIGH + 6.0F);
			if (row.focused) {
				this.list.aim = Ease.clamp(this.list.aim, at + ROW_HIGH + 40.0F - (this.bottom - this.top), at - 12.0F);
			}
			this.put(row, this.innerX - 12.0F, this.top + 4.0F + at - this.list.at, this.listW + 12.0F, ROW_HIGH, this.top);
		}
		this.hover();

		this.panel(canvas, BLACK);
		this.heading(canvas, this.backSpot, this.words.title);
		canvas.round(x, y, w, end - y, 28.0F, CARD);
		if (this.open == null) {
			if (this.instead != null) {
				this.said(canvas, x + w / 2.0F, (y + end) / 2.0F);
			}
		} else {
			this.versions(canvas);
			this.notes(canvas, this.open, x, y, w, end);
		}
		this.keyboard(canvas);
		this.end(canvas);
	}

	private void said(final Canvas canvas, final float x, final float middle) {
		if (!this.instead.equals(this.said)) {
			this.said = this.instead;
			this.saidLines = canvas.wrap(BODY, this.instead, 460.0F);
		}
		for (int i = 0; i < this.saidLines.size(); i++) {
			canvas.centered(BODY, this.saidLines.get(i), x, middle + (i - (this.saidLines.size() - 1) / 2.0F) * 28.0F, MUTED);
		}
	}

	private void versions(final Canvas canvas) {
		canvas.push();
		canvas.window(this.top, this.bottom, Math.min(10.0F, this.list.at), Ease.clamp(this.list.most - this.list.at, 0.0F, 44.0F));
		for (int i = 0; i < this.releases.size(); i++) {
			Release release = this.releases.get(i);
			Spot row = release.row;
			float y = this.top + 4.0F + i * (ROW_HIGH + 6.0F) - this.list.at;
			if (y > this.bottom || y + ROW_HIGH < this.top) {
				continue;
			}
			canvas.round(row.x, y, row.w, ROW_HIGH, 18.0F, release == this.open ? BUTTON_OVER : Ease.blend(BLACK, CARD_OVER, row.glow));
			canvas.text(NAME, release.version, row.x + 20.0F, y + ROW_HIGH / 2.0F - 12.0F, TEXT);
			canvas.text(SMALL, release.date, row.x + 20.0F, y + ROW_HIGH / 2.0F + 14.0F, MUTED);
			if (release.installed) {
				canvas.disc(row.x + row.w - 24.0F, y + ROW_HIGH / 2.0F, 5.0F, OK);
			}
		}
		canvas.pop();
		bar(canvas, this.list, this.innerX + this.listW + 20.0F, this.top, this.bottom, this.time);
	}

	private void notes(final Canvas canvas, final Release release, final float x, final float y, final float w, final float end) {
		float left = x + 36.0F;
		canvas.text(VERSION, release.version, left, y + 42.0F, TEXT);
		canvas.text(SMALL, release.date, left, y + 76.0F, MUTED);
		if (release.installed) {
			float wide = canvas.width(SMALL_ON, this.words.installed) + 30.0F;
			float at = left + canvas.width(VERSION, release.version) + 16.0F;
			canvas.round(at, y + 25.0F, wide, 34.0F, 17.0F, 0x268FE0BD);
			canvas.text(SMALL_ON, this.words.installed, at + 15.0F, y + 42.0F, OK);
		}
		canvas.rect(x, y + TOP, w, 1.0F, LINE);
		float room = w - 72.0F;
		if (release.room != room) {
			release.room = room;
			lay(canvas, release, room);
		}
		float from = y + TOP + 1.0F;
		this.roll.follow(release.high - (end - from), this.passed, canvas.scale());
		canvas.push();
		canvas.window(from, end, Math.min(30.0F, this.roll.at), Ease.clamp(this.roll.most - this.roll.at, 0.0F, 50.0F));
		for (int i = 0; i < release.lines.size(); i++) {
			Line line = release.lines.get(i);
			float at = from + line.y - this.roll.at;
			if (at > from - 20.0F && at < end + 20.0F) {
				if (line.dot) {
					canvas.disc(left + 5.0F, at + 1.0F, 3.0F, MUTED);
				}
				canvas.text(line.title ? ROW : BODY, line.text, left + line.x, at, line.title ? TEXT : 0xFFD4D4D8);
			}
		}
		canvas.pop();
		bar(canvas, this.roll, x + w - 8.0F, from, end, this.time);
	}

	private static void lay(final Canvas canvas, final Release release, final float room) {
		release.lines = new ArrayList<>();
		float y = 24.0F;
		for (String note : release.notes) {
			boolean title = note.startsWith("# ");
			boolean dot = note.startsWith("• ");
			if (title) {
				y += release.lines.isEmpty() ? 6.0F : 24.0F;
			}
			boolean first = true;
			for (String text : canvas.wrap(title ? ROW : BODY, title || dot ? note.substring(2) : note, room - (dot ? 24.0F : 0.0F))) {
				release.lines.add(new Line(text, dot ? 24.0F : 0.0F, y + LINE_HIGH / 2.0F, title, dot && first));
				first = false;
				y += LINE_HIGH;
			}
			y += title ? 4.0F : 7.0F;
		}
		release.high = y + 30.0F;
	}
}
