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

package online.mistylauncher.legacy.features;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityEnderCrystal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import online.mistylauncher.legacy.Config;

/**
 * Crystal optimizer: an end crystal you hit disappears at once on your screen, without waiting for
 * the server, so the next one can be placed right away. Nothing is placed or hit for you; with
 * weakness your hit does not break it, so it stays.
 */
public final class CrystalOptimizer {
	private CrystalOptimizer() {
	}

	/** The local player just hit {@code target}. */
	public static void attacked(final EntityPlayer player, final Entity target) {
		if (!Config.get().crystalOptimizer || !(target instanceof EntityEnderCrystal) || player.isSpectator()) {
			return;
		}
		if (player.isPotionActive(MobEffects.WEAKNESS)) {
			return;
		}
		target.setDead();
	}
}
