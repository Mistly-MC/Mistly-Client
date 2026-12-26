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

import net.minecraftforge.fml.client.GuiScrollingList;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.menu.MistyBackground;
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
	protected int right;
	@Shadow
	@Final
	protected int left;

	/** The first thing it draws, out of a world: its dirt. The clouds go over it. */
	@Inject(method = "drawScreen(IIF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Tessellator;draw()V", ordinal = 0, shift = At.Shift.AFTER,
		remap = true))
	private void misty$clouds(final int mouseX, final int mouseY, final float partial, final CallbackInfo ci) {
		if (Config.get().customMenu) {
			MistyBackground.list(this.left, this.right, this.top, this.bottom, this.top, this.bottom);
		}
	}

	@ModifyConstant(method = "drawScreen(IIF)V", constant = {@Constant(intValue = 0x80), @Constant(intValue = 0xC0)})
	private int misty$bar(final int color) {
		return 0x55;
	}
}
