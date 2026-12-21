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
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import online.mistylauncher.client.compat.Gui2D;
import online.mistylauncher.client.cosmetics.SkinsByName;

/** A player's head from their skin (face and hat layer), for the lists and the profiles. */
public final class Heads {
	private Heads() {
	}

	/** The head of the player {@code uuid} named {@code name}: their skin once Mojang gave it, a default one meanwhile. */
	public static void draw(final GuiGraphicsExtractor graphics, final String uuid, final String name, final int x, final int y, final int size) {
		GameProfile profile = SkinsByName.profile(name);
		if (profile == null) {
			profile = new GameProfile(id(uuid), name.isEmpty() ? "?" : name);
		}
		PlayerSkin skin = PlayerPreview.skin(profile);
		//? if >=1.21.9 {
		Identifier texture = skin.body().texturePath();
		//?} else {
		/*Identifier texture = skin.texture();
		*///?}
		Gui2D.blit(graphics, texture, x, y, 8.0F, 8.0F, size, size, 8, 8, 64, 64);
		Gui2D.blit(graphics, texture, x, y, 40.0F, 8.0F, size, size, 8, 8, 64, 64);
	}

	private static UUID id(final String uuid) {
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
			super(x, y, size, size, Component.translatable("misty.profile.open", name));
			this.uuid = uuid;
			this.name = name;
			this.onPress = onPress;
		}

		@Override
		public void onPress(final InputWithModifiers input) {
			this.onPress.run();
		}

		@Override
		protected void extractContents(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
			int size = this.getWidth();
			boolean hot = this.isHoveredOrFocused();
			Ui.card(graphics, this.getX(), this.getY(), size, size, hot ? Ui.GLASS_HOVER : Ui.GLASS, hot ? Ui.ACCENT : Ui.BORDER);
			draw(graphics, this.uuid, this.name, this.getX() + 3, this.getY() + 3, size - 6);
		}

		@Override
		protected void updateWidgetNarration(final NarrationElementOutput output) {
			this.defaultButtonNarrationText(output);
		}
	}
}
