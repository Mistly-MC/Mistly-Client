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

import java.util.UUID;
import net.minecraft.util.ResourceLocation;
import online.mistylauncher.legacy.features.MinimeSkin;

/** A player's head from their skin (face and hat layer), for the lists and the profiles. */
public final class Heads {
	private Heads() {
	}

	/** The head of the player {@code uuid} named {@code name}: their skin once Mojang gave it, a default one meanwhile. */
	public static void draw(final String uuid, final String name, final int x, final int y, final int size) {
		ResourceLocation texture = MinimeSkin.texture(name);
		if (texture == null) {
			texture = net.minecraft.client.resources.DefaultPlayerSkin.getDefaultSkin(id(uuid));
		}
		Ui.blit(texture, x, y, 8.0F, 8.0F, size, size, 8, 8, 64, 64, 0xFFFFFFFF);
		Ui.blit(texture, x, y, 40.0F, 8.0F, size, size, 8, 8, 64, 64, 0xFFFFFFFF);
	}

	static UUID id(final String uuid) {
		try {
			String hex = uuid.replace("-", "");
			return new UUID(Long.parseUnsignedLong(hex.substring(0, 16), 16), Long.parseUnsignedLong(hex.substring(16, 32), 16));
		} catch (RuntimeException e) {
			return new UUID(0L, 0L);
		}
	}
}
