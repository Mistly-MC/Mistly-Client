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
import org.jspecify.annotations.Nullable;

/** The address of a hosted world, {@code <name>.play.mistly.cc}: Mistly Client knows it by itself, no DNS is asked. */
public final class WorldAddress {
	public static final String SUFFIX = ".play.mistly.cc";

	private WorldAddress() {
	}

	/** The player whose world this address is; null: another server ({@code play.mistly.cc} itself is one). */
	public static @Nullable String host(final String address) {
		String text = address.trim();
		if (text.endsWith(".")) {
			text = text.substring(0, text.length() - 1);
		}
		if (!text.toLowerCase(Locale.ROOT).endsWith(SUFFIX)) {
			return null;
		}
		String name = text.substring(0, text.length() - SUFFIX.length());
		return name.matches("[A-Za-z0-9_]{3,16}") ? name : null;
	}

	public static String of(final String name) {
		return name.toLowerCase(Locale.ROOT) + SUFFIX;
	}
}
