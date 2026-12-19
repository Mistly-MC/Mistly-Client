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

package online.mistylauncher.client.social;

import java.util.Collection;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.net.MistyPlayers;
import org.jspecify.annotations.Nullable;

/** The Misty cloud shown in front of the Misty players' names (player list and chat). */
public final class Badge {
	/** The font of the cloud (made once: a name tag is checked for it each frame). */
	private static final net.minecraft.resources.Identifier ICONS = MistyClient.id("icons");
	/** The cloud is a glyph of the font {@code misty:icons}: it flows with the text everywhere. */
	private static final Component ICON = Component.literal("")
		//? if >=1.21.9 {
		.withStyle(Style.EMPTY.withFont(new net.minecraft.network.chat.FontDescription.Resource(MistyClient.id("icons"))).withColor(net.minecraft.ChatFormatting.WHITE));
		//?} else {
		/*.withStyle(Style.EMPTY.withFont(MistyClient.id("icons")).withColor(net.minecraft.ChatFormatting.WHITE));
		*///?}
	/** A chat line is "name, then one of these, then the message" on about every server. */
	private static final String SEPARATORS = ":>»→›";
	/** The name must start within this many characters (ranks and prefixes come before it). */
	private static final int NAME_WITHIN = 48;

	/** Sender of the signed chat message being shown (set by the chat listener mixin). */
	private static @Nullable UUID sender;

	private Badge() {
	}

	public static Component prefix(final Component text) {
		return Component.empty().append(ICON).append(" ").append(text);
	}

	/** Whether this style draws with the font of the cloud. */
	private static boolean icons(final Style style) {
		//? if >=1.21.9 {
		return style.getFont() instanceof net.minecraft.network.chat.FontDescription.Resource font && font.id().equals(ICONS);
		//?} else {
		/*return ICONS.equals(style.getFont());
		*///?}
	}

	/**
	 * The text of a server or a player without its own glyphs of {@code misty:icons}: a server could
	 * send that font to draw a fake cloud in front of a name that is not a Mistly player's. Only text
	 * that uses it is rebuilt (flattened, each piece with its style, clicks and hovers kept).
	 */
	public static Component strip(final Component text) {
		if (text == null || parts(text, (style, part) -> icons(style) ? java.util.Optional.of(Boolean.TRUE) : java.util.Optional.<Boolean>empty()).isEmpty()) {
			return text;
		}
		net.minecraft.network.chat.MutableComponent out = Component.empty();
		parts(text, (style, part) -> {
			if (!part.isEmpty() && !icons(style)) {
				out.append(Component.literal(part).withStyle(style));
			}
			return java.util.Optional.<Boolean>empty();
		});
		return out;
	}

	/** Each piece of the text with its whole style, until {@code visitor} gives a result. */
	private static <T> java.util.Optional<T> parts(final Component text, final net.minecraft.network.chat.FormattedText.StyledContentConsumer<T> visitor) {
		//? if >=26.4 {
		/*return text.visitUnbounded(visitor, Style.EMPTY);
		*///?} else {
		return text.visit(visitor, Style.EMPTY);
		//?}
	}

	/** Name of the player list. */
	public static Component playerList(final PlayerInfo info, final Component name) {
		Component clean = strip(name);
		return MistyPlayers.isMisty(Versions.id(info.getProfile())) ? prefix(clean) : clean;
	}

	public static void sender(final @Nullable UUID id) {
		sender = id;
	}

	/** A chat line about to be added to the chat. */
	public static Component chat(final Component line) {
		Component message = strip(line);
		if (sender != null) {
			return MistyPlayers.isMisty(sender) ? prefix(message) : message;
		}
		return speakerIsMisty(message.getString()) ? prefix(message) : message;
	}

	/**
	 * Most servers format the chat themselves and send it as a plain system message: the
	 * speaker is then the first player of the list whose name stands before a separator.
	 */
	private static boolean speakerIsMisty(final String line) {
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		if (connection == null) {
			return false;
		}
		Collection<PlayerInfo> players = connection.getOnlinePlayers();
		int first = Integer.MAX_VALUE;
		boolean misty = false;
		for (PlayerInfo info : players) {
			int at = nameBeforeSeparator(line, Versions.name(info.getProfile()));
			if (at >= 0 && at < first) {
				first = at;
				misty = MistyPlayers.isMisty(Versions.id(info.getProfile()));
			}
		}
		return misty;
	}

	/** Position of {@code name} as a whole word followed by a separator, or -1. */
	private static int nameBeforeSeparator(final String line, final String name) {
		if (name.isEmpty()) {
			return -1;
		}
		int at = line.indexOf(name);
		if (at < 0 || at > NAME_WITHIN) {
			return -1;
		}
		int end = at + name.length();
		if (at > 0 && isNameChar(line.charAt(at - 1)) || end < line.length() && isNameChar(line.charAt(end))) {
			return -1;
		}
		for (int i = end; i < line.length() && i < end + 6; i++) {
			if (SEPARATORS.indexOf(line.charAt(i)) >= 0) {
				return at;
			}
		}
		return -1;
	}

	private static boolean isNameChar(final char c) {
		return Character.isLetterOrDigit(c) || c == '_';
	}
}
