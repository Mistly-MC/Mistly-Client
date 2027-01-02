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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Type;

/** The conversations: the friends on the left, what one says with the chosen one on the right. */
public final class ChatView extends Panel {
	/** Its own words, in the player's language. */
	public static final class Words {
		public String title;
		public String back;
		public String online;
		public String offline;
		public String seen;
		/** In place of "online", while they write. */
		public String typing;
		public String hint;
		public String send;
	}

	/** Someone to talk with. */
	public static final class Friend {
		private final String id;
		private final String name;
		private final boolean online;
		private final boolean unread;
		/** Opens the conversation. */
		private final Spot row;
		private String cut;

		public Friend(final String id, final String name, final boolean online, final boolean unread, final Runnable open) {
			this.id = id;
			this.name = name;
			this.online = online;
			this.unread = unread;
			this.row = new Spot(name, open);
		}
	}

	public static final class Message {
		public final long id;
		public final boolean mine;
		private final String text;
		/** When it was sent, said under the mouse. */
		private final String when;
		private List<String> lines;
		private float room;
		private float wide;
		/** Between it and the one before. */
		private float gap;
		private float glow;
		/** An invitation: where to, and the button that goes there; null: a message as the others. */
		private final String title;
		private final Spot join;
		private String cut;

		public Message(final long id, final boolean mine, final String text, final String when) {
			this(id, mine, text, when, null, null);
		}

		/** One that invites to {@code title}: a card with the button {@code join}, and {@code text} under the title. */
		public Message(final long id, final boolean mine, final String text, final String when, final String title, final Spot join) {
			this.id = id;
			this.mine = mine;
			this.text = text;
			this.when = when;
			this.title = title;
			this.join = join;
		}

		private float high() {
			return this.join == null ? this.lines.size() * LINE_HIGH + 24.0F : 32.0F + 26.0F + this.lines.size() * CARD_LINE;
		}
	}

	private static final float LIST = 360.0F;
	private static final float ROW = 76.0F;
	private static final float FACE = 44.0F;
	private static final float TOP = 92.0F;
	private static final float INPUT = 60.0F;
	private static final float LINE_HIGH = 28.0F;
	/** An invitation: its lines, the square of its icon and its button. */
	private static final float CARD_LINE = 24.0F;
	private static final float CARD_ICON = 50.0F;
	private static final float CARD_BUTTON = 48.0F;
	private static final int THEIRS = 0xFF26262B;
	/** The bubble with three dots, and what is above it. */
	private static final float DOTS_W = 82.0F;
	private static final float DOTS_H = 48.0F;
	private static final float DOTS_GAP = 18.0F;

	private static final Type BODY = regular(20.0F, -0.005F);
	private static final Type WHO = bold(26.0F, -0.025F);

	/** What was said, the oldest first. */
	public final List<Message> messages = new ArrayList<>();
	/** The friend read up to this one; 0: none of them, or they answered since. */
	public long seen;
	/** In place of the messages: they come, there are none, or they cannot be read. Null: they are there. */
	public String instead;
	/** Under them: it is being sent, or what went wrong. */
	public String status = "";
	public boolean failed;
	/** The friend is writing to you. */
	public boolean typing;
	/** You wrote something in the box: said at each letter. */
	public Runnable wrote = () -> { };
	public final Field draft;
	public final Spot send = new Spot("", null);

	private Words words = new Words();
	private final Spot backSpot = new Spot("", null);
	private final Spot profile = new Spot("", null);
	private List<Friend> friends = new ArrayList<>();
	private String nobody = "";
	private String open;
	/** What was written to each friend and not sent yet, and the account that wrote it. */
	private final Map<String, String> drafts = new HashMap<>();
	private String account;
	/** How much of the bubble with three dots is there. */
	private float dots;
	private final Roll list = new Roll();
	private final Roll roll = new Roll();
	/** How high all the messages are, as they were at the frame before. */
	private float all;
	private String said;
	private List<String> saidLines;
	/** The invitations that are among the places to click. */
	private int joins;

	/** The width of the list: at least that of the title above it. */
	private float listW;
	private float chatX;
	private float chatW;
	private float chatBottom;

	/** {@code most}: the letters of a message, at most. */
	public ChatView(final int most) {
		this.draft = new Field("", "", most, text -> this.written());
		this.roll.fromEnd = true;
	}

	/** Empties it, to be filled again; {@code account}: who writes, the drafts of another one are not theirs. */
	public void clear(final Words words, final String account, final Runnable back, final Runnable send, final Runnable changed) {
		this.words = words;
		this.changed = changed;
		this.backSpot.label = words.back;
		this.backSpot.tip = words.back;
		this.backSpot.action = back;
		this.send.label = words.send;
		this.send.tip = words.send;
		this.send.action = send;
		this.send.enabled = true;
		this.draft.label = words.hint;
		if (!account.equals(this.account)) {
			this.account = account;
			this.drafts.clear();
		}
		this.friends = new ArrayList<>();
		this.open = null;
		this.talk();
	}

	/** The friends, in their order; {@code nobody}: said when there is none. */
	public void friends(final List<Friend> friends, final String nobody) {
		this.friends = friends;
		this.nobody = nobody;
		this.refresh();
	}

	/** This one's conversation is shown now, empty yet; {@code profile} opens what is known of them. */
	public void open(final String id, final String profileOf, final Runnable profile) {
		this.open = id;
		this.profile.label = profileOf;
		this.profile.tip = profileOf;
		this.profile.action = profile;
		this.talk();
		this.refresh();
	}

	private void talk() {
		this.messages.clear();
		this.joins = 0;
		this.seen = 0;
		this.instead = null;
		this.status = "";
		this.typing = false;
		this.dots = 0.0F;
		this.write(this.draftOf(this.open));
		this.roll.top();
		this.all = 0.0F;
	}

	private String draftOf(final String friend) {
		String draft = friend == null ? null : this.drafts.get(friend);
		return draft == null ? "" : draft;
	}

	/** Puts this in the box, the caret after it. */
	private void write(final String text) {
		this.draft.text = text;
		this.draft.caret = text.length();
		this.draft.anchor = text.length();
	}

	/** The player changed what is in the box. */
	private void written() {
		this.drafts.put(this.open, this.draft.text);
		if (this.failed) {
			this.failed = false;
			this.status = "";
		}
		if (!this.draft.text.trim().isEmpty()) {
			this.wrote.run();
		}
	}

	/** What is in the box, which is empty at once: one can write what follows while it is sent. */
	public String take() {
		String text = this.draft.text;
		this.drafts.remove(this.open);
		this.write("");
		this.end();
		return text;
	}

	/** It could not be sent to this friend: it goes back in their box, before what was written since. */
	public void giveBack(final String friend, final String text) {
		boolean here = friend.equals(this.open);
		String since = here ? this.draft.text : this.draftOf(friend);
		String all = since.trim().isEmpty() ? text : text + " " + since;
		if (all.length() > this.draft.max) {
			all = all.substring(0, this.draft.max);
		}
		this.drafts.put(friend, all);
		if (here) {
			this.write(all);
		}
	}

	/** Messages came or went: the buttons of the invitations follow. */
	public void talked() {
		int joins = 0;
		for (Message message : this.messages) {
			joins += message.join == null ? 0 : 31 * Long.hashCode(message.id) + 1;
		}
		if (joins != this.joins) {
			this.joins = joins;
			this.refresh();
		}
	}

	/** Back to the last message. */
	public void end() {
		this.roll.top();
	}

	private void refresh() {
		this.spots.clear();
		this.spots.add(this.backSpot);
		for (Friend friend : this.friends) {
			this.spots.add(friend.row);
		}
		if (this.open != null) {
			this.spots.add(this.profile);
			for (Message message : this.messages) {
				if (message.join != null) {
					this.spots.add(message.join);
				}
			}
			this.spots.add(this.draft);
			this.spots.add(this.send);
		}
		this.changed.run();
	}

	@Override
	public void scroll(final float ticks) {
		if (this.mouseX < this.chatX) {
			this.list.wheel(ticks * 90.0F, this.time);
		} else {
			this.roll.wheel(-ticks * 90.0F, this.time);
		}
	}

	// ── a frame ──

	public void draw(final Canvas canvas, final Faces faces, final float time, final float mouseX, final float mouseY) {
		this.start(canvas, 1360.0F, 880.0F, 24.0F, time, mouseX, mouseY);
		this.listW = Math.max(LIST, 76.0F + canvas.width(TITLE, this.words.title));
		this.chatX = this.innerX + this.listW + 24.0F;
		this.chatW = this.panelX + this.panelW - 24.0F - this.chatX;
		this.chatBottom = this.panelY + this.panelH - 24.0F;
		this.backSpot.at(this.innerX, this.panelY + 30.0F, 56.0F, 56.0F);
		this.list.follow(this.friends.size() * (ROW + 6.0F) - 6.0F + 24.0F - (this.bottom - this.top), this.passed, canvas.scale());
		for (int i = 0; i < this.friends.size(); i++) {
			Spot row = this.friends.get(i).row;
			if (row.focused) {
				float y = i * (ROW + 6.0F);
				this.list.aim = Ease.clamp(this.list.aim, y + ROW + 40.0F - (this.bottom - this.top), y - 12.0F);
			}
			this.put(row, this.innerX - 12.0F, this.top + 4.0F + i * (ROW + 6.0F) - this.list.at, this.listW + 12.0F, ROW, this.top);
		}
		this.profile.at(this.chatX + this.chatW - 20.0F - 52.0F, this.panelY + 24.0F + 20.0F, 52.0F, 52.0F);
		this.draft.at(this.chatX + 20.0F, this.chatBottom - 20.0F - INPUT, this.chatW - 40.0F - INPUT - 12.0F, INPUT);
		this.send.at(this.chatX + this.chatW - 20.0F - INPUT, this.chatBottom - 20.0F - INPUT, INPUT, INPUT);
		this.hover();

		this.panel(canvas, BLACK);
		this.heading(canvas, this.backSpot, this.words.title);
		if (this.friends.isEmpty() && this.open == null) {
			canvas.round(this.panelX + 24.0F, this.top, this.panelW - 48.0F, this.chatBottom - this.top, 28.0F, CARD);
			this.said(canvas, "users", this.nobody, this.panelX + this.panelW / 2.0F, (this.top + this.chatBottom) / 2.0F);
		} else {
			this.list(canvas, faces);
			canvas.round(this.chatX, this.panelY + 24.0F, this.chatW, this.panelH - 48.0F, 28.0F, CARD);
			this.talk(canvas, faces);
		}
		this.keyboard(canvas);
		this.end(canvas);
	}

	private void list(final Canvas canvas, final Faces faces) {
		canvas.push();
		canvas.window(this.top, this.bottom, Math.min(10.0F, this.list.at), Ease.clamp(this.list.most - this.list.at, 0.0F, 44.0F));
		for (int i = 0; i < this.friends.size(); i++) {
			Friend friend = this.friends.get(i);
			Spot row = friend.row;
			float y = this.top + 4.0F + i * (ROW + 6.0F) - this.list.at;
			if (y > this.bottom || y + ROW < this.top) {
				continue;
			}
			canvas.round(row.x, y, row.w, ROW, 18.0F, this.under(friend));
			if (friend.cut == null) {
				friend.cut = canvas.cut(NAME, friend.name, row.w - 12.0F - FACE - 14.0F - 40.0F);
			}
			float x = row.x + 12.0F + FACE + 14.0F;
			canvas.text(NAME, friend.cut, x, y + ROW / 2.0F - 13.0F, TEXT);
			canvas.disc(x + 4.0F, y + ROW / 2.0F + 14.0F, 4.0F, friend.online ? OK : DIM);
			canvas.text(SMALL, friend.online ? this.words.online : this.words.offline, x + 16.0F, y + ROW / 2.0F + 14.0F, friend.online ? MUTED : DIM);
			if (friend.unread) {
				canvas.disc(row.x + row.w - 24.0F, y + ROW / 2.0F, 7.0F, WHITE);
			}
		}
		for (int i = 0; i < this.friends.size(); i++) {
			Friend friend = this.friends.get(i);
			head(canvas, faces, friend.id, friend.name, friend.row.x + 12.0F, this.top + 4.0F + i * (ROW + 6.0F) - this.list.at + (ROW - FACE) / 2.0F, FACE, this.under(friend),
				this.top, this.bottom);
		}
		canvas.pop();
		bar(canvas, this.list, this.chatX - 4.0F, this.top, this.bottom, this.time);
	}

	/** The colour of their line; the panel's own while nothing is on it. */
	private int under(final Friend friend) {
		return friend.id.equals(this.open) ? BUTTON_OVER : Ease.blend(BLACK, CARD_OVER, friend.row.glow);
	}

	private void talk(final Canvas canvas, final Faces faces) {
		float y = this.panelY + 24.0F;
		if (this.open == null) {
			return;
		}
		Friend with = null;
		for (int i = 0; i < this.friends.size(); i++) {
			if (this.friends.get(i).id.equals(this.open)) {
				with = this.friends.get(i);
			}
		}
		if (with != null) {
			float x = this.chatX + 24.0F + 48.0F + 16.0F;
			canvas.text(WHO, with.name, x, y + TOP / 2.0F - 12.0F, TEXT);
			canvas.disc(x + 4.0F, y + TOP / 2.0F + 17.0F, 4.0F, with.online ? OK : DIM);
			canvas.text(SMALL, this.typing ? this.words.typing : with.online ? this.words.online : this.words.offline, x + 16.0F, y + TOP / 2.0F + 17.0F, MUTED);
			head(canvas, faces, with.id, with.name, this.chatX + 24.0F, y + (TOP - 48.0F) / 2.0F, 48.0F, CARD, 0.0F, canvas.height());
			canvas.round(this.profile.x, this.profile.y, 52.0F, 52.0F, 16.0F, Ease.blend(BUTTON, BUTTON_OVER, this.profile.glow));
			canvas.icon("user", this.profile.x + 26.0F, this.profile.y + 26.0F, 23.0F, 2.0F, TEXT);
		}
		canvas.rect(this.chatX, y + TOP, this.chatW, 1.0F, LINE);
		float from = y + TOP + 1.0F;
		float to = this.draft.y - 34.0F;
		if (this.instead != null) {
			this.said(canvas, "message", this.instead, this.chatX + this.chatW / 2.0F, (from + to) / 2.0F);
		} else {
			this.messages(canvas, from, to);
		}

		canvas.round(this.draft.x, this.draft.y, this.draft.w, INPUT, 18.0F, Ease.blend(CARD_OVER, 0xFF26262B, this.draft.writing ? 1.0F : this.draft.glow));
		this.draft.draw(canvas, BODY, this.draft.x + 22.0F, this.draft.y + INPUT / 2.0F, this.draft.w - 44.0F, this.words.hint, this.time);
		boolean ready = this.send.enabled && !this.draft.text.trim().isEmpty();
		canvas.round(this.send.x, this.send.y, INPUT, INPUT, 18.0F, ready ? Ease.blend(TEXT, WHITE, this.send.glow) : BUTTON);
		canvas.icon("send", this.send.x + INPUT / 2.0F - 1.0F, this.send.y + INPUT / 2.0F + 1.0F, 23.0F, 2.0F, ready ? INK : DIM);
		if (!this.status.isEmpty()) {
			canvas.text(SMALL, canvas.cut(SMALL, this.status, this.chatW - 48.0F), this.chatX + 24.0F, this.draft.y - 18.0F, this.failed ? ALERT : MUTED);
		}
	}

	/** Where there is nothing else to show: why. */
	private void said(final Canvas canvas, final String icon, final String text, final float x, final float middle) {
		if (!text.equals(this.said)) {
			this.said = text;
			this.saidLines = canvas.wrap(BODY, text, 460.0F);
		}
		float y = middle - this.saidLines.size() * 14.0F;
		canvas.icon(icon, x, y - 34.0F, 44.0F, 1.7F, DIM);
		for (int i = 0; i < this.saidLines.size(); i++) {
			canvas.centered(BODY, this.saidLines.get(i), x, y + 20.0F + i * 28.0F, MUTED);
		}
	}

	private void messages(final Canvas canvas, final float from, final float to) {
		float room = this.chatW * 0.7F - 44.0F;
		float all = 0.0F;
		for (int i = 0; i < this.messages.size(); i++) {
			Message message = this.messages.get(i);
			if (message.room != room && message.join != null) {
				this.card(canvas, message, room);
			} else if (message.room != room) {
				message.room = room;
				message.lines = canvas.wrap(BODY, message.text, room);
				message.wide = 0.0F;
				for (String line : message.lines) {
					message.wide = Math.max(message.wide, canvas.width(BODY, line) + 44.0F);
				}
			}
			message.gap = i == 0 ? 20.0F : this.messages.get(i - 1).mine == message.mine ? 5.0F : 18.0F;
			all += message.gap + message.high() + (message.id == this.seen ? 30.0F : 0.0F);
		}
		float dots = this.dots;
		this.dots = Ease.mix(dots, this.typing ? 1.0F : 0.0F, Ease.follow(this.passed, 14.0F));
		if (!this.typing && this.dots < 0.01F) {
			this.dots = 0.0F;
		}
		float under = this.dots * (DOTS_GAP + DOTS_H);
		all += under;
		if (this.roll.aim > 0.0F && this.all > 0.0F && (all > this.all || this.dots < dots)) {
			// one reads what was said before: the new ones do not move it
			this.roll.shift(all - this.all);
		}
		this.all = all;
		this.roll.follow(all - (to - from), this.passed, canvas.scale());
		canvas.push();
		canvas.window(from, to, Ease.clamp(this.roll.most - this.roll.at, 0.0F, 30.0F), Math.min(10.0F, this.roll.at));
		float y = to + this.roll.at;
		if (this.dots > 0.0F) {
			this.dots(canvas, y - DOTS_H * this.dots);
			y -= under;
		}
		for (int i = 0; i < this.messages.size(); i++) {
			Spot join = this.messages.get(i).join;
			if (join != null) {
				// out of what is seen, unless it is drawn below
				join.at(0.0F, 0.0F, 0.0F, 0.0F);
			}
		}
		for (int i = this.messages.size() - 1; i >= 0 && y > from; i--) {
			Message message = this.messages.get(i);
			if (message.id == this.seen) {
				canvas.ending(SMALL, this.words.seen, this.chatX + this.chatW - 28.0F, y - 13.0F, DIM);
				y -= 30.0F;
			}
			y -= message.high();
			if (y < to) {
				this.bubble(canvas, message, y, from, to);
			}
			y -= message.gap;
		}
		canvas.pop();
		bar(canvas, this.roll, this.chatX + this.chatW - 6.0F, from, to, this.time);
	}

	/** They write: three dots that jump one after the other. */
	private void dots(final Canvas canvas, final float y) {
		float x = this.chatX + 24.0F;
		canvas.round(x, y, DOTS_W, DOTS_H, 20.0F, Ease.fade(THEIRS, this.dots));
		for (int i = 0; i < 3; i++) {
			float jump = Ease.still ? 0.0F : Math.max(0.0F, (float)Math.sin(this.time % 1.2F / 1.2F * Math.PI * 2.0 - i * 0.8));
			canvas.disc(x + DOTS_W / 2.0F + (i - 1) * 15.0F, y + DOTS_H / 2.0F - jump * 5.0F, 4.0F, Ease.fade(Ease.blend(MUTED, TEXT, jump), this.dots));
		}
	}

	/** The texts of an invitation, in a card {@code room} wide at most, its sides aside. */
	private void card(final Canvas canvas, final Message message, final float room) {
		message.room = room;
		float beside = 16.0F + CARD_ICON + 16.0F + 22.0F + this.joinW(canvas, message.join) + 16.0F;
		float text = Math.max(120.0F, room + 44.0F - beside);
		message.cut = canvas.cut(NAME, message.title, text);
		message.lines = canvas.wrap(SMALL, message.text, text);
		message.wide = canvas.width(NAME, message.cut);
		for (String line : message.lines) {
			message.wide = Math.max(message.wide, canvas.width(SMALL, line));
		}
		message.wide += beside;
	}

	private float joinW(final Canvas canvas, final Spot join) {
		return canvas.width(CHIP_ON, join.label) + 44.0F;
	}

	private void invitation(final Canvas canvas, final Message message, final float x, final float y, final float from, final float to) {
		float high = message.high();
		float middle = y + high / 2.0F;
		canvas.round(x + 16.0F, middle - CARD_ICON / 2.0F, CARD_ICON, CARD_ICON, 15.0F, BLACK);
		canvas.icon("cube", x + 16.0F + CARD_ICON / 2.0F, middle, 25.0F, 2.0F, TEXT);
		float text = x + 16.0F + CARD_ICON + 16.0F;
		canvas.text(NAME, message.cut, text, y + 16.0F + 13.0F, TEXT);
		for (int i = 0; i < message.lines.size(); i++) {
			canvas.text(SMALL, message.lines.get(i), text, y + 16.0F + 26.0F + CARD_LINE / 2.0F + i * CARD_LINE, MUTED);
		}
		Spot join = message.join;
		float wide = this.joinW(canvas, join);
		float left = x + message.wide - 16.0F - wide;
		float top = middle - CARD_BUTTON / 2.0F;
		boolean ready = join.enabled;
		canvas.round(left, top, wide, CARD_BUTTON, 16.0F, ready ? Ease.blend(TEXT, 0xFFD4D4D8, join.glow) : BUTTON_OVER);
		canvas.centered(CHIP_ON, join.label, left + wide / 2.0F, middle, ready ? INK : MUTED);
		float first = Math.max(top, from);
		join.at(left, first, wide, Math.max(0.0F, Math.min(top + CARD_BUTTON, to) - first));
	}

	private void bubble(final Canvas canvas, final Message message, final float y, final float from, final float to) {
		float x = message.mine ? this.chatX + this.chatW - 24.0F - message.wide : this.chatX + 24.0F;
		boolean over = this.mouseY > from && this.mouseY < to && this.mouseY >= y && this.mouseY < y + message.high() && this.mouseX >= x && this.mouseX < x + message.wide;
		message.glow = Ease.mix(message.glow, over ? 1.0F : 0.0F, Ease.follow(this.passed, 20.0F));
		canvas.round(x, y, message.wide, message.high(), 20.0F, message.mine ? TEXT : THEIRS);
		if (message.join != null) {
			this.invitation(canvas, message, x, y, from, to);
		} else {
			for (int i = 0; i < message.lines.size(); i++) {
				canvas.text(BODY, message.lines.get(i), x + 22.0F, y + 12.0F + LINE_HIGH / 2.0F + i * LINE_HIGH, message.mine ? INK : TEXT);
			}
		}
		if (message.glow > 0.01F) {
			float middle = y + message.high() / 2.0F;
			if (message.mine) {
				canvas.ending(SMALL, message.when, x - 14.0F, middle, Ease.fade(MUTED, message.glow));
			} else {
				canvas.text(SMALL, message.when, x + message.wide + 14.0F, middle, Ease.fade(MUTED, message.glow));
			}
		}
	}
}
