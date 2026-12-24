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

package online.mistylauncher.legacy.features;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * The cosmetics this account may wear, as the Misty site says (its rules: for everyone, early
 * players, given ones), and those the Misty team disabled. One it may not wear is not shown on you
 * (locked in the wardrobe); a disabled one is not in the wardrobe at all. Your choice is kept, so
 * it comes back when it is allowed again. Until the site has answered (offline account, site
 * unreachable) everything is allowed: the site still decides what the other players see.
 */
public final class Allowed {
	private static volatile Set<String> ids;
	private static volatile Set<String> disabled = Collections.emptySet();

	private Allowed() {
	}

	/** The lists the site gave (the cosmetics' ids). */
	public static void set(final Set<String> allowed, final Set<String> off) {
		ids = Collections.unmodifiableSet(new HashSet<String>(allowed));
		disabled = Collections.unmodifiableSet(new HashSet<String>(off));
	}

	/** Offered in the wardrobe: not disabled by the Misty team. */
	public static boolean offered(final String cosmetic) {
		return !disabled.contains(cosmetic);
	}

	public static boolean has(final String cosmetic) {
		Set<String> allowed = ids;
		// the team's and the partners' capes: only when the site says this account has them, never by default
		if (Outfit.TEAM_CAPE.equals(cosmetic) || Outfit.SHATTERED_CAPE.equals(cosmetic)) {
			return allowed != null && allowed.contains(cosmetic);
		}
		return Outfit.NONE.equals(cosmetic) || allowed == null || allowed.contains(cosmetic);
	}

	/** This cosmetic, or nothing when it may not be worn. */
	public static String filter(final String cosmetic) {
		return has(cosmetic) ? cosmetic : Outfit.NONE;
	}
}
