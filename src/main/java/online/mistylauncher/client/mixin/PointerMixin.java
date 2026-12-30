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

import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;

/** Before 1.21.9: the mouse is a hand over the buttons, the game's and Mistly's, and a bar over the fields. */
@Mixin(AbstractWidget.class)
abstract class PointerMixin {
	//? if <1.21.9 {
	/*@org.spongepowered.asm.mixin.Shadow
	protected boolean isHovered;

	@org.spongepowered.asm.mixin.injection.Inject(method = "render", at = @org.spongepowered.asm.mixin.injection.At("RETURN"))
	private void misty$pointer(final org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		AbstractWidget self = (AbstractWidget)(Object)this;
		if (!this.isHovered || !self.active || !self.visible) {
			return;
		}
		if (self instanceof net.minecraft.client.gui.components.EditBox) {
			online.mistylauncher.client.compat.Pointer.ask(online.mistylauncher.client.compat.Pointer.TEXT);
		} else if (self instanceof online.mistylauncher.client.ui.SpotWidget && self instanceof net.minecraft.client.gui.components.AbstractSliderButton) {
			online.mistylauncher.client.compat.Pointer.ask(online.mistylauncher.client.compat.Pointer.SIDES);
		} else if (self instanceof net.minecraft.client.gui.components.AbstractButton || self instanceof net.minecraft.client.gui.components.AbstractSliderButton) {
			online.mistylauncher.client.compat.Pointer.ask(online.mistylauncher.client.compat.Pointer.HAND);
		}
	}
	*///?}
}
