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

package online.mistylauncher.legacy.mixin;

import net.minecraft.client.gui.GuiButton;
import net.minecraftforge.fml.client.config.GuiButtonExt;
import online.mistylauncher.legacy.Events;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Forge's buttons (mod list, config screens): the same text colours as the game's. */
@Mixin(GuiButtonExt.class)
abstract class GuiButtonExtMixin {
	@ModifyArg(method = "drawButton", index = 4, at = @At(value = "INVOKE",
		target = "Lnet/minecraftforge/fml/client/config/GuiButtonExt;drawCenteredString(Lnet/minecraft/client/gui/FontRenderer;Ljava/lang/String;III)V"))
	private int misty$text(final int color) {
		GuiButton button = (GuiButton)(Object)this;
		return Events.buttonText(button, button.isMouseOver(), color);
	}

	@Inject(method = "drawButton", at = @At("RETURN"))
	private void misty$pointer(final CallbackInfo ci) {
		GuiButton button = (GuiButton)(Object)this;
		Events.pointer(button, button.isMouseOver());
	}
}
