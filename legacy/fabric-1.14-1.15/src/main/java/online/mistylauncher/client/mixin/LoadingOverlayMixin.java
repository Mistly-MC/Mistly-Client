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

import online.mistylauncher.client.compat.Versions;
import net.minecraft.client.Minecraft;
import online.mistylauncher.client.compat.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.util.Mth;
import net.minecraft.Util;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.menu.MistyLoading;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Misty loading screen, instead of Mojang's red one. The game's own logic is kept as it is
 * (the screen underneath during the fades, the smoothed progress, closing two seconds after the
 * fade out starts): only the drawing is Misty's. With the Misty main menu turned off, the game's
 * screen stays.
 */
@Mixin(LoadingOverlay.class)
abstract class LoadingOverlayMixin {
	@Shadow
	@Final
	private Minecraft minecraft;
	@Shadow
	@Final
	private ReloadInstance reload;
	@Shadow
	@Final
	//? if >=1.15 {
	private java.util.function.Consumer<java.util.Optional<Throwable>> onFinish;
	//?} else {
	/*private Runnable onFinish;
	*///?}
	@Shadow
	@Final
	private boolean fadeIn;
	@Shadow
	private float currentProgress;
	@Shadow
	private long fadeOutStart;
	@Shadow
	private long fadeInStart;

	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void misty$extract(final int mouseX, final int mouseY, final float a, final CallbackInfo ci) { GuiGraphics graphics = new GuiGraphics();
		if (!MistyClient.config().customMenu) {
			return;
		}
		long now = Util.getMillis();
		if (this.fadeIn && this.fadeInStart == -1L) {
			this.fadeInStart = now;
		}
		float fadeOut = this.fadeOutStart > -1L ? (now - this.fadeOutStart) / 1000.0F : -1.0F;
		float fadeInAnim = this.fadeInStart > -1L ? (now - this.fadeInStart) / 500.0F : -1.0F;
		Screen screen = Versions.screen();

		// same fades as the game: what is underneath shows through while fading
		float alpha;
		if (fadeOut >= 1.0F) {
			if (screen != null) {
				screen.render(0, 0, a);
			} else {
				Versions.extractDeferredSubtitles();
			}
			alpha = 1.0F - Mth.clamp(fadeOut - 1.0F, 0.0F, 1.0F);
		} else if (this.fadeIn) {
			if (screen != null && fadeInAnim < 1.0F) {
				screen.render(mouseX, mouseY, a);
			} else {
				Versions.extractDeferredSubtitles();
			}
			alpha = Mth.clamp(fadeInAnim, 0.15F, 1.0F);
		} else {
			alpha = 1.0F;
		}

		// smoothed progress, as the game does it
		float actual = this.reload.getActualProgress();
		this.currentProgress = Mth.clamp(this.currentProgress * 0.95F + actual * 0.050000012F, 0.0F, 1.0F);
		MistyLoading.draw(graphics, graphics.guiWidth(), graphics.guiHeight(), alpha, this.currentProgress);

		// before 1.21.6 the overlay ended the loading while drawn (since, in tick()): done here then
		if (this.fadeOutStart == -1L && this.reload.isDone() && (!this.fadeIn || fadeInAnim >= 2.0F)) {
			//? if >=1.15 {
			try {
				this.reload.checkExceptions();
				this.onFinish.accept(java.util.Optional.empty());
			} catch (Throwable e) {
				this.onFinish.accept(java.util.Optional.of(e));
			}
			//?} else {
			/*// 1.14: the loading's end is a plain callback, its errors only logged
			try {
				this.reload.checkExceptions();
			} catch (Throwable e) {
				online.mistylauncher.client.MistyClient.LOG.error("Resource reload failed", e);
			}
			this.onFinish.run();
			*///?}
			this.fadeOutStart = Util.getMillis();
			if (screen != null) {
				screen.init(this.minecraft, graphics.guiWidth(), graphics.guiHeight());
			}
		}
		if (fadeOut >= 2.0F) {
			Versions.setOverlay(null);
		}
		ci.cancel();
	}
}
