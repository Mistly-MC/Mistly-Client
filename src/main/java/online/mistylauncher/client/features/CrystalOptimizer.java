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

package online.mistylauncher.client.features;

import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import online.mistylauncher.client.MistyClient;

/**
 * Crystal optimizer: an end crystal you hit disappears on your screen at once, instead of when
 * the server says it broke (a ping later), so the next one can be placed right away. Only the
 * crystal on your screen: nothing is placed or attacked for you, no cooldown is skipped.
 */
public final class CrystalOptimizer {
	private CrystalOptimizer() {
	}

	/** After you attacked {@code target} (the attack already went to the server). */
	public static void attacked(final Player player, final Entity target) {
		if (!MistyClient.config().crystalOptimizer || !(target instanceof EndCrystal) || player.isSpectator()) {
			return;
		}
		// with weakness a hit may not break it: the server keeps it, so it stays here too
		if (player.hasEffect(MobEffects.WEAKNESS)) {
			return;
		}
		//? if >=1.17 {
		target.discard();
		//?} else {
		/*target.remove();
		*///?}
	}
}
