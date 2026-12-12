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

import net.minecraft.client.settings.KeyBinding;
import cpw.mods.fml.client.registry.ClientRegistry;
import org.lwjgl.input.Keyboard;

/** The mod's keys, changeable in Options > Controls. */
public final class Keys {
	public static final String CATEGORY = "key.categories.mistly";
	/** Opens the HUD editor. */
	public static final KeyBinding EDITOR = new KeyBinding("key.mistly.editor", Keyboard.KEY_RSHIFT);
	/** Zooms while held. */
	public static final KeyBinding ZOOM = new KeyBinding("key.mistly.zoom", Keyboard.KEY_C);
	/** Turns fullbright on or off (no key at first, as in the Fabric versions). */
	public static final KeyBinding FULLBRIGHT = new KeyBinding("key.mistly.fullbright", Keyboard.KEY_NONE);

	private Keys() {
	}

	static void register() {
		net.minecraft.client.settings.GameSettings settings = net.minecraft.client.Minecraft.getMinecraft().gameSettings;
		KeyBinding[] keys = java.util.Arrays.copyOf(settings.keyBindings, settings.keyBindings.length + 3);
		keys[keys.length - 3] = EDITOR;
		keys[keys.length - 2] = ZOOM;
		keys[keys.length - 1] = FULLBRIGHT;
		settings.keyBindings = keys;
		// the keys the player changed before, read again now that the game knows ours
		settings.loadOptions();
		KeyBinding.resetKeyBindingArrayAndHash();
	}
}
