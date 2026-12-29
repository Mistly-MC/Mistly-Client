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

/** A line of a module of the HUD: an item, a name on the left, a value on the right; each may be missing. */
public final class Row {
	/** An item of the game, null for none. */
	public final Object item;
	public final String name;
	public final int nameColor;
	public final String value;
	public final int valueColor;

	public Row(final Object item, final String name, final int nameColor, final String value, final int valueColor) {
		this.item = item;
		this.name = name;
		this.nameColor = nameColor;
		this.value = value;
		this.valueColor = valueColor;
	}
}
