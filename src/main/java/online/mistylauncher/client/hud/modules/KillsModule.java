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

package online.mistylauncher.client.hud.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.features.CubeCraftGame;
import online.mistylauncher.client.hud.TextModule;
import online.mistylauncher.client.view.Preview;

/**
 * Kills of the current CubeCraft game, in Lucky Islands, EggWars, BedWars, SkyWars, Pillars of
 * Fortune and FFA (see CubeCraftGame). Shown only while the player is in one of them: it stays
 * on, and comes back with the next game.
 */
public final class KillsModule extends TextModule {
	public KillsModule() {
		super("kills", new MistyConfig.Module(true, 3, 4, 100), 50);
	}

	/** Switched on in the CubeCraft options of the Server category, not in the HUD one. */
	@Override
	public boolean inHudCategory() {
		return false;
	}

	@Override
	public boolean available(final Minecraft minecraft) {
		return CubeCraftGame.countingKills();
	}

	@Override
	protected Component text(final Minecraft minecraft, final boolean preview) {
		int kills = CubeCraftGame.kills();
		return value(Integer.toString(preview && !this.available(minecraft) ? 4 : kills), kills == 1 ? "kill" : "kills");
	}

	@Override
	public Preview preview(final Sprites sprites) {
		return Preview.value(Preview.said(() -> CubeCraftGame.countingKills() ? CubeCraftGame.kills() : 4, Integer::toString), "kills");
	}
}
