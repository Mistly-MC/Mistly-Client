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

package online.mistylauncher.legacy.hud.modules;

import net.minecraft.client.Minecraft;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.view.Preview;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.hud.TextModule;

/** Frames per second. */
public final class FpsModule extends TextModule {
	public FpsModule() {
		super("fps", new Config.Module(true, 0, 4, 4), 50);
	}

	@Override
	protected String value(final Minecraft minecraft, final boolean preview) {
		return Integer.toString(Minecraft.getDebugFPS());
	}

	@Override
	protected String unit() {
		return "FPS";
	}

	@Override
	public Preview preview(final Sprites sprites) {
		return Preview.value(Preview.said(Minecraft::getDebugFPS, Integer::toString), "FPS");
	}
}
