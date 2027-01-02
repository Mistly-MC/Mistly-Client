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

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.net.Chat;
import online.mistylauncher.client.net.MistyNetwork;
import online.mistylauncher.client.view.ChatView;
import online.mistylauncher.client.view.Spot;
import online.mistylauncher.client.world.Invitation;
import org.jspecify.annotations.Nullable;

/**
 * The conversations with your Mistly friends ({@link ChatView}): the friends on the left, what you say
 * with one of them on the right. They are the ones of the launcher and the site.
 */
public final class ConversationsScreen extends ViewScreen {
	private static final ChatView VIEW = new ChatView(MistyNetwork.MAX_MESSAGE);
	/** The open conversation is read again this often (ticks), the friends looked at again too. */
	private static final int READ_TICKS = 60;
	private static final int FRIENDS_TICKS = 40;
	/** While you write, the friend is told this often: the site forgets it after 6 seconds. */
	private static final long TELL_MS = 3000L;
	/** Messages kept in an open conversation. */
	private static final int KEEP = 200;
	private static final DateTimeFormatter HOUR = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT);
	private static final DateTimeFormatter DAY = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT);

	/** The friend whose conversation is open (uuid with dashes), null: none yet. */
	private @Nullable String selected;
	/** Their name. */
	private String name = "";
	private long lastId;
	/** The friend read your messages up to this one. */
	private long read;
	private boolean loading;
	private boolean loaded;
	private boolean unavailable;
	private int ticks;
	private boolean sending;
	/** How many conversations were opened: an answer asked for one before is not for this one. */
	private int opening;
	/** To read once more when the answer awaited is there: a message was sent since it was asked. */
	private boolean again;
	/** When the friend was last told that you write (milliseconds). */
	private long told;
	/** The keyboard goes to the box at the next frame, once the click is over. */
	private boolean toBox;
	private List<Chat.Friend> shown = List.of();
	private boolean signingIn;
	/** Your own uuid, as the messages name their author. */
	private final String me;

	/** {@code friend}: the conversation to open (uuid with dashes), null for the first friend. */
	public ConversationsScreen(final @Nullable String friend, final @Nullable Screen parent) {
		super(Component.translatable("misty.chats.title"), parent, VIEW);
		this.selected = friend;
		this.me = Chat.plain(String.valueOf(Minecraft.getInstance().getUser().getProfileId()));
		MistyNetwork.refreshFriends();
	}

	/** Opens the conversations over the screen shown now ({@code friend}: the one to open, or null). */
	public static void open(final @Nullable String friend) {
		Versions.setScreen(new ConversationsScreen(friend, Versions.screen()));
	}

	@Override
	protected void fill() {
		ChatView.Words words = new ChatView.Words();
		words.title = text("misty.chats.title");
		words.back = text("gui.back");
		words.online = text("misty.chats.online");
		words.offline = text("misty.chats.offline");
		words.seen = text("misty.chats.seen");
		words.typing = text("misty.chats.typing");
		words.hint = text("misty.friends.replyHint");
		words.send = text("misty.friends.send");
		VIEW.clear(words, this.me, this::onClose, this::send, this::changed);
		VIEW.wrote = this::wrote;
		// with nobody chosen, the list opens the first of them
		boolean chosen = this.selected != null;
		this.friends();
		if (chosen) {
			this.show(this.selected);
		}
		VIEW.enter();
	}

	@Override
	protected void init() {
		super.init();
		if (this.selected != null && this.spots.focused() == null) {
			// one can write at once
			this.spots.focus(this, VIEW.draft);
		}
	}

	@Override
	protected void draw(final Canvas canvas, final float time, final float mouseX, final float mouseY) {
		if (this.toBox) {
			this.toBox = false;
			this.spots.focus(this, VIEW.draft);
		}
		VIEW.draw(canvas, Heads::head, time, mouseX, mouseY);
	}

	private static String text(final String key) {
		return Component.translatable(key).getString();
	}

	/** The friends as they are now; the first of them when nobody was chosen. */
	private void friends() {
		this.shown = MistyNetwork.friends();
		this.signingIn = MistyNetwork.signingIn();
		List<ChatView.Friend> rows = new ArrayList<>();
		for (Chat.Friend friend : this.shown) {
			String uuid = friend.uuid();
			rows.add(new ChatView.Friend(uuid, friend.name(), friend.online(), friend.unread(), () -> this.pick(uuid)));
		}
		VIEW.friends(rows, text(this.signingIn ? "misty.chats.connecting" : "misty.chats.noFriends"));
		if (this.selected == null && !this.shown.isEmpty()) {
			this.show(this.shown.get(0).uuid());
		}
	}

	private void pick(final String uuid) {
		if (!uuid.equals(this.selected)) {
			this.show(uuid);
			this.toBox = true;
		}
	}

	/** Opens the conversation with {@code uuid}: read from its last messages. */
	private void show(final String uuid) {
		this.selected = uuid;
		this.opening++;
		this.told = 0;
		this.lastId = 0;
		this.read = 0;
		this.loaded = false;
		this.unavailable = false;
		String name = this.shown.stream().filter(friend -> friend.uuid().equals(uuid)).map(Chat.Friend::name).findFirst().orElse("");
		this.name = name;
		VIEW.open(uuid, Component.translatable("misty.profile.open", name).getString(), () -> Versions.setScreen(new ProfileScreen(uuid, name, this)));
		this.say();
		this.read();
	}

	/** What is said in place of the messages, while there are none. */
	private void say() {
		if (this.loaded && (VIEW.typing || !VIEW.messages.isEmpty())) {
			// an answer that did not come does not hide what was said
			VIEW.instead = null;
			return;
		}
		String why = !this.loaded || this.unavailable && MistyNetwork.signingIn() ? MistyNetwork.signingIn() ? "connecting" : "loading"
			: this.unavailable ? "unavailable" : "empty";
		VIEW.instead = text("misty.chats." + why);
	}

	/** The new messages of the open conversation (all of its last ones the first time). */
	private void read() {
		String uuid = this.selected;
		if (uuid == null || this.loading) {
			return;
		}
		int opening = this.opening;
		this.loading = true;
		this.again = false;
		MistyNetwork.messages(uuid, this.lastId, conversation -> {
			this.loading = false;
			if (VIEW.owner != this) {
				return;
			}
			if (opening != this.opening) {
				// another one was opened since, and waited for this answer
				this.read();
				return;
			}
			this.loaded = true;
			this.unavailable = conversation == null;
			VIEW.typing = conversation != null && conversation.typing();
			if (conversation != null) {
				this.add(uuid, conversation);
			}
			this.say();
			if (this.again) {
				this.read();
			}
		});
	}

	private void add(final String uuid, final Chat.Conversation conversation) {
		// read now: the friends list is read again, the unread mark and the red dot go
		if (MistyNetwork.friends().stream().anyMatch(f -> f.unread() && f.uuid().equals(uuid))) {
			MistyNetwork.refreshFriends();
		}
		this.read = Math.max(this.read, conversation.seen());
		List<ChatView.Message> messages = VIEW.messages;
		messages.removeIf(message -> conversation.deleted().contains(message.id));
		for (Chat.Message message : conversation.messages()) {
			if (message.id() > this.lastId) {
				messages.add(this.message(message));
				this.lastId = message.id();
			}
		}
		if (messages.size() > KEEP) {
			messages.subList(0, messages.size() - KEEP).clear();
		}
		// "Seen" goes under the last of your messages the friend read, even when newer ones of yours
		// are not read yet; not once the friend answered after it
		VIEW.seen = 0;
		for (ChatView.Message message : messages) {
			if (message.mine && message.id <= this.read) {
				VIEW.seen = message.id;
			} else if (!message.mine) {
				VIEW.seen = 0;
			}
		}
		VIEW.talked();
	}

	/** As the view shows it: one that invites to a friend's world has a button to join it. */
	private ChatView.Message message(final Chat.Message message) {
		boolean mine = message.from().equals(this.me);
		Invitation invitation = mine ? null : Invitation.in(message.text(), this.name);
		if (invitation == null) {
			return new ChatView.Message(message.id(), mine, message.text(), when(message.date()));
		}
		boolean here = invitation.here();
		Spot join = new Spot(text(here ? "misty.profile.here" : "misty.profile.join"), invitation::join);
		join.enabled = !here;
		return new ChatView.Message(message.id(), false, invitation.words(), when(message.date()), invitation.title(), join);
	}

	private static String when(final long seconds) {
		ZonedDateTime date = Instant.ofEpochSecond(seconds).atZone(ZoneId.systemDefault());
		return (date.toLocalDate().equals(LocalDate.now()) ? HOUR : DAY).withLocale(locale()).format(date);
	}

	/** You write: the friend sees it. */
	private void wrote() {
		long now = System.currentTimeMillis();
		if (this.selected != null && now - this.told >= TELL_MS) {
			this.told = now;
			MistyNetwork.tellTyping(this.selected);
		}
	}

	private void send() {
		String uuid = this.selected;
		if (uuid == null || this.sending || VIEW.draft.text.trim().isEmpty()) {
			return;
		}
		// the box is empty at once: what one writes next is another message
		String text = VIEW.take();
		this.spots.sync();
		this.told = 0;
		this.toBox = true;
		this.sending(true);
		this.status(text("misty.friends.sending"), false);
		MistyNetwork.sendMessage(uuid, text, (result, wait) -> {
			this.sending = false;
			if (result != MistyNetwork.Sent.SENT) {
				VIEW.giveBack(uuid, text);
			}
			if (VIEW.owner != this) {
				return;
			}
			this.spots.sync();
			this.sending(false);
			if (!uuid.equals(this.selected)) {
				return;
			}
			switch (result) {
				case SENT -> {
					this.status("", false);
					this.again = true;
					this.read();
				}
				case REFUSED -> this.status(text("misty.friends.refused"), true);
				case TOO_FAST -> this.status(Component.translatable("misty.friends.tooFast", wait).getString(), true);
				default -> this.status(text("misty.friends.failed"), true);
			}
		});
	}

	private void sending(final boolean sending) {
		this.sending = sending;
		VIEW.send.enabled = !sending;
	}

	private void status(final String text, final boolean failed) {
		VIEW.status = text;
		VIEW.failed = failed;
	}

	@Override
	public void tick() {
		super.tick();
		this.ticks++;
		if (this.ticks % READ_TICKS == 0) {
			this.read();
		}
		// a friend came online, wrote, or was added: the list follows
		if (this.ticks % FRIENDS_TICKS == 0 && (!MistyNetwork.friends().equals(this.shown) || this.signingIn != MistyNetwork.signingIn())) {
			this.friends();
			this.say();
		}
	}

	// Enter sends, as in the chat
	//? if >=1.21.9 {
	@Override
	public boolean keyPressed(final net.minecraft.client.input.KeyEvent event) {
		if (this.spots.writing() && (event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN || event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_NUMPADENTER)) {
			this.send();
			return true;
		}
		return super.keyPressed(event);
	}
	//?} else {
	/*@Override
	public boolean keyPressed(final int keyCode, final int scanCode, final int modifiers) {
		if (this.spots.writing() && (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER || keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER)) {
			this.send();
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}
	*///?}
}
