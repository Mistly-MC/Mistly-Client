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

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * The time left before an item can be used again. The game only tells which share of the wait is left, not how
 * long the wait is: how fast that share goes down says it, from the second tick on.
 */
public final class Cooling {
	private static final class Wait {
		private float first;
		private int since;
		private float share;
		private int at;
	}

	private final Map<Object, Wait> waits = new HashMap<>();

	/** The ticks left for {@code item}, whose {@code share} (1 to 0) is left at this {@code tick}; under 0: not known yet. */
	public float left(final Object item, final float share, final int tick) {
		Wait wait = this.waits.get(item);
		// used again, or in another world, whose ticks start again
		if (wait == null || share > wait.share || tick < wait.at) {
			wait = new Wait();
			wait.first = share;
			wait.since = tick;
			this.waits.put(item, wait);
		}
		wait.share = share;
		wait.at = tick;
		float gone = wait.first - share;
		return gone <= 0.0F ? -1.0F : share * (tick - wait.since) / gone;
	}

	/** Forgets what is not cooling any more. */
	public void clean(final int tick) {
		if (this.waits.isEmpty()) {
			return;
		}
		for (Iterator<Wait> all = this.waits.values().iterator(); all.hasNext();) {
			if (all.next().at != tick) {
				all.remove();
			}
		}
	}

	/** "0.4 s", "12 s"; "…" while it is not known. */
	public static String say(final float ticks) {
		if (ticks < 0.0F) {
			return "\u2026";
		}
		int tenths = (int)Math.ceil(ticks / 2.0F);
		return tenths >= 100 ? (tenths + 9) / 10 + " s" : tenths / 10 + "." + tenths % 10 + " s";
	}
}
