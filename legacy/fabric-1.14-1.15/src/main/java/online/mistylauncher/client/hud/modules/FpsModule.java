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
import online.mistylauncher.client.hud.TextModule;
import online.mistylauncher.client.view.Preview;

public final class FpsModule extends TextModule {
	public FpsModule() {
		super("fps", new MistyConfig.Module(true, 0, 4, 4), 50);
	}

	@Override
	protected Component text(final Minecraft minecraft, final boolean preview) {
		return value(Integer.toString(online.mistylauncher.client.compat.Versions.fps()), "FPS");
	}

	@Override
	public Preview preview(final Sprites sprites) {
		Minecraft minecraft = Minecraft.getInstance();
		return Preview.value(Preview.said(() -> online.mistylauncher.client.compat.Versions.fps(), Integer::toString), "FPS");
	}
}
