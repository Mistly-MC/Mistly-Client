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

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.util.ResourceLocation;
import online.mistylauncher.legacy.compat.Skins;

/**
 * Your own skin for the Mistly menus (title screen, wardrobe, settings): the game's texture of
 * your name, made again from your account's skin once Mojang has given its address (see
 * {@link Skins}); until then (or offline), the default skin.
 */
public final class SelfSkin {
	private SelfSkin() {
	}

	public static String name() {
		return Minecraft.getMinecraft().getSession().getUsername();
	}

	/** The skin's texture. */
	public static ResourceLocation texture() {
		String name = name();
		ResourceLocation location = AbstractClientPlayer.getLocationSkin(name);
		// made once (from the closed skin server: the default skin until Skins has the address)
		AbstractClientPlayer.getDownloadImageSkin(location, name);
		return Skins.skin(name);
	}

	/** Slim arms (the "Alex" model). */
	public static boolean slim() {
		// no slim arms before 1.8
		return false;
	}

	/** Your face (and its hat layer), {@code size} pixels wide. */
	public static void face(final int x, final int y, final int size) {
		ResourceLocation texture = texture();
		Ui.blit(texture, x, y, 8.0F, 8.0F, size, size, 8, 8, 64, 32, 0xFFFFFFFF);
		Ui.blit(texture, x, y, 40.0F, 8.0F, size, size, 8, 8, 64, 32, 0xFFFFFFFF);
	}
}
