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

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiSlot;
import net.minecraft.client.renderer.Tessellator;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.menu.MistyBackground;
import online.mistylauncher.legacy.ui.Ui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The lists of the game (worlds, servers, controls…): they had dirt of their own behind their rows,
 * then over and under them. The Mistly clouds instead, and a quieter grey for the bar on their side.
 */
@Mixin(GuiSlot.class)
abstract class GuiSlotMixin {
	/** Forge's: the dirt behind the rows. */
	@Inject(method = "drawContainerBackground", at = @At("HEAD"), cancellable = true, remap = false)
	private void misty$clouds(final Tessellator tessellator, final CallbackInfo ci) {
		if (Config.get().customMenu) {
			GuiSlot list = (GuiSlot)(Object)this;
			MistyBackground.list(list.left, list.right, list.top, list.bottom, 0, list.height);
			ci.cancel();
		}
	}

	/** The rows stay between the two lines: no dirt hides what goes past them any more. */
	@Inject(method = "drawScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiSlot;drawContainerBackground(Lnet/minecraft/client/renderer/Tessellator;)V",
		shift = At.Shift.AFTER, remap = false))
	private void misty$between(final int mouseX, final int mouseY, final float partial, final CallbackInfo ci) {
		if (Config.get().customMenu) {
			GuiSlot list = (GuiSlot)(Object)this;
			// as wide as the window: the lists of packs are next to each other, and their titles wider than them
			Ui.scissor(0, list.top, Minecraft.getMinecraft().displayWidth, list.bottom - list.top);
		}
	}

	@Inject(method = "overlayBackground", at = @At("HEAD"), cancellable = true)
	private void misty$noDirt(final int from, final int to, final int startAlpha, final int endAlpha, final CallbackInfo ci) {
		if (Config.get().customMenu) {
			// nor its shadows on the rows, drawn right after
			Ui.scissor(0, 0, 0, 0);
			ci.cancel();
		}
	}

	@Inject(method = "drawScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiSlot;func_148135_f()I"))
	private void misty$all(final int mouseX, final int mouseY, final float partial, final CallbackInfo ci) {
		if (Config.get().customMenu) {
			Ui.endScissor();
		}
	}

	@ModifyConstant(method = "drawScreen", constant = {@Constant(intValue = 0x808080), @Constant(intValue = 0xC0C0C0)})
	private int misty$bar(final int color) {
		return 0x555555;
	}
}
