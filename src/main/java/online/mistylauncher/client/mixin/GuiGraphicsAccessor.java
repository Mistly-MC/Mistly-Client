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

import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;

/** Lets the mod add its own elements to the interface the game is about to draw (see Painter). */
//? if >=1.20 {
@Mixin(GuiGraphicsExtractor.class)
//?} else {
/*@Mixin(net.minecraft.client.gui.GuiComponent.class)
*///?}
public interface GuiGraphicsAccessor {
	//? if >=26.1 {
	@org.spongepowered.asm.mixin.gen.Accessor("guiRenderState")
	net.minecraft.client.renderer.state.gui.GuiRenderState misty$state();
	//?} else if >=1.21.6 {
	/*@org.spongepowered.asm.mixin.gen.Accessor("guiRenderState")
	net.minecraft.client.gui.render.state.GuiRenderState misty$state();
	*///?}
}
