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

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;
import online.mistylauncher.legacy.net.Chat;
import online.mistylauncher.legacy.net.MistyNetwork;
import org.lwjgl.input.Keyboard;

/**
 * The Mistly conversations in game, as in the newer versions: your Mistly friends on the left
 * (online, unread), the conversation with the one picked on the right, and a line to write. They
 * are the launcher's conversations (its Friends page): the same messages, read and sent through the
 * Mistly network. Opened from the pause menu, the main menu or with the conversations key (R).
 */
public final class ConversationsScreen extends MistyScreen {
	private static final int MAX_W = 470;
	private static final int MAX_H = 300;
	private static final int HEADER = 22;
	private static final int PAD = 8;
	private static final int LIST_W = 120;
	private static final int ROW = 18;
	private static final int ROW_GAP = 2;
	private static final int LINE = 10;
	private static final int INPUT = 18;
	private static final int SEND_W = 64;
	/** The conversation is read again this often (3 seconds), the friends list a little less. */
	private static final int READ_TICKS = 60;
	private static final int FRIENDS_TICKS = 40;
	/** The most messages kept on screen. */
	private static final int KEEP = 200;
	private static final int MINE = 0xFF2F5FB8;
	private static final int THEIRS = 0xFF1C2742;
	private static final int ERROR = 0xFFFF7A8A;

	/** The friend whose conversation is open (uuid with dashes), null: none yet. */
	private String selected;
	private final List<Chat.Message> messages = new ArrayList<Chat.Message>();
	private long lastId;
	private long seen;
	private boolean loading;
	private boolean loaded;
	private boolean unavailable;
	/** Lines scrolled up from the newest message. */
	private int scroll;
	private int listScroll;
	private int ticks;
	private String draft = "";
	private boolean sending;
	private String status = "";
	private List<Chat.Friend> shown = Collections.emptyList();
	private GuiTextField box;
	private MistyButton send;
	/** Your own uuid, as the messages name their author. */
	private final String me;

	/** {@code friend}: the conversation to open (uuid with dashes), null for the first friend. */
	public ConversationsScreen(final String friend, final GuiScreen parent) {
		super(parent);
		this.selected = friend;
		this.me = Chat.plain(String.valueOf(MistyNetwork.selfId()));
		MistyNetwork.refreshFriends();
	}

	/** Opens the conversations over the screen shown now ({@code friend}: the one to open, or null). */
	public static void open(final String friend) {
		Minecraft minecraft = Minecraft.getMinecraft();
		minecraft.displayGuiScreen(new ConversationsScreen(friend, minecraft.currentScreen));
	}

	@Override
	protected float veil() {
		return 0.6F;
	}

	private int frameW() {
		return Math.min(this.width - 20, MAX_W);
	}

	private int frameH() {
		return Math.min(this.height - 20, MAX_H);
	}

	private int frameX() {
		return (this.width - this.frameW()) / 2;
	}

	private int frameY() {
		return (this.height - this.frameH()) / 2;
	}

	/** Left of the conversation, right of the friends list. */
	private int chatX() {
		return this.frameX() + PAD + LIST_W + PAD;
	}

	private int chatW() {
		return this.frameX() + this.frameW() - PAD - this.chatX();
	}

	private int inputY() {
		return this.frameY() + this.frameH() - PAD - INPUT;
	}

	private int listRows() {
		return Math.max(1, (this.frameH() - HEADER - 2 * PAD + ROW_GAP) / (ROW + ROW_GAP));
	}

	@Override
	public void initGui() {
		Keyboard.enableRepeatEvents(true);
		this.shown = MistyNetwork.friends();
		if (this.selected == null && !this.shown.isEmpty()) {
			this.openConversation(this.shown.get(0).uuid);
		}
		this.listScroll = Ui.clamp(this.listScroll, 0, Math.max(0, this.shown.size() - this.listRows()));
		int x = this.frameX() + PAD;
		int y = this.frameY() + HEADER + PAD;
		for (int i = 0; i < this.listRows() && this.listScroll + i < this.shown.size(); i++) {
			final Chat.Friend friend = this.shown.get(this.listScroll + i);
			// the head opens the friend's profile, the name their conversation
			this.add(new MistyButton(x, y + i * (ROW + ROW_GAP), ROW, ROW, friend.name, () -> this.mc.displayGuiScreen(new ProfileScreen(friend.uuid, friend.name, this))) {
				@Override
				protected void drawContents(final int mouseX, final int mouseY) {
					boolean hot = this.hovered;
					Ui.card(this.xPosition, this.yPosition, ROW, ROW, hot ? Ui.GLASS_HOVER : Ui.GLASS, hot ? Ui.ACCENT : Ui.BORDER);
					Heads.draw(friend.uuid, friend.name, this.xPosition + 3, this.yPosition + 3, ROW - 6);
				}
			}.tooltip(I18n.format("misty.profile.open", friend.name)));
			this.add(new MistyButton(x + ROW + 2, y + i * (ROW + ROW_GAP), LIST_W - ROW - 2, ROW, label(friend), new Runnable() {
				@Override
				public void run() {
					ConversationsScreen.this.pick(friend.uuid);
				}
			}).alignLeft().selectedWhen(new MistyButton.Selected() {
				@Override
				public boolean get() {
					return friend.uuid.equals(ConversationsScreen.this.selected);
				}
			}));
		}
		this.box = null;
		this.send = null;
		if (this.selected != null) {
			// the text is written over a Mistly card (drawn under it), not the game's black box
			GuiTextField input = new GuiTextField(0, Ui.font(), this.chatX() + 5, this.inputY() + 5, this.chatW() - SEND_W - 14, INPUT - 6);
			input.setEnableBackgroundDrawing(false);
			input.setMaxStringLength(MistyNetwork.MAX_MESSAGE);
			input.setText(this.draft);
			input.setFocused(true);
			this.box = input;
			this.send = this.add(new MistyButton(this.chatX() + this.chatW() - SEND_W, this.inputY(), SEND_W, INPUT, I18n.format("misty.friends.send"), new Runnable() {
				@Override
				public void run() {
					ConversationsScreen.this.send();
				}
			}).primary());
			this.send.enabled = !this.sending;
		}
	}

	@Override
	public void onGuiClosed() {
		Keyboard.enableRepeatEvents(false);
	}

	/** "● Name", the dot green when online; an envelope before an unread conversation. */
	private static String label(final Chat.Friend friend) {
		return (friend.unread ? "§6✉ " : friend.online ? "§a● " : "§8● ") + "§r" + friend.name;
	}

	private void pick(final String uuid) {
		if (!uuid.equals(this.selected)) {
			this.openConversation(uuid);
			this.rebuild();
		}
	}

	/** Opens the conversation with {@code uuid}: read from its last messages. */
	private void openConversation(final String uuid) {
		this.selected = uuid;
		this.messages.clear();
		this.lastId = 0;
		this.seen = 0;
		this.scroll = 0;
		this.loaded = false;
		this.unavailable = false;
		this.draft = "";
		this.status = "";
		this.read();
	}

	/** The new messages of the open conversation (all of its last ones the first time). */
	private void read() {
		final String uuid = this.selected;
		if (uuid == null || this.loading) {
			return;
		}
		this.loading = true;
		MistyNetwork.messages(uuid, this.lastId, new java.util.function.Consumer<Chat.Conversation>() {
			@Override
			public void accept(final Chat.Conversation conversation) {
				ConversationsScreen.this.read(uuid, conversation);
			}
		});
	}

	private void read(final String uuid, final Chat.Conversation conversation) {
		this.loading = false;
		if (!uuid.equals(this.selected)) {
			return;
		}
		this.loaded = true;
		if (conversation == null) {
			this.unavailable = true;
			return;
		}
		this.unavailable = false;
		// read now: the friends list is read again, the unread mark and the red dot go
		for (Chat.Friend friend : MistyNetwork.friends()) {
			if (friend.unread && friend.uuid.equals(uuid)) {
				MistyNetwork.refreshFriends();
				break;
			}
		}
		this.seen = Math.max(this.seen, conversation.seen);
		for (Iterator<Chat.Message> it = this.messages.iterator(); it.hasNext();) {
			if (conversation.deleted.contains(it.next().id)) {
				it.remove();
			}
		}
		for (Chat.Message message : conversation.messages) {
			if (message.id > this.lastId) {
				this.messages.add(message);
				this.lastId = message.id;
			}
		}
		if (this.messages.size() > KEEP) {
			this.messages.subList(0, this.messages.size() - KEEP).clear();
		}
	}

	private void send() {
		final String uuid = this.selected;
		if (uuid == null || this.sending || this.draft.trim().isEmpty()) {
			return;
		}
		this.sending = true;
		this.status = I18n.format("misty.friends.sending");
		this.setSendActive();
		MistyNetwork.sendMessage(uuid, this.draft, new java.util.function.BiConsumer<MistyNetwork.Sent, Integer>() {
			@Override
			public void accept(final MistyNetwork.Sent result, final Integer wait) {
				ConversationsScreen.this.sent(result, wait);
			}
		});
	}

	private void sent(final MistyNetwork.Sent result, final int wait) {
		this.sending = false;
		this.setSendActive();
		switch (result) {
			case SENT:
				this.status = "";
				this.draft = "";
				if (this.box != null) {
					this.box.setText("");
				}
				this.scroll = 0;
				this.read();
				break;
			case REFUSED:
				this.status = I18n.format("misty.friends.refused");
				break;
			case TOO_FAST:
				this.status = I18n.format("misty.friends.tooFast", wait);
				break;
			default:
				this.status = I18n.format("misty.friends.failed");
				break;
		}
	}

	private void setSendActive() {
		if (this.send != null) {
			this.send.enabled = !this.sending;
		}
	}

	@Override
	public void updateScreen() {
		super.updateScreen();
		if (this.box != null) {
			this.box.updateCursorCounter();
		}
		this.ticks++;
		if (this.ticks % READ_TICKS == 0) {
			this.read();
		}
		// a friend came online, wrote, or was added: the list follows
		if (this.ticks % FRIENDS_TICKS == 0 && !MistyNetwork.friends().equals(this.shown)) {
			this.rebuild();
		}
	}

	@Override
	protected boolean scrolled(final int mouseX, final int mouseY, final int direction) {
		if (mouseX < this.chatX()) {
			int scrolled = Ui.clamp(this.listScroll - direction, 0, Math.max(0, this.shown.size() - this.listRows()));
			if (scrolled != this.listScroll) {
				this.listScroll = scrolled;
				this.rebuild();
			}
		} else {
			this.scroll = Math.max(0, this.scroll + direction * 2);
		}
		return true;
	}

	// Enter sends, as in the chat; the rest is written in the line
	@Override
	protected void keyTyped(final char typed, final int key) throws IOException {
		if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) {
			this.send();
			return;
		}
		if (key != Keyboard.KEY_ESCAPE && this.box != null && this.box.textboxKeyTyped(typed, key)) {
			this.draft = this.box.getText();
			return;
		}
		super.keyTyped(typed, key);
	}

	@Override
	protected void mouseClicked(final int mouseX, final int mouseY, final int button) throws IOException {
		super.mouseClicked(mouseX, mouseY, button);
		if (this.box != null) {
			this.box.mouseClicked(mouseX, mouseY, button);
			this.box.setFocused(true);
		}
	}

	@Override
	protected void drawUnder(final int mouseX, final int mouseY) {
		int fx = this.frameX();
		int fy = this.frameY();
		int fw = this.frameW();
		Ui.card(fx, fy, fw, this.frameH(), 0xF00B1120, 0x33FFFFFF);
		Ui.fill(fx + 1, fy + 1, fx + fw - 1, fy + HEADER, 0xFF111A30);
		Ui.fill(fx + 1, fy + HEADER, fx + fw - 1, fy + HEADER + 1, Ui.LINE);
		// between the friends and the conversation
		Ui.fill(this.chatX() - PAD / 2, fy + HEADER + PAD, this.chatX() - PAD / 2 + 1, fy + this.frameH() - PAD, Ui.LINE);
		if (this.box != null) {
			Ui.card(this.chatX(), this.inputY(), this.chatW() - SEND_W - 4, INPUT, Ui.GLASS, Ui.alpha(Ui.ACCENT, 0.4F));
		}
	}

	@Override
	protected void drawOver(final int mouseX, final int mouseY) {
		int fx = this.frameX();
		int fy = this.frameY();
		Ui.logo(fx + 8, fy + 4, 14);
		Ui.text(I18n.format("misty.chats.title"), fx + 26, fy + (HEADER - 8) / 2, Ui.TEXT);
		int x = this.chatX();
		int w = this.chatW();
		int top = fy + HEADER + PAD;

		if (this.shown.isEmpty()) {
			this.wrapped(I18n.format(MistyNetwork.signingIn() ? "misty.chats.connecting" : "misty.chats.noFriends"), fx + PAD, LIST_W, top + 4, Ui.DIM);
		}
		if (this.selected == null) {
			this.centered(I18n.format("misty.chats.pick"), x, w, fy + this.frameH() / 2, Ui.DIM);
			return;
		}
		if (this.box != null) {
			this.box.drawTextBox();
			if (this.box.getText().isEmpty()) {
				Ui.text(I18n.format("misty.friends.replyHint"), x + 5, this.inputY() + 5, Ui.DIM);
			}
		}
		// who it is with
		for (Chat.Friend friend : this.shown) {
			if (friend.uuid.equals(this.selected)) {
				Ui.text(friend.name, x, top, Ui.TEXT);
				Ui.text(I18n.format(friend.online ? "misty.chats.online" : "misty.chats.offline"), x + Ui.width(friend.name) + 6, top, friend.online ? 0xFF55FF55 : Ui.DIM);
				break;
			}
		}
		int bottom = this.inputY() - 14;
		int areaTop = top + LINE + 4;
		if (!this.loaded || this.unavailable && MistyNetwork.signingIn()) {
			// not signed in yet (just after the start, or the proof is waiting): it comes
			this.centered(I18n.format(MistyNetwork.signingIn() ? "misty.chats.connecting" : "misty.chats.loading"), x, w, (areaTop + bottom) / 2, Ui.DIM);
		} else if (this.unavailable) {
			this.centered(I18n.format("misty.chats.unavailable"), x, w, (areaTop + bottom) / 2, ERROR);
		} else if (this.messages.isEmpty()) {
			this.centered(I18n.format("misty.chats.empty"), x, w, (areaTop + bottom) / 2, Ui.DIM);
		} else {
			this.drawMessages(x, w, areaTop, bottom);
		}
		// sending, or what went wrong
		Ui.text(Ui.font().trimStringToWidth(this.status, w), x, this.inputY() - 11, this.sending ? Ui.DIM : ERROR);
	}

	/** The messages as bubbles, the newest at the bottom: yours on the right, theirs on the left. */
	private void drawMessages(final int x, final int w, final int top, final int bottom) {
		int bubbleW = w * 3 / 4;
		// "Seen" goes under the last of your messages the friend read, not once the friend answered
		long seenId = 0;
		for (Chat.Message message : this.messages) {
			boolean mine = message.from.equals(this.me);
			if (mine && message.id <= this.seen) {
				seenId = message.id;
			} else if (!mine && message.id > seenId) {
				seenId = 0;
			}
		}
		// each line: its text (null: the "Seen" under it) and whose it is
		List<String> texts = new ArrayList<String>();
		List<Boolean> mines = new ArrayList<Boolean>();
		for (Chat.Message message : this.messages) {
			boolean mine = message.from.equals(this.me);
			for (String part : lines(message.text, bubbleW - 8)) {
				texts.add(part);
				mines.add(mine);
			}
			if (mine && message.id == seenId) {
				texts.add(null);
				mines.add(true);
			}
		}
		int visible = Math.max(1, (bottom - top) / LINE);
		this.scroll = Math.min(this.scroll, Math.max(0, texts.size() - visible));
		int end = texts.size() - this.scroll;
		int start = Math.max(0, end - visible);
		int y = bottom - (end - start) * LINE;
		for (int i = start; i < end; i++) {
			String text = texts.get(i);
			if (text == null) {
				String seenText = I18n.format("misty.chats.seen");
				Ui.text(seenText, x + w - Ui.width(seenText), y, Ui.DIM);
				y += LINE;
				continue;
			}
			int textW = Ui.width(text);
			int left = mines.get(i) ? x + w - textW - 8 : x;
			Ui.fill(left, y - 1, left + textW + 8, y + LINE - 1, mines.get(i) ? MINE : THEIRS);
			Ui.text(text, left + 4, y, Ui.TEXT);
			y += LINE;
		}
	}

	/** {@code text} cut in lines of {@code width} at most. */
	@SuppressWarnings("unchecked")
	private static List<String> lines(final String text, final int width) {
		return (List<String>)(List<?>)Ui.font().listFormattedStringToWidth(text, width);
	}

	/** {@code text} wrapped to {@code w}, its first line at {@code y}. */
	private void wrapped(final String text, final int x, final int w, final int y, final int color) {
		int ly = y;
		for (String line : lines(text, w - 8)) {
			Ui.text(line, x + (w - Ui.width(line)) / 2, ly, color);
			ly += LINE;
		}
	}

	private void centered(final String text, final int x, final int w, final int y, final int color) {
		List<String> lines = lines(text, w - 8);
		int ly = y - lines.size() * LINE / 2;
		for (String line : lines) {
			Ui.text(line, x + (w - Ui.width(line)) / 2, ly, color);
			ly += LINE;
		}
	}
}
