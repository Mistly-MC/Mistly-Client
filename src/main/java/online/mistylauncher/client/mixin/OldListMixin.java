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
import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;

/**
 * The lists of the game's menus before 1.20.5, each over dirt of its own: over the clouds of the
 * other menus instead ({@link online.mistylauncher.client.menu.MistyBackground}). Nothing to do from
 * 1.20.5, where they are see-through.
 */
@Mixin(AbstractSelectionList.class)
abstract class OldListMixin {
	//? if <1.20.5 {
	/*@org.spongepowered.asm.mixin.Shadow
	private boolean renderBackground;
	/^* This frame, the list wanted its dirt: said again to it at the end. ^/
	@org.spongepowered.asm.mixin.Unique
	private boolean misty$dirt;
	*///?}

	//? if >=1.20.2 <1.20.5 {
	/*// the screen has drawn the clouds: only a veil under the rows
	@org.spongepowered.asm.mixin.injection.Inject(method = "renderWidget", at = @org.spongepowered.asm.mixin.injection.At("HEAD"))
	private void misty$before(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a,
		final org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		this.misty$dirt = this.renderBackground && online.mistylauncher.client.MistyClient.config().customMenu;
		if (this.misty$dirt) {
			this.renderBackground = false;
			net.minecraft.client.gui.components.AbstractWidget list = (net.minecraft.client.gui.components.AbstractWidget)(Object)this;
			int left = list.getX();
			int right = left + list.getWidth();
			int top = list.getY();
			int bottom = top + list.getHeight();
			graphics.fill(left, top, right, bottom, online.mistylauncher.client.menu.MistyBackground.LIST);
			graphics.fill(left, top - 1, right, top, online.mistylauncher.client.menu.MistyBackground.LINE);
			graphics.fill(left, bottom, right, bottom + 1, online.mistylauncher.client.menu.MistyBackground.LINE);
		}
	}

	@org.spongepowered.asm.mixin.injection.Inject(method = "renderWidget", at = @org.spongepowered.asm.mixin.injection.At("RETURN"))
	private void misty$after(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a,
		final org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		this.renderBackground |= this.misty$dirt;
	}
	*///?}

	//? if <1.20.2 {
	/*@org.spongepowered.asm.mixin.Shadow
	private boolean renderTopAndBottom;
	@org.spongepowered.asm.mixin.Shadow
	protected int x0;
	@org.spongepowered.asm.mixin.Shadow
	protected int x1;
	@org.spongepowered.asm.mixin.Shadow
	protected int y0;
	@org.spongepowered.asm.mixin.Shadow
	protected int y1;
	@org.spongepowered.asm.mixin.Shadow
	protected int height;
	/^* The same for the dirt over and under the list, up to the edges of the window. ^/
	@org.spongepowered.asm.mixin.Unique
	private boolean misty$edges;

	@org.spongepowered.asm.mixin.injection.Inject(method = "render", at = @org.spongepowered.asm.mixin.injection.At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/components/AbstractSelectionList;renderBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
		shift = org.spongepowered.asm.mixin.injection.At.Shift.AFTER))
	private void misty$before(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a,
		final org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		this.misty$dirt = this.renderBackground && online.mistylauncher.client.MistyClient.config().customMenu;
		this.misty$edges = this.misty$dirt && this.renderTopAndBottom;
		if (this.misty$dirt) {
			this.renderBackground = false;
			this.renderTopAndBottom = false;
			online.mistylauncher.client.menu.MistyBackground.list(graphics, this.x0, this.x1, this.y0, this.y1,
				this.misty$edges ? 0 : this.y0, this.misty$edges ? this.height : this.y1);
			// before 1.19.4 only that dirt hid the rows that go past the list
			//? if <1.19.4 {
			/^if (this.misty$edges) {
				graphics.enableScissor(0, this.y0, net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScaledWidth(), this.y1);
			}
			^///?}
		}
	}

	//? if <1.19.4 {
	/^@org.spongepowered.asm.mixin.injection.Inject(method = "render", at = @org.spongepowered.asm.mixin.injection.At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/components/AbstractSelectionList;renderDecorations(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V"))
	private void misty$rows(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a,
		final org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		if (this.misty$edges) {
			graphics.disableScissor();
		}
	}
	^///?}

	@org.spongepowered.asm.mixin.injection.Inject(method = "render", at = @org.spongepowered.asm.mixin.injection.At("RETURN"))
	private void misty$after(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a,
		final org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		this.renderBackground |= this.misty$dirt;
		this.renderTopAndBottom |= this.misty$edges;
	}

	// the bar on the side, in the grey of the later versions' picture (widget/scroller)
	//? if >=1.19.4 {
	@com.llamalad7.mixinextras.injector.ModifyExpressionValue(method = "render", at = { @org.spongepowered.asm.mixin.injection.At(value = "CONSTANT", args = "intValue=-8355712"),
		@org.spongepowered.asm.mixin.injection.At(value = "CONSTANT", args = "intValue=-4144960") })
	private int misty$bar(final int color) {
		return 0xFF52525B;
	}
	//?} else {
	/^@com.llamalad7.mixinextras.injector.ModifyExpressionValue(method = "render", at = { @org.spongepowered.asm.mixin.injection.At(value = "CONSTANT", args = "intValue=128"),
		@org.spongepowered.asm.mixin.injection.At(value = "CONSTANT", args = "intValue=192") })
	private int misty$bar(final int color) {
		return 0x55;
	}
	^///?}
	*///?}
}
