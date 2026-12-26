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

import online.mistylauncher.client.compat.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;

/**
 * The game's text fields, a white frame drawn in the code: with the picture the later versions have
 * for them (widget/text_field).
 */
@Mixin(EditBox.class)
abstract class OldFieldMixin extends net.minecraft.client.gui.components.AbstractWidget {
	@org.spongepowered.asm.mixin.Unique
	private static final net.minecraft.resources.ResourceLocation misty$FIELD = new net.minecraft.resources.ResourceLocation("textures/gui/sprites/widget/text_field.png");
	@org.spongepowered.asm.mixin.Unique
	private static final net.minecraft.resources.ResourceLocation misty$FIELD_ON = new net.minecraft.resources.ResourceLocation("textures/gui/sprites/widget/text_field_highlighted.png");

	@org.spongepowered.asm.mixin.Shadow
	private boolean bordered;
	/** Ours is drawn: the game's own is left out. */
	@org.spongepowered.asm.mixin.Unique
	private boolean misty$drawn;

	private OldFieldMixin() {
		super(0, 0, 0, 0, "");
	}

	@org.spongepowered.asm.mixin.injection.Inject(method = "renderButton", at = @org.spongepowered.asm.mixin.injection.At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/components/EditBox;isBordered()Z"))
	private void misty$field(final int mouseX, final int mouseY, final float a,
		final org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) { GuiGraphics graphics = new GuiGraphics();
		this.misty$drawn = this.bordered;
		if (!this.bordered) {
			return;
		}
		// its corners as they are, the rest stretched: any size
		for (int i = 0; i < 9; i++) {
			int column = i % 3;
			int row = i / 3;
			online.mistylauncher.client.compat.Gui2D.blit(graphics, this.isFocused() ? misty$FIELD_ON : misty$FIELD,
				this.x + (column == 0 ? 0 : column == 1 ? 5 : this.width - 5), this.y + (row == 0 ? 0 : row == 1 ? 5 : this.height - 5),
				column == 0 ? 0.0F : column == 1 ? 5.0F : 195.0F, row == 0 ? 0.0F : row == 1 ? 5.0F : 15.0F,
				column == 1 ? this.width - 10 : 5, row == 1 ? this.height - 10 : 5, column == 1 ? 190 : 5, row == 1 ? 10 : 5, 200, 20);
		}
	}

	@org.spongepowered.asm.mixin.injection.ModifyArg(method = "renderButton", at = @org.spongepowered.asm.mixin.injection.At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/components/EditBox;fill(IIIII)V", ordinal = 0), index = 4)
	private int misty$frame(final int color) {
		return this.misty$drawn ? 0 : color;
	}

	@org.spongepowered.asm.mixin.injection.ModifyArg(method = "renderButton", at = @org.spongepowered.asm.mixin.injection.At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/components/EditBox;fill(IIIII)V", ordinal = 1), index = 4)
	private int misty$inside(final int color) {
		return this.misty$drawn ? 0 : color;
	}
}
