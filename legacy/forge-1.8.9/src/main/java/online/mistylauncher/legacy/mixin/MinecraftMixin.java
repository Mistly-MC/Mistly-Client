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
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.InventoryPlayer;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.Events;
import online.mistylauncher.legacy.features.SideButtons;
import online.mistylauncher.legacy.menu.MistyLoading;
import online.mistylauncher.legacy.menu.MistyTitle;
import org.lwjgl.opengl.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The game's tick, its screens and the mouse in game. */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
	@Shadow
	public WorldClient theWorld;

	@Shadow
	public GuiScreen currentScreen;

	@Shadow
	public GameSettings gameSettings;

	@Shadow
	public abstract void displayGuiScreen(GuiScreen screen);

	@Inject(method = "runTick", at = @At("TAIL"))
	private void misty$tick(final CallbackInfo ci) {
		Events.tick();
		SideButtons.tick();
	}

	/**
	 * Out of a world, the game draws its menus 30 times a second at most (60 since 1.13): what moves in
	 * them jerked. As often as the monitor shows them, within what the player allows; behind another
	 * window, the game's own limit.
	 */
	@Inject(method = "getLimitFramerate", at = @At("HEAD"), cancellable = true)
	private void misty$smoothMenus(final CallbackInfoReturnable<Integer> cir) {
		if (this.theWorld == null && this.currentScreen != null && Display.isActive()) {
			cir.setReturnValue(Math.min(this.gameSettings.limitFramerate, Math.max(60, Display.getDesktopDisplayMode().getFrequency())));
		}
	}

	/** The Mistly main menu in place of the game's (unless turned off in the settings). */
	@Inject(method = "displayGuiScreen", at = @At("HEAD"), cancellable = true)
	private void misty$menu(final GuiScreen screen, final CallbackInfo ci) {
		boolean title = screen instanceof GuiMainMenu || screen == null && this.theWorld == null;
		if (title && Config.get().customMenu) {
			this.displayGuiScreen(new MistyTitle());
			ci.cancel();
		} else if (!(screen instanceof MistyTitle)) {
			MistyLoading.skip();
		}
	}

	/** Each mouse button in game, for the CPS (the first key state the tick sets is the mouse's). */
	@Redirect(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/settings/KeyBinding;setKeyBindState(IZ)V", ordinal = 0))
	private void misty$click(final int key, final boolean pressed) {
		KeyBinding.setKeyBindState(key, pressed);
		Events.mouseButton(key + 100, pressed);
	}

	/** The mouse's side buttons in game, button 4 told apart from button 5 (see SideButtons). */
	@Redirect(method = "runTick", at = @At(value = "INVOKE", target = "Lorg/lwjgl/input/Mouse;getEventButton()I", remap = false))
	private int misty$sideButton() {
		return SideButtons.eventButton();
	}

	/** The wheel while zooming changes the zoom, not the hotbar slot. */
	@Redirect(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/InventoryPlayer;changeCurrentItem(I)V"))
	private void misty$wheel(final InventoryPlayer inventory, final int dwheel) {
		if (!Events.wheel(dwheel)) {
			inventory.changeCurrentItem(dwheel);
		}
	}

	/**
	 * The game reads the perspective (F5) and smooth camera keys only while going through the
	 * keyboard's events: put on a mouse button, their presses waited for the next key typed (then
	 * came all at once). Mouse-bound, they are done here, as the game does, before the keyboard.
	 */
	@Inject(method = "runTick", at = @At(value = "INVOKE", target = "Lorg/lwjgl/input/Keyboard;next()Z", remap = false))
	private void misty$mouseBoundKeys(final CallbackInfo ci) {
		Minecraft minecraft = (Minecraft)(Object)this;
		KeyBinding perspective = minecraft.gameSettings.keyBindTogglePerspective;
		KeyBinding smooth = minecraft.gameSettings.keyBindSmoothCamera;
		// with a screen open the game does not do them: dropped, not kept for later
		boolean inGame = minecraft.currentScreen == null;
		while (perspective.getKeyCode() < 0 && perspective.isPressed()) {
			if (!inGame) {
				continue;
			}
			GameSettings settings = minecraft.gameSettings;
			settings.thirdPersonView = settings.thirdPersonView >= 2 ? 0 : settings.thirdPersonView + 1;
			// as the game: the spectated entity's shader in first person only
			if (settings.thirdPersonView == 0) {
				minecraft.entityRenderer.loadEntityShader(minecraft.getRenderViewEntity());
			} else if (settings.thirdPersonView == 1) {
				minecraft.entityRenderer.loadEntityShader(null);
			}
			minecraft.renderGlobal.setDisplayListEntitiesDirty();
		}
		while (smooth.getKeyCode() < 0 && smooth.isPressed()) {
			if (inGame) {
				minecraft.gameSettings.smoothCamera = !minecraft.gameSettings.smoothCamera;
			}
		}
	}

	/** Escape while one chooses the coloured blocks of a waypoint: it ends it, without the pause menu. */
	@Inject(method = "displayInGameMenu", at = @At("HEAD"), cancellable = true)
	private void misty$done(final CallbackInfo ci) {
		if (online.mistylauncher.legacy.features.Marks.escape()) {
			ci.cancel();
		}
	}
}
