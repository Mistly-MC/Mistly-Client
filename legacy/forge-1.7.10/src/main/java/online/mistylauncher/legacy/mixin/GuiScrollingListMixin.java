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

import cpw.mods.fml.client.GuiScrollingList;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.menu.MistyBackground;
import online.mistylauncher.legacy.ui.Ui;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Forge's lists (the mods, their description): the same clouds behind their rows. */
@Mixin(value = GuiScrollingList.class, remap = false)
abstract class GuiScrollingListMixin {
	@Shadow
	@Final
	protected int top;
	@Shadow
	@Final
	protected int bottom;
	@Shadow
	@Final
	private int right;
	@Shadow
	@Final
	protected int left;

	/** The first thing it draws, out of a world: its dirt. The clouds go over it. */
	@Inject(method = "drawScreen(IIF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Tessellator;draw()I", ordinal = 0, shift = At.Shift.AFTER,
		remap = true))
	private void misty$clouds(final int mouseX, final int mouseY, final float partial, final CallbackInfo ci) {
		if (Config.get().customMenu) {
			MistyBackground.list(this.left, this.right, this.top, this.bottom, this.top, this.bottom);
			Ui.scissor(this.left, this.top, this.right - this.left, this.bottom - this.top);
		}
	}

	/** The dirt that hid the rows past its two ends. */
	@Inject(method = "overlayBackground", at = @At("HEAD"), cancellable = true)
	private void misty$noDirt(final int from, final int to, final int startAlpha, final int endAlpha, final CallbackInfo ci) {
		if (Config.get().customMenu) {
			// nor its shadows on the rows, drawn right after
			Ui.scissor(0, 0, 0, 0);
			ci.cancel();
		}
	}

	@Inject(method = "drawScreen(IIF)V", at = @At(value = "INVOKE", target = "Lcpw/mods/fml/client/GuiScrollingList;getContentHeight()I"))
	private void misty$all(final int mouseX, final int mouseY, final float partial, final CallbackInfo ci) {
		if (Config.get().customMenu) {
			Ui.endScissor();
		}
	}

	/** The bar, a quieter grey (the first of these greys is around the chosen row). */
	@ModifyConstant(method = "drawScreen(IIF)V", constant = {@Constant(intValue = 0x808080, ordinal = 1), @Constant(intValue = 0xC0C0C0)})
	private int misty$bar(final int color) {
		return 0x555555;
	}
}
