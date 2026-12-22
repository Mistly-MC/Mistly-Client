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

import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import online.mistylauncher.legacy.Events;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The local player hits something: reach, combo, kill sound, hit particles, crystal optimizer. */
@Mixin(PlayerControllerMP.class)
abstract class PlayerControllerMPMixin {
	@Inject(method = "attackEntity", at = @At("HEAD"))
	private void misty$attack(final EntityPlayer player, final Entity target, final CallbackInfo ci) {
		Events.attack(player, target);
	}

	@Inject(method = "attackEntity", at = @At("TAIL"))
	private void misty$crystal(final EntityPlayer player, final Entity target, final CallbackInfo ci) {
		online.mistylauncher.legacy.features.CrystalOptimizer.attacked(player, target);
	}
}
