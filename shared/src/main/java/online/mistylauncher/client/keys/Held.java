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

package online.mistylauncher.client.keys;

/** A key pressed once to hold it, once more to let it go: sprint and sneak, for the players who do not want to keep a finger on them. */
public final class Held {
	/** The key it holds; null: it holds none, and the key is the game's own. */
	private Object key;
	private boolean on;
	private boolean wasDown;

	/**
	 * Each tick, in game or not. {@code key}: the key to hold, null to leave it alone. {@code pressed}: it was pressed since
	 * the last tick, {@code down}: a finger is on it (one that stays there repeats its presses, on some versions).
	 */
	public void tick(final Object key, final boolean pressed, final boolean down) {
		if (this.key != key) {
			// what was pressed before counts for nothing
			this.key = key;
			this.on = false;
		} else if (key != null && pressed && !this.wasDown) {
			this.on = !this.on;
		}
		this.wasDown = down;
	}

	public boolean holds(final Object key) {
		return key != null && this.key == key;
	}

	public boolean on() {
		return this.on;
	}
}
