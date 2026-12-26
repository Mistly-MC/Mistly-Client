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

package online.mistylauncher.client.ui;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import online.mistylauncher.client.compat.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import online.mistylauncher.client.compat.PlayerSkin;
import online.mistylauncher.client.compat.Gui2D;
import online.mistylauncher.client.compat.Painter;
import online.mistylauncher.client.cosmetics.MinimeSkin;

/** A player's head from their skin (face and hat layer), for the lists and the profiles. */
public final class Heads {
	private Heads() {
	}

	/** The head of the player {@code uuid} named {@code name}: their skin once Mojang gave it, a default one meanwhile. */
	public static void draw(final GuiGraphics graphics, final String uuid, final String name, final int x, final int y, final int size) {
		GameProfile profile = MinimeSkin.profile(name);
		if (profile == null) {
			profile = new GameProfile(id(uuid), name.isEmpty() ? "?" : name);
		}
		PlayerSkin skin = PlayerPreview.skin(profile);
		ResourceLocation texture = skin.texture();
		Gui2D.blit(graphics, texture, x, y, 8.0F, 8.0F, size, size, 8, 8, 64, 64);
		Gui2D.blit(graphics, texture, x, y, 40.0F, 8.0F, size, size, 8, 8, 64, 64);
	}

	/** The same in a view of Mistly: in pixels of the window, nothing above {@code top} nor under {@code bottom}. */
	static void head(final String uuid, final String name, final float x, final float y, final float size, final float top, final float bottom) {
		GuiGraphics graphics = Painter.graphics();
		var window = net.minecraft.client.Minecraft.getInstance().getWindow();
		float unit = (float)(1.0 / window.getGuiScale());
		boolean cut = y < top || y + size > bottom;
		if (cut) {
			graphics.enableScissor(0, Math.round(top * unit), window.getGuiScaledWidth(), Math.round(bottom * unit));
		}
		Gui2D.push(graphics);
		Gui2D.translate(graphics, x * unit, y * unit);
		Gui2D.scale(graphics, unit, unit);
		draw(graphics, uuid, name, 0, 0, Math.round(size));
		Gui2D.pop(graphics);
		if (cut) {
			graphics.disableScissor();
		}
	}

	private static UUID id(final String uuid) {
		try {
			String hex = uuid.replace("-", "");
			return new UUID(Long.parseUnsignedLong(hex.substring(0, 16), 16), Long.parseUnsignedLong(hex.substring(16, 32), 16));
		} catch (RuntimeException e) {
			return new UUID(0L, 0L);
		}
	}
}
