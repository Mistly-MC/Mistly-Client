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

package online.mistylauncher.client.pvp;

/** What you did since the game started, against the other players: kills, deaths, the kills since the last death, the best combo. */
public final class Session {
	private static int kills;
	private static int deaths;
	private static int streak;
	private static int combo;
	private static boolean alive = true;

	private Session() {
	}

	/** You killed a player. */
	public static void kill() {
		kills++;
		streak++;
	}

	/** A combo, as long as it is now: the longest is kept. */
	public static void combo(final int hits) {
		combo = Math.max(combo, hits);
	}

	/** Each tick in a world: the moment you die counts, not the time you stay dead. */
	public static void alive(final boolean now) {
		if (alive && !now) {
			deaths++;
			streak = 0;
		}
		alive = now;
	}

	public static int kills() {
		return kills;
	}

	public static int deaths() {
		return deaths;
	}

	public static int streak() {
		return streak;
	}

	public static int bestCombo() {
		return combo;
	}

	/** Kills for one death, "1.5"; without any death, the kills. */
	public static String ratio(final int kills, final int deaths) {
		int hundredths = Math.round(kills * 100.0F / Math.max(1, deaths));
		int rest = hundredths % 100;
		return hundredths / 100 + "." + (rest % 10 == 0 ? Integer.toString(rest / 10) : rest < 10 ? "0" + rest : Integer.toString(rest));
	}
}
