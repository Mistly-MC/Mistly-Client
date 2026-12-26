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
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;

/**
 * The game's text fields before 1.20.2, a white frame drawn in the code: with the picture the later
 * versions have for them (widget/text_field). Nothing to do from 1.20.2.
 */
@Mixin(EditBox.class)
abstract class OldFieldMixin {
	//? if <1.20.2 {
	/*@org.spongepowered.asm.mixin.Unique
	private static final net.minecraft.resources.ResourceLocation misty$FIELD = new net.minecraft.resources.ResourceLocation("textures/gui/sprites/widget/text_field.png");
	@org.spongepowered.asm.mixin.Unique
	private static final net.minecraft.resources.ResourceLocation misty$FIELD_ON = new net.minecraft.resources.ResourceLocation("textures/gui/sprites/widget/text_field_highlighted.png");

	@org.spongepowered.asm.mixin.Shadow
	private boolean bordered;
	/^* Ours is drawn: the game's own is left out. ^/
	@org.spongepowered.asm.mixin.Unique
	private boolean misty$drawn;

	@org.spongepowered.asm.mixin.injection.Inject(method = "extractWidgetRenderState", at = @org.spongepowered.asm.mixin.injection.At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/components/EditBox;isBordered()Z"))
	private void misty$field(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a,
		final org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		this.misty$drawn = this.bordered;
		if (!this.bordered) {
			return;
		}
		net.minecraft.client.gui.components.AbstractWidget widget = (net.minecraft.client.gui.components.AbstractWidget)(Object)this;
		// its corners as they are, the rest stretched: any size
		for (int i = 0; i < 9; i++) {
			int column = i % 3;
			int row = i / 3;
			online.mistylauncher.client.compat.Gui2D.blit(graphics, widget.isFocused() ? misty$FIELD_ON : misty$FIELD,
				widget.getX() + (column == 0 ? 0 : column == 1 ? 5 : widget.getWidth() - 5), widget.getY() + (row == 0 ? 0 : row == 1 ? 5 : widget.getHeight() - 5),
				column == 0 ? 0.0F : column == 1 ? 5.0F : 195.0F, row == 0 ? 0.0F : row == 1 ? 5.0F : 15.0F,
				column == 1 ? widget.getWidth() - 10 : 5, row == 1 ? widget.getHeight() - 10 : 5, column == 1 ? 190 : 5, row == 1 ? 10 : 5, 200, 20);
		}
	}

	//? if >=1.20 {
	@org.spongepowered.asm.mixin.injection.ModifyArg(method = "extractWidgetRenderState", at = @org.spongepowered.asm.mixin.injection.At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V", ordinal = 0), index = 4)
	private int misty$frame(final int color) {
		return this.misty$drawn ? 0 : color;
	}

	@org.spongepowered.asm.mixin.injection.ModifyArg(method = "extractWidgetRenderState", at = @org.spongepowered.asm.mixin.injection.At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V", ordinal = 1), index = 4)
	private int misty$inside(final int color) {
		return this.misty$drawn ? 0 : color;
	}
	//?} else {
	/^@org.spongepowered.asm.mixin.injection.ModifyArg(method = "extractWidgetRenderState", at = @org.spongepowered.asm.mixin.injection.At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/components/EditBox;fill(Lcom/mojang/blaze3d/vertex/PoseStack;IIIII)V", ordinal = 0), index = 5)
	private int misty$frame(final int color) {
		return this.misty$drawn ? 0 : color;
	}

	@org.spongepowered.asm.mixin.injection.ModifyArg(method = "extractWidgetRenderState", at = @org.spongepowered.asm.mixin.injection.At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/components/EditBox;fill(Lcom/mojang/blaze3d/vertex/PoseStack;IIIII)V", ordinal = 1), index = 5)
	private int misty$inside(final int color) {
		return this.misty$drawn ? 0 : color;
	}
	^///?}
	*///?}
}
