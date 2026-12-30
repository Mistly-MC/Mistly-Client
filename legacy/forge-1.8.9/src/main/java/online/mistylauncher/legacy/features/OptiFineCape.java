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

package online.mistylauncher.legacy.features;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import online.mistylauncher.legacy.Config;

/**
 * Your own OptiFine cape, shown or not (the wardrobe). OptiFine puts it over the one of your Minecraft
 * account, and only lets one turn every cape off.
 */
public final class OptiFineCape {
	private static Boolean installed;

	private OptiFineCape() {
	}

	public static boolean installed() {
		if (installed == null) {
			installed = is("net.optifine.player.CapeUtils") || is("CapeUtils");
		}
		return installed;
	}

	private static boolean is(final String type) {
		return OptiFineCape.class.getClassLoader().getResource(type.replace('.', '/') + ".class") != null;
	}

	/** Where OptiFine keeps the capes it downloads. */
	public static boolean is(final ResourceLocation cape) {
		return cape != null && cape.getResourcePath().startsWith("capeof/");
	}

	/** The cape seen on yourself: {@code found} is the one the game would draw, {@code account} the one of your Minecraft account. */
	public static ResourceLocation onSelf(final ResourceLocation found, final ResourceLocation account) {
		if (is(found) && Config.get().optifineCape) {
			return found;
		}
		return OfficialCapes.decides() ? OfficialCapes.onSelf() : is(found) ? account : found;
	}

	/** For the menus' preview: null when it is hidden, when you have none, and out of a world (OptiFine has not loaded it). */
	public static ResourceLocation preview() {
		Minecraft minecraft = Minecraft.getMinecraft();
		if (minecraft.thePlayer == null || !Config.get().optifineCape || !installed()) {
			return null;
		}
		ResourceLocation cape = minecraft.thePlayer.getLocationCape();
		return is(cape) ? cape : null;
	}
}
