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
import net.minecraft.client.gui.components.AbstractSelectionList;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.GuiGraphics;
import online.mistylauncher.client.menu.MistyBackground;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The lists of the game (worlds, servers, controls…): they had dirt of their own behind their rows,
 * then over and under them. The Mistly clouds instead, and the grey of the later versions for the bar
 * on their side.
 */
@Mixin(AbstractSelectionList.class)
abstract class OldListMixin {
	@Shadow
	protected int x0;
	@Shadow
	protected int x1;
	@Shadow
	protected int y0;
	@Shadow
	protected int y1;
	@Shadow
	protected int height;

	/** The dirt behind the rows was just drawn: the clouds go over it, then the rows stay between their lines. */
	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/AbstractSelectionList;getRowLeft()I", ordinal = 0))
	private void misty$clouds(final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		if (MistyClient.config().customMenu) {
			GuiGraphics graphics = new GuiGraphics();
			MistyBackground.list(graphics, this.x0, this.x1, this.y0, this.y1, 0, this.height);
			graphics.enableScissor(0, this.y0, Minecraft.getInstance().getWindow().getGuiScaledWidth(), this.y1);
		}
	}

	/** The dirt over and under the rows, and its shadows on them: nothing of it is drawn. */
	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/AbstractSelectionList;renderList(IIIIF)V", shift = At.Shift.AFTER))
	private void misty$noDirt(final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		if (MistyClient.config().customMenu) {
			new GuiGraphics().enableScissor(0, 0, 0, 0);
		}
	}

	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/AbstractSelectionList;getMaxScroll()I"))
	private void misty$all(final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		if (MistyClient.config().customMenu) {
			new GuiGraphics().disableScissor();
		}
	}

	@ModifyConstant(method = "render", constant = { @Constant(intValue = 128), @Constant(intValue = 192) })
	private int misty$bar(final int color) {
		return 0x55;
	}
}
