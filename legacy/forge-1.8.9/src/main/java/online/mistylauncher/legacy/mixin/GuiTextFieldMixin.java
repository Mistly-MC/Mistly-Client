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

import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.ResourceLocation;
import online.mistylauncher.legacy.ui.Ui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game's text fields, a white frame drawn in the code: with the picture the later versions have for them. */
@Mixin(GuiTextField.class)
abstract class GuiTextFieldMixin {
	@Unique
	private static final ResourceLocation misty$FIELD = new ResourceLocation("misty", "textures/gui/text_field.png");
	@Unique
	private static final ResourceLocation misty$FIELD_ON = new ResourceLocation("misty", "textures/gui/text_field_highlighted.png");

	@Inject(method = "drawTextBox", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiTextField;drawRect(IIIII)V", ordinal = 0))
	private void misty$field(final CallbackInfo ci) {
		GuiTextField field = (GuiTextField)(Object)this;
		// its corners as they are, the rest stretched: any size
		for (int i = 0; i < 9; i++) {
			int column = i % 3;
			int row = i / 3;
			Ui.blit(field.isFocused() ? misty$FIELD_ON : misty$FIELD,
				field.xPosition + (column == 0 ? 0 : column == 1 ? 5 : field.width - 5), field.yPosition + (row == 0 ? 0 : row == 1 ? 5 : field.height - 5),
				column == 0 ? 0.0F : column == 1 ? 5.0F : 195.0F, row == 0 ? 0.0F : row == 1 ? 5.0F : 15.0F,
				column == 1 ? field.width - 10 : 5, row == 1 ? field.height - 10 : 5, column == 1 ? 190 : 5, row == 1 ? 10 : 5, 200, 20, 0xFFFFFFFF);
		}
	}

	/** The game's frame, then its black inside: nothing is left of them. */
	@ModifyArg(method = "drawTextBox", index = 4, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiTextField;drawRect(IIIII)V", ordinal = 0))
	private int misty$frame(final int color) {
		return 0;
	}

	@ModifyArg(method = "drawTextBox", index = 4, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiTextField;drawRect(IIIII)V", ordinal = 1))
	private int misty$inside(final int color) {
		return 0;
	}

	/** The field does not get the mouse: where the game's screens have it. */
	@Inject(method = "drawTextBox", at = @At("RETURN"))
	private void misty$pointer(final CallbackInfo ci) {
		GuiTextField field = (GuiTextField)(Object)this;
		if (field.getVisible() && Ui.mouseIn(field.xPosition, field.yPosition, field.width, field.height)) {
			online.mistylauncher.legacy.compat.Pointer.ask(online.mistylauncher.legacy.compat.Pointer.TEXT);
		}
	}
}
