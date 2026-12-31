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
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.util.Mth;
import net.minecraft.Util;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.menu.MistyLoading;
import online.mistylauncher.client.menu.MistyTitle;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mistly's loading screen, instead of Mojang's red one. The game's own logic is kept as it is (what
 * ends the loading, the screen underneath during the fades). When the game starts, the main menu
 * takes over from it at once: the logo moves to its place in the menu. The later loadings (a resource pack, a
 * language…) come and leave over the screen. With the Mistly main menu turned off, the game's screen
 * stays.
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
	private long fadeOutStart;
	@Shadow
	private long fadeInStart;
	@Unique
	private boolean misty$started;

	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void misty$extract(final int mouseX, final int mouseY, final float a, final CallbackInfo ci) { GuiGraphics graphics = new GuiGraphics();
		boolean starts = !this.misty$started;
		this.misty$started = true;
		if (starts && this.fadeIn) {
			MistyLoading.reloaded();
		}
		if (!MistyClient.config().customMenu) {
			return;
		}
		ci.cancel();
		long now = Util.getMillis();
		if (starts) {
			this.fadeInStart = this.fadeIn ? now : -1L;
			MistyLoading.start(!this.fadeIn);
			online.mistylauncher.client.compat.WindowIcon.set();
		}
		Screen screen = Versions.screen();
		if (!this.fadeIn && screen instanceof TitleScreen && MistyLoading.ready()) {
			MistyTitle.dive();
			Versions.setOverlay(null);
			screen.render(0, 0, a);
			return;
		}

		float in = this.fadeIn ? (now - this.fadeInStart) / 500.0F : 1.0F;
		float alpha = Mth.clamp(in, 0.15F, 1.0F) * MistyLoading.opacity();
		if (alpha < 1.0F && screen != null) {
			screen.render(0, 0, a);
		} else {
			Versions.extractDeferredSubtitles();
		}
		// the game says that the loading is over by starting its fade out
		MistyLoading.draw(graphics, this.reload.getActualProgress(), this.fadeOutStart > -1L, alpha);

		// the overlay ends the loading while drawn
		if (this.fadeOutStart == -1L && this.reload.isDone() && (!this.fadeIn || in >= 2.0F)) {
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
				MistyClient.LOG.error("Resource reload failed", e);
			}
			this.onFinish.run();
			*///?}
			this.fadeOutStart = Util.getMillis();
			Screen opened = Versions.screen();
			if (opened != null) {
				opened.init(this.minecraft, graphics.guiWidth(), graphics.guiHeight());
			}
		}
		if (alpha <= 0.0F) {
			Versions.setOverlay(null);
		}
	}
}
