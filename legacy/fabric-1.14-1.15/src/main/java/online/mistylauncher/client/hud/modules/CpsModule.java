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
import online.mistylauncher.client.hud.Clicks;
import online.mistylauncher.client.hud.TextModule;
import online.mistylauncher.client.view.Preview;

/** Clicks per second: left | right. */
public final class CpsModule extends TextModule {
	public CpsModule() {
		super("cps", new MistyConfig.Module(true, 3, 4, 46), 58);
	}

	@Override
	protected Component text(final Minecraft minecraft, final boolean preview) {
		return value(Clicks.left() + " | " + Clicks.right(), "CPS");
	}

	@Override
	public Preview preview(final Sprites sprites) {
		return Preview.clicks(Preview.said(Clicks::left, Integer::toString), Preview.said(Clicks::right, Integer::toString), "CPS");
	}
}
