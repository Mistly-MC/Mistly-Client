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


import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import online.mistylauncher.client.compat.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.Objective;
import online.mistylauncher.client.hud.HudManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The HUD before 1.20.5, all in one method: the Misty HUD just before the chat (so under it and the
// player list), the sidebar, the hunger bar (in the player's health) and the effects
@Mixin(Gui.class)
abstract class HudMixin {
	@Shadow
	@Final
	private Minecraft minecraft;
	@Shadow
	private int screenWidth;
	@Shadow
	private int screenHeight;

	@Shadow
	protected abstract Player getCameraPlayer();

	@Inject(method = "render", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/components/ChatComponent;render(I)V"))
	private void misty$hud(final float partialTick, final CallbackInfo ci) { GuiGraphics graphics = new GuiGraphics();
		// before 1.19 the chat is moved down to its place before being drawn: the HUD moved back up
		graphics.pose().pushPose();
		graphics.pose().translate(0.0, -(this.screenHeight - 48), 0.0);
		HudManager.render(graphics, this.minecraft);
		graphics.pose().popPose();
	}

	// the leaderboard on the right hidden from the HUD category; the mod still reads it
	@Inject(method = "displayScoreboardSidebar", at = @At("HEAD"), cancellable = true)
	private void misty$scoreboard(final Objective objective, final CallbackInfo ci) { GuiGraphics graphics = new GuiGraphics();
		if (online.mistylauncher.client.MistyClient.config().hideScoreboard || HudManager.replacesScoreboard()) {
			ci.cancel();
		}
	}

	// the Saturation module, once the game drew the player's health and hunger (no hunger bar on a mount)
	@Inject(method = "renderPlayerHealth", at = @At("TAIL"))
	private void misty$saturation(final CallbackInfo ci) { GuiGraphics graphics = new GuiGraphics();
		Player player = this.getCameraPlayer();
		if (player != null && !(player.getVehicle() instanceof LivingEntity)) {
			online.mistylauncher.client.hud.modules.SaturationModule.overlay(graphics, player, this.screenHeight - 39, this.screenWidth / 2 + 91);
		}
	}

	// the Effects module replaces the game's effect icons at the top right
	@Inject(method = "renderEffects", at = @At("HEAD"), cancellable = true)
	private void misty$effects(final CallbackInfo ci) { GuiGraphics graphics = new GuiGraphics();
		if (HudManager.hidesGameEffects()) {
			ci.cancel();
		}
	}
}
