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

import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.client.GuiIngameForge;
import online.mistylauncher.legacy.Events;
import online.mistylauncher.legacy.hud.modules.BossBarModule;
import online.mistylauncher.legacy.net.Badge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The HUD (Forge draws the game's): the Mistly HUD over it, the badges in the player list, the saturation. */
@Mixin(GuiIngameForge.class)
abstract class GuiIngameForgeMixin {
	@Unique
	private boolean misty$moved;

	@Inject(method = "renderGameOverlay", at = @At("HEAD"))
	private void misty$before(final float partialTicks, final CallbackInfo ci) {
		Events.hudBefore();
	}

	@Inject(method = "renderGameOverlay", at = @At("TAIL"))
	private void misty$after(final float partialTicks, final CallbackInfo ci) {
		Events.hudAfter();
	}

	// Forge's own methods: their names are not the game's obfuscated ones
	@Inject(method = "renderPlayerList", at = @At("HEAD"), remap = false)
	private void misty$listBefore(final int width, final int height, final CallbackInfo ci) {
		Badge.beforePlayerList();
	}

	// each way out: a mod can stop the list, and the names must be given back all the same
	@Inject(method = "renderPlayerList", at = @At("RETURN"), remap = false)
	private void misty$listAfter(final int width, final int height, final CallbackInfo ci) {
		Badge.afterPlayerList();
	}

	@Inject(method = "renderFood", at = @At("TAIL"), remap = false)
	private void misty$food(final int width, final int height, final CallbackInfo ci) {
		Events.food(width, height);
	}

	// the bar of the boss where the player wants it: the game's method, that Forge overrides, under both its names
	@Inject(method = { "renderBossHealth", "func_73828_d" }, at = @At("HEAD"), remap = false, cancellable = true)
	private void misty$bossBar(final CallbackInfo ci) {
		if (BossBarModule.hidden()) {
			ci.cancel();
			return;
		}
		this.misty$moved = BossBarModule.place(1);
		if (this.misty$moved) {
			GlStateManager.pushMatrix();
			GlStateManager.translate(BossBarModule.x(), BossBarModule.y(), 0.0F);
			GlStateManager.scale(BossBarModule.size(), BossBarModule.size(), 1.0F);
		}
	}

	@Inject(method = { "renderBossHealth", "func_73828_d" }, at = @At("RETURN"), remap = false)
	private void misty$bossBarMoved(final CallbackInfo ci) {
		if (this.misty$moved) {
			this.misty$moved = false;
			GlStateManager.popMatrix();
		}
	}
}
