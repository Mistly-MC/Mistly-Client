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

package online.mistylauncher.client.mixin;

import net.minecraft.client.Minecraft;
import online.mistylauncher.client.compat.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.menu.MistyBackground;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The menus outside the game (singleplayer, multiplayer, options and all the others) over the
 * clouds of the Mistly menu, sharp, instead of Minecraft's blurred panorama ({@link MistyBackground}).
 * With the Mistly main menu turned off, the game's own background stays.
 */
@Mixin(Screen.class)
abstract class ScreenMixin {
	@Shadow
	protected @Nullable Minecraft minecraft;

	// before 1.20.5 the menus out of a world draw dirt (the title screen has its own panorama): the clouds instead
	@Inject(method = "renderDirtBackground", at = @At("HEAD"), cancellable = true)
	// the dirt got only its offset before 1.19.4: the clouds drawn on a pose stack of its own
	private void misty$dirt(final int offset, final CallbackInfo ci) {
		GuiGraphics graphics = new GuiGraphics();
		if (MistyClient.config().customMenu) {
			MistyBackground.draw(graphics);
			ci.cancel();
		}
	}

	// before 1.20.2 a screen draws its background itself: the Mistly screens get theirs as they start drawing
	@Inject(method = "render", at = @At("HEAD"))
	private void misty$background(final int mouseX, final int mouseY, final float a, final CallbackInfo ci) { GuiGraphics graphics = new GuiGraphics();
		if ((Object)this instanceof online.mistylauncher.client.ui.MistyScreen screen) {
			screen.renderBackground(graphics, mouseX, mouseY, a);
		}
	}
}
