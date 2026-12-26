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

package online.mistylauncher.legacy.ui;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import online.mistylauncher.client.view.GridView;
import online.mistylauncher.legacy.achievements.Achievements;
import online.mistylauncher.legacy.achievements.Catalog;
import online.mistylauncher.legacy.achievements.Game;
import online.mistylauncher.legacy.net.MistyNetwork;

/** The last tab of the grid: the game's advancements and its old achievements, got in every version. */
final class AchievementsTab {
	private AchievementsTab() {
	}

	private static String text(final String key, final Object... with) {
		return Tiles.text(key, with);
	}

	/** The families: the game's tabs of advancements, then the achievements it had before 1.12. */
	static List<GridView.Feats> make() {
		Map<String, List<Achievements.Got>> mine = Achievements.mine();
		int[] all = new int[2];
		int[] got = new int[2];
		for (Catalog.Entry entry : Catalog.all()) {
			int old = entry.achievement() ? 1 : 0;
			all[old]++;
			if (mine.containsKey(entry.id)) {
				got[old]++;
			}
		}
		DateTimeFormatter date = DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT).withZone(ZoneId.systemDefault());
		List<GridView.Feats> families = new ArrayList<>();
		String count = text("misty.achievements.count", got[0], all[0]);
		for (String tab : Catalog.TABS) {
			families.add(new GridView.Feats(family(tab), count, (float)got[0] / Math.max(1, all[0]), feats(tab, mine, date)));
		}
		families.add(new GridView.Feats(text("misty.achievements.mode.achievements"), text("misty.achievements.countOld", got[1], all[1]), (float)got[1] / Math.max(1, all[1]),
			feats(Catalog.ACHIEVEMENTS, mine, date)));
		return families;
	}

	/** The name of a tab of advancements: its first one's. */
	private static String family(final String tab) {
		Catalog.Entry root = Catalog.find(tab + "/root");
		return root == null ? tab : root.title();
	}

	private static List<GridView.Feat> feats(final String tab, final Map<String, List<Achievements.Got>> mine, final DateTimeFormatter date) {
		List<GridView.Feat> feats = new ArrayList<>();
		for (Catalog.Entry entry : Catalog.tab(tab)) {
			List<Achievements.Got> where = mine.get(entry.id);
			feats.add(feat(entry, where == null ? Collections.<Achievements.Got>emptyList() : where, date));
		}
		return feats;
	}

	/** One of them: where it was got, or why it cannot be here; in full under the mouse. */
	private static GridView.Feat feat(final Catalog.Entry entry, final List<Achievements.Got> where, final DateTimeFormatter date) {
		boolean got = !where.isEmpty();
		boolean secret = entry.hidden && !got;
		String title = secret ? text("misty.achievements.secret") : entry.title();
		String about = secret ? text("misty.achievements.secret.text") : entry.description();
		String state = null;
		StringBuilder more = new StringBuilder(title).append('\n').append(about);
		if (got) {
			List<String> versions = new ArrayList<>();
			for (Achievements.Got one : where) {
				versions.add(one.version);
				more.append('\n').append(text("misty.achievements.gotIn", one.version, date.format(Instant.ofEpochSecond(one.date)), place(one.place)));
			}
			state = text("misty.achievements.got", String.join(", ", versions));
		} else if (entry.gone()) {
			state = text("misty.achievements.until", entry.until);
			more.append('\n').append(text("misty.achievements.notHereOld", entry.until));
		} else if (!entry.here()) {
			state = text("misty.achievements.since", entry.since);
			more.append('\n').append(text("misty.achievements.notHere", entry.since));
		} else {
			more.append('\n').append(text("misty.achievements.notYet"));
		}
		return new GridView.Feat(title, about, state, got, entry.challenge(), more.toString());
	}

	/** "solo:My world" → "Solo (My world)"; a server's address as it is. */
	private static String place(final String place) {
		if (place.equals("solo")) {
			return text("misty.achievements.soloPlain");
		}
		return place.startsWith("solo:") ? text("misty.achievements.solo", place.substring(5)) : place;
	}

	/** Whether the player's Mistly account has them. */
	static String kept() {
		String self = Game.account();
		int waiting = self == null ? 0 : Achievements.waiting(self);
		if (waiting > 0) {
			return text("misty.achievements.waiting", waiting);
		}
		if (Achievements.synced()) {
			return text("misty.achievements.synced");
		}
		return text(MistyNetwork.signedIn() || MistyNetwork.signingIn() ? "misty.achievements.syncing" : "misty.achievements.offline");
	}
}
