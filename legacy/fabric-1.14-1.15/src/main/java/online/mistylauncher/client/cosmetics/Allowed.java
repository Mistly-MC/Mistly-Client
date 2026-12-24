//  ███╗   ███╗██╗███████╗████████╗██╗     ██╗   ██╗
//  ████╗ ████║██║██╔════╝╚══██╔══╝██║     ╚██╗ ██╔╝
//  ██╔████╔██║██║███████╗   ██║   ██║      ╚████╔╝
//  ██║╚██╔╝██║██║╚════██║   ██║   ██║       ╚██╔╝
//  ██║ ╚═╝ ██║██║███████║   ██║   ███████╗   ██║
//  ╚═╝     ╚═╝╚══════╝   ╚═╝   ╚══════╝   ╚═╝
//
//  Mistly Client · https://mistly.cc
//  Code : https://github.com/Mistly-MC/Mistly-Client
//  Discord : https://discord.mistly.cc
//  Contact : hi@mistly.cc
//  Misty License 1.0 : free to use, modify and share, not to sell (LICENSE.txt)

package online.mistylauncher.client.cosmetics;

import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * The cosmetics this account may wear, as the Misty site says (its rules: for everyone, early
 * players, given ones), and those the Misty team disabled. One it may not wear is not shown on you
 * (locked in the wardrobe); a disabled one is not in the wardrobe at all. Your choice is kept, so
 * it comes back when it is allowed again. Until the site has answered (offline account, site
 * unreachable) everything is allowed: the site still decides what the other players see.
 */
public final class Allowed {
	private static volatile @Nullable Set<String> ids;
	private static volatile Set<String> disabled = Set.of();

	private Allowed() {
	}

	/** The lists the site gave (ids of {@link Cosmetic}). */
	public static void set(final Set<String> allowed, final Set<String> off) {
		ids = Set.copyOf(allowed);
		disabled = Set.copyOf(off);
	}

	/** The site gave the lists, and this cosmetic is not among those this account may wear. */
	public static boolean refused(final Cosmetic cosmetic) {
		Set<String> allowed = ids;
		return allowed != null && !allowed.contains(cosmetic.id());
	}

	/** Offered in the wardrobe: not disabled by the Misty team. */
	public static boolean offered(final Cosmetic cosmetic) {
		return !disabled.contains(cosmetic.id());
	}

	public static boolean has(final Cosmetic cosmetic) {
		Set<String> allowed = ids;
		// the team's and the partners' capes: only when the site says this account has them, never by default
		if (cosmetic == Cosmetic.TEAM_CAPE || cosmetic == Cosmetic.SHATTERED_CAPE) {
			return allowed != null && allowed.contains(cosmetic.id());
		}
		return cosmetic == Cosmetic.NONE || allowed == null || allowed.contains(cosmetic.id());
	}

	/** This outfit, without what may not be worn. */
	public static Outfit filter(final Outfit outfit) {
		return new Outfit(filter(outfit.back()), filter(outfit.hat()));
	}

	/** This cosmetic, or nothing when it may not be worn. */
	public static Cosmetic filter(final Cosmetic cosmetic) {
		return has(cosmetic) ? cosmetic : Cosmetic.NONE;
	}
}
