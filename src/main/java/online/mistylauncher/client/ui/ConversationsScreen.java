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

package online.mistylauncher.client.ui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.net.Chat;
import online.mistylauncher.client.net.MistyNetwork;
import org.jspecify.annotations.Nullable;

/**
 * The Mistly conversations in game, as Essential has them: your Mistly friends on the left (online,
 * unread), the conversation with the one picked on the right, and a line to write. They are the
 * launcher's conversations (its Friends page): the same messages, read and sent through the Mistly
 * network. Opened from the pause menu or with the conversations key (R).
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
	/** The conversation is read again this often (3 seconds), the friends list a little less. */
	private static final int READ_TICKS = 60;
	private static final int FRIENDS_TICKS = 40;
	/** The most messages kept on screen. */
	private static final int KEEP = 200;
	private static final int MINE = 0xFF2F5FB8;
	private static final int THEIRS = 0xFF1C2742;
	private static final int ONLINE = 0x55FF55;
	private static final int OFFLINE = 0x6F7C99;
	private static final int ERROR = 0xFFFF7A8A;

	/** The friend whose conversation is open (uuid with dashes), null: none yet. */
	private @Nullable String selected;
	private final List<Chat.Message> messages = new ArrayList<>();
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
	private Component status = Component.empty();
	private List<Chat.Friend> shown = List.of();
	private @Nullable EditBox box;
	private @Nullable MistyButton send;
	/** Your own uuid, as the messages name their author. */
	private final String me;

	/** {@code friend}: the conversation to open (uuid with dashes), null for the first friend. */
	public ConversationsScreen(final @Nullable String friend, final @Nullable Screen parent) {
		super(Component.translatable("misty.chats.title"), parent);
		this.selected = friend;
		this.me = Chat.plain(String.valueOf(Minecraft.getInstance().getUser().getProfileId()));
		MistyNetwork.refreshFriends();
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
	protected void init() {
		this.shown = MistyNetwork.friends();
		if (this.selected == null && !this.shown.isEmpty()) {
			this.openConversation(this.shown.get(0).uuid());
		}
		this.listScroll = Mth.clamp(this.listScroll, 0, Math.max(0, this.shown.size() - this.listRows()));
		int x = this.frameX() + PAD;
		int y = this.frameY() + HEADER + PAD;
		for (int i = 0; i < this.listRows() && this.listScroll + i < this.shown.size(); i++) {
			Chat.Friend friend = this.shown.get(this.listScroll + i);
			String uuid = friend.uuid();
			// the head opens the friend's profile, the name their conversation
			Heads.Button head = new Heads.Button(x, y + i * (ROW + ROW_GAP), ROW, uuid, friend.name(),
				() -> online.mistylauncher.client.compat.Versions.setScreen(new ProfileScreen(uuid, friend.name(), this)));
			online.mistylauncher.client.compat.Versions.tooltip(head, Component.translatable("misty.profile.open", friend.name()));
			this.addRenderableWidget(head);
			this.addRenderableWidget(new MistyButton(x + ROW + 2, y + i * (ROW + ROW_GAP), LIST_W - ROW - 2, ROW, label(friend), () -> this.pick(uuid))
				.alignLeft().selectedWhen(() -> uuid.equals(this.selected)));
		}
		this.box = null;
		this.send = null;
		if (this.selected != null) {
			int sendW = 64;
			EditBox input = new EditBox(this.font, this.chatX(), this.inputY(), this.chatW() - sendW - 4, INPUT, Component.translatable("misty.friends.replyHint"));
			input.setMaxLength(MistyNetwork.MAX_MESSAGE);
			input.setValue(this.draft);
			input.setResponder(value -> this.draft = value);
			//? if >=1.19.4 {
			input.setHint(Component.translatable("misty.friends.replyHint"));
			//?}
			this.addRenderableWidget(input);
			this.setInitialFocus(input);
			this.box = input;
			this.send = this.addRenderableWidget(new MistyButton(this.chatX() + this.chatW() - sendW, this.inputY(), sendW, INPUT,
				Component.translatable("misty.friends.send"), this::send).primary());
			this.send.active = !this.sending;
		}
	}

	/** "● Name", the dot green when online; an envelope before an unread conversation. */
	private static Component label(final Chat.Friend friend) {
		Component name = Component.literal(friend.name());
		return Component.literal(friend.unread() ? "✉ " : "● ").withColor(friend.unread() ? 0xFFD36B : friend.online() ? ONLINE : OFFLINE)
			.append(name);
	}

	private void pick(final String uuid) {
		if (!uuid.equals(this.selected)) {
			this.openConversation(uuid);
			this.rebuildWidgets();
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
		this.status = Component.empty();
		this.read();
	}

	/** The new messages of the open conversation (all of its last ones the first time). */
	private void read() {
		String uuid = this.selected;
		if (uuid == null || this.loading) {
			return;
		}
		this.loading = true;
		MistyNetwork.messages(uuid, this.lastId, conversation -> {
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
			if (MistyNetwork.friends().stream().anyMatch(f -> f.unread() && f.uuid().equals(uuid))) {
				MistyNetwork.refreshFriends();
			}
			this.seen = Math.max(this.seen, conversation.seen());
			this.messages.removeIf(m -> conversation.deleted().contains(m.id()));
			for (Chat.Message message : conversation.messages()) {
				if (message.id() > this.lastId) {
					this.messages.add(message);
					this.lastId = message.id();
				}
			}
			if (this.messages.size() > KEEP) {
				this.messages.subList(0, this.messages.size() - KEEP).clear();
			}
		});
	}

	private void send() {
		String uuid = this.selected;
		if (uuid == null || this.sending || this.draft.strip().isEmpty()) {
			return;
		}
		this.sending = true;
		this.status = Component.translatable("misty.friends.sending");
		this.setSendActive();
		MistyNetwork.sendMessage(uuid, this.draft, (result, wait) -> {
			this.sending = false;
			this.setSendActive();
			switch (result) {
				case SENT -> {
					this.status = Component.empty();
					this.draft = "";
					if (this.box != null) {
						this.box.setValue("");
					}
					this.scroll = 0;
					this.read();
				}
				case REFUSED -> this.status = Component.translatable("misty.friends.refused");
				case TOO_FAST -> this.status = Component.translatable("misty.friends.tooFast", wait);
				default -> this.status = Component.translatable("misty.friends.failed");
			}
		});
	}

	private void setSendActive() {
		if (this.send != null) {
			this.send.active = !this.sending;
		}
	}

	@Override
	public void tick() {
		super.tick();
		this.ticks++;
		if (this.ticks % READ_TICKS == 0) {
			this.read();
		}
		// a friend came online, wrote, or was added: the list follows
		if (this.ticks % FRIENDS_TICKS == 0) {
			List<Chat.Friend> friends = MistyNetwork.friends();
			if (!friends.equals(this.shown)) {
				this.rebuildWidgets();
			}
		}
	}

	@Override
	public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollX, final double scrollY) {
		if (scrollY == 0) {
			return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
		}
		int step = (int)Math.signum(scrollY);
		if (mouseX < this.chatX()) {
			int scrolled = Mth.clamp(this.listScroll - step, 0, Math.max(0, this.shown.size() - this.listRows()));
			if (scrolled != this.listScroll) {
				this.listScroll = scrolled;
				this.rebuildWidgets();
			}
		} else {
			this.scroll = Math.max(0, this.scroll + step * 2);
		}
		return true;
	}

	// Enter sends, as in the chat
	//? if >=1.21.9 {
	@Override
	public boolean keyPressed(final net.minecraft.client.input.KeyEvent event) {
		if (event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN || event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_NUMPADENTER) {
			this.send();
			return true;
		}
		return super.keyPressed(event);
	}
	//?} else {
	/*@Override
	public boolean keyPressed(final int keyCode, final int scanCode, final int modifiers) {
		if (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER || keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER) {
			this.send();
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}
	*///?}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		int fx = this.frameX();
		int fy = this.frameY();
		int fw = this.frameW();
		Ui.card(graphics, fx, fy, fw, this.frameH(), 0xF00B1120, 0x33FFFFFF);
		graphics.fill(fx + 1, fy + 1, fx + fw - 1, fy + HEADER, 0xFF111A30);
		graphics.fill(fx + 1, fy + HEADER, fx + fw - 1, fy + HEADER + 1, Ui.LINE);
		// between the friends and the conversation
		graphics.fill(this.chatX() - PAD / 2, fy + HEADER + PAD, this.chatX() - PAD / 2 + 1, fy + this.frameH() - PAD, Ui.LINE);
	}

	/** A line of a message, as drawn: its text (null: the "Seen" under it) and whose it is. */
	private record Line(@org.jspecify.annotations.Nullable FormattedCharSequence text, boolean mine) {
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		int fx = this.frameX();
		int fy = this.frameY();
		Ui.logo(graphics, fx + 8, fy + 4, 14);
		graphics.text(this.font, this.title, fx + 26, fy + (HEADER - 8) / 2, Ui.TEXT, false);
		int x = this.chatX();
		int w = this.chatW();
		int top = fy + HEADER + PAD;

		if (this.shown.isEmpty()) {
			// under the header, from the top of the list: centred on one line, the wrapped text
			// went up over the title
			Component empty = Component.translatable(MistyNetwork.signingIn() ? "misty.chats.connecting" : "misty.chats.noFriends");
			this.wrapped(graphics, empty, fx + PAD, LIST_W, top + 4, Ui.DIM);
		}
		if (this.selected == null) {
			this.centered(graphics, Component.translatable("misty.chats.pick"), x, w, fy + this.frameH() / 2, Ui.DIM);
			return;
		}
		// who it is with
		Chat.Friend friend = this.shown.stream().filter(f -> f.uuid().equals(this.selected)).findFirst().orElse(null);
		if (friend != null) {
			graphics.text(this.font, Component.literal(friend.name()), x, top, Ui.TEXT, false);
			Component state = Component.translatable(friend.online() ? "misty.chats.online" : "misty.chats.offline");
			graphics.text(this.font, state, x + this.font.width(friend.name()) + 6, top, friend.online() ? 0xFF55FF55 : Ui.DIM, false);
		}
		int bottom = this.inputY() - 14;
		int areaTop = top + LINE + 4;

		if (!this.loaded || this.unavailable && MistyNetwork.signingIn()) {
			// not signed in yet (just after the start, or the proof is waiting): it comes
			Component waiting = Component.translatable(MistyNetwork.signingIn() ? "misty.chats.connecting" : "misty.chats.loading");
			this.centered(graphics, waiting, x, w, (areaTop + bottom) / 2, Ui.DIM);
		} else if (this.unavailable) {
			this.centered(graphics, Component.translatable("misty.chats.unavailable"), x, w, (areaTop + bottom) / 2, ERROR);
		} else if (this.messages.isEmpty()) {
			this.centered(graphics, Component.translatable("misty.chats.empty"), x, w, (areaTop + bottom) / 2, Ui.DIM);
		} else {
			this.drawMessages(graphics, x, w, areaTop, bottom);
		}
		// sending, or what went wrong
		graphics.text(this.font, this.status, x, this.inputY() - 11, this.sending ? Ui.DIM : ERROR, false);
	}

	/** The messages as bubbles, the newest at the bottom: yours on the right, theirs on the left. */
	private void drawMessages(final GuiGraphicsExtractor graphics, final int x, final int w, final int top, final int bottom) {
		int bubbleW = w * 3 / 4;
		// "Seen" goes under the last of your messages the friend read, even when newer ones of yours
		// are not read yet; not once the friend answered after it
		long seenId = 0;
		for (Chat.Message message : this.messages) {
			boolean mine = message.from().equals(this.me);
			if (mine && message.id() <= this.seen) {
				seenId = message.id();
			} else if (!mine && message.id() > seenId) {
				seenId = 0;
			}
		}
		List<Line> lines = new ArrayList<>();
		for (Chat.Message message : this.messages) {
			boolean mine = message.from().equals(this.me);
			for (FormattedCharSequence part : this.font.split(Component.literal(message.text()), bubbleW - 8)) {
				lines.add(new Line(part, mine));
			}
			if (mine && message.id() == seenId) {
				lines.add(new Line(null, true));
			}
		}
		int visible = Math.max(1, (bottom - top) / LINE);
		this.scroll = Math.min(this.scroll, Math.max(0, lines.size() - visible));
		int end = lines.size() - this.scroll;
		int start = Math.max(0, end - visible);
		int y = bottom - (end - start) * LINE;
		for (int i = start; i < end; i++) {
			Line line = lines.get(i);
			if (line.text() == null) {
				Component seenText = Component.translatable("misty.chats.seen");
				graphics.text(this.font, seenText, x + w - this.font.width(seenText), y, Ui.DIM, false);
				y += LINE;
				continue;
			}
			int textW = this.font.width(line.text());
			int left = line.mine() ? x + w - textW - 8 : x;
			graphics.fill(left, y - 1, left + textW + 8, y + LINE - 1, line.mine() ? MINE : THEIRS);
			graphics.text(this.font, line.text(), left + 4, y, Ui.TEXT, false);
			y += LINE;
		}
	}

	/** {@code text} wrapped to {@code w}, its first line at {@code y}. */
	private void wrapped(final GuiGraphicsExtractor graphics, final Component text, final int x, final int w, final int y, final int color) {
		int ly = y;
		for (FormattedCharSequence line : this.font.split(text, w - 8)) {
			graphics.text(this.font, line, x + (w - this.font.width(line)) / 2, ly, color, false);
			ly += LINE;
		}
	}

	private void centered(final GuiGraphicsExtractor graphics, final Component text, final int x, final int w, final int y, final int color) {
		List<FormattedCharSequence> lines = this.font.split(text, w - 8);
		int ly = y - lines.size() * LINE / 2;
		for (FormattedCharSequence line : lines) {
			graphics.text(this.font, line, x + (w - this.font.width(line)) / 2, ly, color, false);
			ly += LINE;
		}
	}

	/** Opens the conversations over the screen shown now ({@code friend}: the one to open, or null). */
	public static void open(final @Nullable String friend) {
		Versions.setScreen(new ConversationsScreen(friend, Versions.screen()));
	}
}
