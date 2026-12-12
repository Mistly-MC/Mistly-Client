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

package online.mistylauncher.client.hud;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Distance of the last player the local player hit, for the Reach module. */
public final class Reach {
	/** In blocks, from the eyes to the nearest point of the target's hitbox; negative: no hit yet. */
	private static double last = -1.0;

	private Reach() {
	}

	/** The local player attacks {@code target} (called before the attack packet is sent). */
	public static void attacked(final Player player, final Entity target) {
		if (target instanceof Player && target != player) {
			last = Math.sqrt(online.mistylauncher.client.compat.Versions.distanceToSqr(target.getBoundingBox(), player.getEyePosition(1.0F)));
		}
	}

	public static double last() {
		return last;
	}
}
