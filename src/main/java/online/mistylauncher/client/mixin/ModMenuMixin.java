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

import java.util.List;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import online.mistylauncher.client.menu.MistyTitle;
import online.mistylauncher.client.menu.TitleGuard;
import online.mistylauncher.client.ui.MistyButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A modpack's own main menu (SkyBlock Enhanced's…), when it shows instead of the Mistly menu: the
 * Mistly buttons on it, top left (see {@link MistyTitle#modMenuButtons}). Every screen goes through
 * here; only a mod's main menu, as {@link TitleGuard} tells them apart, gets them.
 */
@Mixin(Screen.class)
abstract class ModMenuMixin {
	//? if >=1.17 {
	@Shadow
	protected abstract GuiEventListener addRenderableWidget(GuiEventListener widget);
	//?} else {
	/*@Shadow
	protected abstract net.minecraft.client.gui.components.AbstractWidget addRenderableWidget(net.minecraft.client.gui.components.AbstractWidget widget);
	*///?}

	@Shadow
	public abstract List<? extends GuiEventListener> children();

	// the screen is built (and rebuilt when the window is resized) here, by the game itself
	//? if >=1.21.9 {
	@Inject(method = "init(II)V", at = @At("TAIL"))
	//?} else {
	/*@Inject(method = "init(Lnet/minecraft/client/Minecraft;II)V", at = @At("TAIL"))
	*///?}
	private void misty$modMenu(final CallbackInfo ci) {
		this.misty$addButtons();
	}

	//? if >=1.19.4 {
	@Inject(method = "rebuildWidgets", at = @At("TAIL"))
	private void misty$modMenuRebuilt(final CallbackInfo ci) {
		this.misty$addButtons();
	}
	//?}

	@Unique
	private void misty$addButtons() {
		Screen self = (Screen)(Object)this;
		if (!TitleGuard.modMainMenu(self) || this.children().stream().anyMatch(MistyButton.class::isInstance)) {
			return;
		}
		MistyTitle.modMenuButtons(self, this::addRenderableWidget);
	}
}
