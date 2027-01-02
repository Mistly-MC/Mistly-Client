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

package online.mistylauncher.client.world;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.features.ServerJoin;
import org.jspecify.annotations.Nullable;

/**
 * A message of a friend with the address of a hosted world in it: the conversation and the
 * notification have a button that joins it. Only these addresses, never another server: they go
 * through Mistly, which lets in who the host wants.
 *
 * @param address the world's, {@code <name>.play.mistly.cc}
 * @param host the player whose world it is
 * @param words what the friend wrote around the address
 */
public record Invitation(String address, String host, String words) {
	private static final Pattern ADDRESS = Pattern.compile("(?<![A-Za-z0-9_.-])([A-Za-z0-9_]{3,16})" + Pattern.quote(WorldAddress.SUFFIX) + "(?![A-Za-z0-9_-]|\\.[A-Za-z0-9])", Pattern.CASE_INSENSITIVE);
	/** The hosted worlds start with 1.20: before, the message stays as it is written. */
	//? if >=1.20 {
	private static final boolean POSSIBLE = true;
	//?} else {
	/*private static final boolean POSSIBLE = false;
	*///?}
	/** Where to go at the end of the tick: the world one is in is not left in the middle of it. */
	private static @Nullable String going;

	/** The one in this message of {@code friend}; null: it has none. */
	public static @Nullable Invitation in(final String text, final String friend) {
		Matcher found = ADDRESS.matcher(text);
		if (!POSSIBLE || !found.find()) {
			return null;
		}
		// the name as the friend writes it, the address has no capitals
		String host = found.group(1).equalsIgnoreCase(friend) ? friend : found.group(1);
		String words = (text.substring(0, found.start()).replaceAll("[\\s:]+$", "") + " " + text.substring(found.end())).trim();
		return new Invitation(found.group().toLowerCase(Locale.ROOT), host, words.isEmpty() ? found.group() : words);
	}

	/** Whose world it is, "Steve's world". */
	public String title() {
		return Component.translatable("misty.world.of", this.host).getString();
	}

	public boolean here() {
		return ServerJoin.here(this.address);
	}

	/** Leaves the world one is in, if any, and joins this one; nothing while the game already connects somewhere. */
	public void join() {
		if (!this.here()) {
			going = this.address;
		}
	}

	/** At the end of a tick of the game. */
	public static void tick(final Minecraft minecraft) {
		String address = going;
		going = null;
		if (address != null && !(Versions.screen() instanceof ConnectScreen) && (minecraft.level == null || minecraft.player != null)) {
			ServerJoin.join(address);
		}
	}
}
