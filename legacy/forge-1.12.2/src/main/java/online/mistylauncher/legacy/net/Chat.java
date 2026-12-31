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

package online.mistylauncher.legacy.net;

import java.util.List;
import java.util.Locale;

/** The Mistly conversations as the game shows them: the same as the launcher's Friends page. */
public final class Chat {
	private Chat() {
	}

	/** A Mistly friend: uuid with dashes, name, online (in game or in the launcher), unread message. */
	public static final class Friend {
		public final String uuid;
		public final String name;
		public final boolean online;
		public final boolean unread;

		public Friend(final String uuid, final String name, final boolean online, final boolean unread) {
			this.uuid = uuid;
			this.name = name;
			this.online = online;
			this.unread = unread;
		}

		@Override
		public boolean equals(final Object other) {
			if (!(other instanceof Friend)) {
				return false;
			}
			Friend friend = (Friend)other;
			return this.uuid.equals(friend.uuid) && this.name.equals(friend.name) && this.online == friend.online && this.unread == friend.unread;
		}

		@Override
		public int hashCode() {
			return this.uuid.hashCode() * 31 + (this.online ? 2 : 0) + (this.unread ? 1 : 0);
		}
	}

	/** One message: its id, its author's uuid (no dashes, lower case), text and date (seconds). */
	public static final class Message {
		public final long id;
		public final String from;
		public final String text;
		public final long date;

		public Message(final long id, final String from, final String text, final long date) {
			this.id = id;
			this.from = from;
			this.text = text;
			this.date = date;
		}
	}

	/**
	 * Messages read from the site ({@code GET /messages/<uuid>}), the last message the friend has
	 * read ({@code seen}, 0 when unknown) the ids their authors deleted, and
	 * whether the friend is writing now ({@code typing}).
	 */
	public static final class Conversation {
		public final List<Message> messages;
		public final long seen;
		public final List<Long> deleted;
		public final boolean typing;

		public Conversation(final List<Message> messages, final long seen, final List<Long> deleted, final boolean typing) {
			this.messages = messages;
			this.seen = seen;
			this.deleted = deleted;
			this.typing = typing;
		}
	}

	/**
	 * The last message a Mistly friend wrote to you, as its notification showed it: the one the
	 * conversations key opens. {@code uuid} is the friend's (with dashes), {@code text} cleaned and cut.
	 */
	public static final class Last {
		public final String uuid;
		public final String name;
		public final String text;

		public Last(final String uuid, final String name, final String text) {
			this.uuid = uuid;
			this.name = name;
			this.text = text;
		}
	}

	/** A uuid as {@link Message#from} holds it: no dashes, lower case. */
	public static String plain(final String uuid) {
		return uuid.replace("-", "").toLowerCase(Locale.ROOT);
	}
}
