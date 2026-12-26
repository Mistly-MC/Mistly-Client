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

/** A place whose value slides from 0 to 1 under the mouse, or by steps with the keyboard. */
public abstract class Slide extends Spot {
	public Slide(final String label) {
		super(label, null);
	}

	/** Where it is now, from 0 to 1. */
	public abstract float part();

	/** The mouse puts it there. */
	public abstract void put(float part);

	/** The keyboard moves it one step: 1 or -1. */
	public abstract void step(int way);

	/** Its value in words, for the narrator. */
	public abstract String said();
}
