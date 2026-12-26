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
import online.mistylauncher.legacy.features.Clicks;
import online.mistylauncher.legacy.hud.TextModule;

/** Clicks per second, left | right. */
public final class CpsModule extends TextModule {
	public CpsModule() {
		super("cps", new Config.Module(true, 3, 4, 46), 58);
	}

	@Override
	protected String value(final Minecraft minecraft, final boolean preview) {
		return Clicks.left() + " | " + Clicks.right();
	}

	@Override
	protected String unit() {
		return "CPS";
	}

	@Override
	public Preview preview(final Sprites sprites) {
		return Preview.clicks(Preview.said(Clicks::left, Integer::toString), Preview.said(Clicks::right, Integer::toString), "CPS");
	}
}
