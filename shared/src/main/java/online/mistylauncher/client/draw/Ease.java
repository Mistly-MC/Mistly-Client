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

package online.mistylauncher.client.draw;

/** The movements of the interface. */
public final class Ease {
	/** The player turned the animations off: everything is at once where it goes, and nothing moves on its own. */
	public static boolean still;

	private Ease() {
	}

	/** Between 0 and 1. */
	public static float clamp(final float value) {
		return value <= 0.0F ? 0.0F : Math.min(value, 1.0F);
	}

	public static float clamp(final float value, final float min, final float max) {
		return Math.max(min, Math.min(max, value));
	}

	public static float mix(final float from, final float to, final float part) {
		return from + (to - from) * part;
	}

	/** Fast, then settling: from 0 to 1. */
	public static float out(final float time) {
		float left = still ? 0.0F : 1.0F - clamp(time);
		return 1.0F - left * left * left * left;
	}

	/** Slow at both ends: from 0 to 1. */
	public static float smooth(final float time) {
		float t = clamp(time);
		return t * t * (3.0F - 2.0F * t);
	}

	/** Goes a little past 1 and comes back to it. */
	public static float spring(final float time) {
		return still ? 1.0F : time <= 0.0F ? 0.0F : 1.0F - (float)(Math.exp(-7.5F * time) * (Math.cos(6.0F * time) + 0.5F * Math.sin(6.0F * time)));
	}

	/** The part of the way to do in {@code seconds} to follow something at this speed, whatever the frame rate. */
	public static float follow(final float seconds, final float speed) {
		return still ? 1.0F : 1.0F - (float)Math.exp(-seconds * speed);
	}

	/** The part of a movement of {@code lasts} seconds to do in {@code seconds}. */
	public static float step(final float seconds, final float lasts) {
		return still ? 1.0F : seconds / lasts;
	}

	/** A colour with this much of its opacity. */
	public static int fade(final int argb, final float alpha) {
		return Math.round((argb >>> 24) * clamp(alpha)) << 24 | argb & 0xFFFFFF;
	}

	/** Between two colours. */
	public static int blend(final int from, final int to, final float part) {
		if (part <= 0.0F) {
			return from;
		}
		if (part >= 1.0F) {
			return to;
		}
		int out = 0;
		for (int shift = 0; shift < 32; shift += 8) {
			int a = from >>> shift & 0xFF;
			int b = to >>> shift & 0xFF;
			out |= Math.round(a + (b - a) * part) << shift;
		}
		return out;
	}
}
