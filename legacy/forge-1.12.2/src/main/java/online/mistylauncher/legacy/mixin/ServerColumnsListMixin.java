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

import net.minecraft.client.gui.GuiListExtended;
import online.mistylauncher.legacy.features.ServerGrid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Server columns: a click on a server goes to its entry with the mouse relative to its own cell
 * (the game counts it from the list's middle column), so its buttons (join, move up, move down)
 * are found where they are drawn.
 */
@Mixin(GuiListExtended.class)
abstract class ServerColumnsListMixin {
	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void misty$click(final int mouseX, final int mouseY, final int button, final CallbackInfoReturnable<Boolean> cir) {
		if (!ServerGrid.on(this)) {
			return;
		}
		GuiListExtended list = (GuiListExtended) (Object) this;
		boolean used = false;
		if (list.isMouseYWithinSlotBounds(mouseY)) {
			int index = list.getSlotIndexFromScreenCoords(mouseX, mouseY);
			int[] box = ((ServerGrid.Cells) list).misty$box(index);
			if (box != null && list.getListEntry(index).mousePressed(index, mouseX, mouseY, button, mouseX - box[0], mouseY - box[1])) {
				list.setEnabled(false);
				used = true;
			}
		}
		cir.setReturnValue(used);
	}
}
