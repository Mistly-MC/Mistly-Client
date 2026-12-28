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

package online.mistylauncher.client.view;

import java.util.function.BooleanSupplier;

/**
 * A place of a view that answers the mouse and the keyboard. The view draws it and says where it is
 * (in units, at each frame); the screen of the game puts an invisible button there, so that Tab, the
 * narrator and the click sound work as anywhere else in the game.
 */
public class Spot {
	/** What it is, for the narrator. */
	public String label;
	/** Its name in the game, when the label is another: the narrator says it, and other mods find it by it; null: the label. */
	public String said;
	/** A longer explanation, shown when the mouse stays on it this long, in seconds; null: none. */
	public String tip;
	public float tipAfter = 0.35F;
	/** What a click does; null: it only has an explanation. */
	public Runnable action;
	/** Whether it is on, for a switch; null: it is not one. */
	public BooleanSupplier on;
	public float x;
	public float y;
	public float w;
	public float h;
	/** On screen now: a place that is not cannot be clicked. */
	public boolean shown = true;
	public boolean enabled = true;
	/** The keyboard is on it (the screen says it). */
	public boolean focused;
	/** The mouse or the keyboard is on it (the view says it). */
	public boolean over;
	/** 0 to 1, follows {@link #over} smoothly. */
	public float glow;

	public Spot(final String label, final Runnable action) {
		this.label = label;
		this.action = action;
	}

	public void at(final float x, final float y, final float w, final float h) {
		this.x = x;
		this.y = y;
		this.w = w;
		this.h = h;
	}

	public boolean holds(final float px, final float py) {
		return this.shown && px >= this.x && px < this.x + this.w && py >= this.y && py < this.y + this.h;
	}
}
