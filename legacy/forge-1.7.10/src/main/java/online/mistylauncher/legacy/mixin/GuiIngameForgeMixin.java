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

import net.minecraftforge.client.GuiIngameForge;
import online.mistylauncher.legacy.Events;
import online.mistylauncher.legacy.net.Badge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The HUD (Forge draws the game's): the Mistly HUD over it, the badges in the player list, the saturation. */
@Mixin(GuiIngameForge.class)
abstract class GuiIngameForgeMixin {
	@Inject(method = "renderGameOverlay", at = @At("HEAD"))
	private void misty$before(final float partialTicks, final boolean screen, final int mouseX, final int mouseY, final CallbackInfo ci) {
		Events.hudBefore();
	}

	@Inject(method = "renderGameOverlay", at = @At("TAIL"))
	private void misty$after(final float partialTicks, final boolean screen, final int mouseX, final int mouseY, final CallbackInfo ci) {
		Events.hudAfter();
	}

	// Forge's own methods: their names are not the game's obfuscated ones
	// the names of the player list (the first text drawn for each line): the cloud before the Mistly players'
	@ModifyArg(method = "renderPlayerList", index = 0, remap = false, at = @At(value = "INVOKE", remap = true,
		target = "Lnet/minecraft/client/gui/FontRenderer;drawStringWithShadow(Ljava/lang/String;III)I", ordinal = 0))
	private String misty$listName(final String line) {
		return Badge.listLine(line);
	}

	// Network Bars: the bars of the player list are drawn from the game's icons, the first texture it binds
	@ModifyArg(method = "renderPlayerList", index = 0, remap = false, at = @At(value = "INVOKE", remap = true,
		target = "Lnet/minecraft/client/renderer/texture/TextureManager;bindTexture(Lnet/minecraft/util/ResourceLocation;)V", ordinal = 0))
	private net.minecraft.util.ResourceLocation misty$bars(final net.minecraft.util.ResourceLocation icons) {
		return online.mistylauncher.legacy.features.NetworkBars.icons(icons);
	}

	@Inject(method = "renderFood", at = @At("TAIL"), remap = false)
	private void misty$food(final int width, final int height, final CallbackInfo ci) {
		Events.food(width, height);
	}
}
