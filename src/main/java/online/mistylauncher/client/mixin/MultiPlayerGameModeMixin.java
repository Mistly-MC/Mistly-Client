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

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import online.mistylauncher.client.features.KillSound;
import online.mistylauncher.client.hud.Combo;
import online.mistylauncher.client.hud.Reach;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Each player the local player hits: its distance (Reach module), the combo (Combo module), the kill sound and the crystal optimizer. */
@Mixin(MultiPlayerGameMode.class)
abstract class MultiPlayerGameModeMixin {
	@Inject(method = "attack", at = @At("HEAD"))
	private void misty$attack(final Player player, final Entity target, final CallbackInfo ci) {
		Reach.attacked(player, target);
		Combo.attacked(player, target);
		KillSound.attacked(player, target);
	}

	// once the attack went to the server: the crystal optimizer takes the crystal away on screen
	@Inject(method = "attack", at = @At("TAIL"))
	private void misty$attacked(final Player player, final Entity target, final CallbackInfo ci) {
		online.mistylauncher.client.features.CrystalOptimizer.attacked(player, target);
	}
}
