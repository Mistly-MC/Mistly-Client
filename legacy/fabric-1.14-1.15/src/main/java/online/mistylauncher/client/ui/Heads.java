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
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.resources.ResourceLocation;
import online.mistylauncher.client.compat.Gui2D;
import online.mistylauncher.client.compat.GuiGraphics;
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
		ResourceLocation texture = PlayerPreview.skin(profile).texture();
		Gui2D.blit(graphics, texture, x, y, 8.0F, 8.0F, size, size, 8, 8, 64, 64);
		Gui2D.blit(graphics, texture, x, y, 40.0F, 8.0F, size, size, 8, 8, 64, 64);
	}

	static UUID id(final String uuid) {
		try {
			String hex = uuid.replace("-", "");
			return new UUID(Long.parseUnsignedLong(hex.substring(0, 16), 16), Long.parseUnsignedLong(hex.substring(16, 32), 16));
		} catch (RuntimeException e) {
			return new UUID(0L, 0L);
		}
	}

	/** A player's head in a small card, as a button (the conversations' list: it opens the profile). */
	public static final class Button extends AbstractButton {
		private final String uuid;
		private final String name;
		private final Runnable onPress;

		public Button(final int x, final int y, final int size, final String uuid, final String name, final Runnable onPress) {
			super(x, y, size, size, name);
			this.uuid = uuid;
			this.name = name;
			this.onPress = onPress;
		}

		@Override
		public void onPress() {
			this.onPress.run();
		}

		@Override
		public void renderButton(final int mouseX, final int mouseY, final float a) { GuiGraphics graphics = new GuiGraphics();
			int size = this.getWidth();
			boolean hot = this.isHovered();
			Ui.card(graphics, this.x, this.y, size, size, hot ? Ui.GLASS_HOVER : Ui.GLASS, hot ? Ui.ACCENT : Ui.BORDER);
			draw(graphics, this.uuid, this.name, this.x + 3, this.y + 3, size - 6);
		}
	}
}
