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

/** Before 1.15 the text of the game's buttons turned yellow under the mouse: white, as in the later versions. */
@Mixin(AbstractWidget.class)
abstract class OldButtonMixin {
	//? if <1.15 {
	/*@org.spongepowered.asm.mixin.injection.ModifyConstant(method = "renderButton", constant = @org.spongepowered.asm.mixin.injection.Constant(intValue = 0xFFFFA0))
	private int misty$white(final int yellow) {
		return 0xFFFFFF;
	}
	*///?}
}
