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

package online.mistylauncher.legacy;

import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import org.lwjgl.input.Keyboard;

/** The mod's keys, changeable in Options > Controls. */
public final class Keys {
	public static final String CATEGORY = "key.categories.mistly";
	/** Opens the HUD editor. */
	public static final KeyBinding EDITOR = new KeyBinding("key.mistly.editor", Keyboard.KEY_RSHIFT, CATEGORY);
	/** Zooms while held. */
	public static final KeyBinding ZOOM = new KeyBinding("key.mistly.zoom", Keyboard.KEY_C, CATEGORY);
	/** Turns fullbright on or off (no key at first, as in the Fabric versions). */
	public static final KeyBinding FULLBRIGHT = new KeyBinding("key.mistly.fullbright", Keyboard.KEY_NONE, CATEGORY);

	/** Opens the emote wheel (held: released, it plays the picked emote). */
	public static final KeyBinding EMOTES = new KeyBinding("key.mistly.emotes", Keyboard.KEY_HOME, CATEGORY);

	/** Opens the Mistly conversations (the last friend who wrote). */
	public static final KeyBinding REPLY = new KeyBinding("key.mistly.reply", Keyboard.KEY_INSERT, CATEGORY);

	/** A waypoint where one is. */
	public static final KeyBinding WAYPOINT = new KeyBinding("key.mistly.waypoint", Keyboard.KEY_PRIOR, CATEGORY);

	/** The page that has them all. */
	public static final KeyBinding WAYPOINTS = new KeyBinding("key.mistly.waypoints", Keyboard.KEY_NEXT, CATEGORY);

	/** All of them, as they are listed in the settings. The last four are on keys that almost nothing uses: a key is for one action only here, and one shared with another mod is lost for it. */
	public static final KeyBinding[] ALL = { EDITOR, ZOOM, FULLBRIGHT, EMOTES, REPLY, WAYPOINT, WAYPOINTS };

	private Keys() {
	}

	/** A key as it is written on it: the game calls Page Up "PRIOR" and Page Down "NEXT". Null: none. */
	public static String named(final int code) {
		return code == Keyboard.KEY_NONE ? null : code == Keyboard.KEY_PRIOR ? I18n.format("misty.waypoints.pageUp")
			: code == Keyboard.KEY_NEXT ? I18n.format("misty.waypoints.pageDown") : GameSettings.getKeyDisplayString(code);
	}

	static void register() {
		for (KeyBinding key : ALL) {
			ClientRegistry.registerKeyBinding(key);
		}
	}
}
