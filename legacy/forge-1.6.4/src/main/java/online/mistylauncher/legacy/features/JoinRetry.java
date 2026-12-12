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

import online.mistylauncher.legacy.compat.Accounts;

/**
 * Joining a server first tells Mojang ("join"), and Mojang refuses (429) when the account joined
 * too often lately: as in the Fabric versions, the join is tried again a few times after short
 * waits (3 s, 6 s, 10 s: 19 s in all, under the 30 s a server gives to log in). It runs on the
 * game's own connecting thread (see NetClientHandlerMixin).
 */
public final class JoinRetry {
	private static final long[] WAITS_MS = {3_000, 6_000, 10_000};

	private JoinRetry() {
	}

	/** The game's join: "ok", an error for the game to show, or null (offline: the game's own way). */
	public static String join(final String serverId) {
		if (Accounts.token() == null) {
			return null;
		}
		for (int attempt = 0; ; attempt++) {
			int status = Accounts.joinStatus(serverId);
			if (status == 204 || status == 200) {
				return "ok";
			}
			if (status != 429 || attempt >= WAITS_MS.length) {
				return "Bad login (" + status + ")";
			}
			System.out.println("[Mistly Client] Mojang answered 429 to the server join, trying again in " + WAITS_MS[attempt] / 1000 + " s");
			try {
				Thread.sleep(WAITS_MS[attempt]);
			} catch (InterruptedException interrupted) {
				Thread.currentThread().interrupt();
				return "Bad login";
			}
		}
	}
}
