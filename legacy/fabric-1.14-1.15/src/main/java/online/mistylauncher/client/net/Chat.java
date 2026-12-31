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

package online.mistylauncher.client.net;

import java.util.List;

/** The Mistly conversations as the game shows them: the same as the launcher's Friends page. */
public final class Chat {
	private Chat() {
	}

	/** A Mistly friend: uuid with dashes, name, online (in game or in the launcher), unread message. */
	public record Friend(String uuid, String name, boolean online, boolean unread) {
	}

	/** One message: its id, its author's uuid (no dashes, lower case), text and date (seconds). */
	public record Message(long id, String from, String text, long date) {
	}

	/**
	 * Messages read from the site ({@code GET /messages/<uuid>}), the last message the friend has
	 * read ({@code seen}, 0 when unknown) the ids their authors deleted, and
	 * whether the friend is writing now ({@code typing}).
	 */
	public record Conversation(List<Message> messages, long seen, List<Long> deleted, boolean typing) {
	}

	/** A uuid as {@link Message#from} holds it: no dashes, lower case. */
	public static String plain(final String uuid) {
		return uuid.replace("-", "").toLowerCase(java.util.Locale.ROOT);
	}
}
