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

import org.spongepowered.asm.mixin.Mixin;
//? if <1.21.9 {
/*import online.mistylauncher.client.features.ServerGrid;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
*///?}

/**
 * Server columns before 1.21.9: a server's buttons (join, move up, move down) are found from the
 * list's row left, the same for every entry. With the grid, the click is moved back from the
 * entry's column to that row (before 1.17 the game reads the row left through a hidden accessor:
 * the click is what can be changed in every version).
 */
@Mixin(targets = "net.minecraft.client.gui.screens.multiplayer.ServerSelectionList$OnlineServerEntry")
abstract class ServerColumnsEntryMixin {
	//? if <1.21.9 {
	/*@ModifyVariable(method = "mouseClicked", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private double misty$clickX(final double mouseX) {
		return ServerGrid.clickX(this, mouseX);
	}
	*///?}
}
