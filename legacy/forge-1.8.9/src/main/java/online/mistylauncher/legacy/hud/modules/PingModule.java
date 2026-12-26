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

import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetworkPlayerInfo;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.view.Preview;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.hud.TextModule;
import online.mistylauncher.legacy.ui.Ui;

/** Your ping on the server, coloured by latency (not shown in single player): the player list's, else measured (see StatusPing). */
public final class PingModule extends TextModule {
	private static final String COLOR = "color";

	public PingModule() {
		super("ping", new Config.Module(true, 0, 4, 20), 50);
	}

	@Override
	public List<Setting> settings() {
		return Collections.singletonList(new Setting(COLOR, true));
	}

	/** Milliseconds, negative when unknown. */
	private static int ping(final Minecraft minecraft) {
		if (minecraft.thePlayer == null || minecraft.getNetHandler() == null || minecraft.isSingleplayer()) {
			return -1;
		}
		// your line of the player list: by uuid, else by name (a cracked server gives you another uuid)
		NetworkPlayerInfo info = minecraft.getNetHandler().getPlayerInfo(minecraft.thePlayer.getUniqueID());
		if (info == null) {
			info = minecraft.getNetHandler().getPlayerInfo(minecraft.thePlayer.getName());
		}
		if (info != null && info.getResponseTime() > 0) {
			return info.getResponseTime();
		}
		// not there, or not known yet: measured by the mod as the server list does (0 until then)
		net.minecraft.client.multiplayer.ServerData server = minecraft.getCurrentServerData();
		return server == null ? 0 : Math.max(0, online.mistylauncher.legacy.hud.StatusPing.ping(server.serverIP));
	}

	private static int shown(final Minecraft minecraft, final boolean preview) {
		int ms = ping(minecraft);
		// the editor shows a typical value while not connected
		return ms <= 0 && preview ? 42 : Math.max(0, ms);
	}

	@Override
	public boolean available(final Minecraft minecraft) {
		return ping(minecraft) >= 0;
	}

	@Override
	protected String value(final Minecraft minecraft, final boolean preview) {
		return Integer.toString(shown(minecraft, preview));
	}

	@Override
	protected String unit() {
		return "ms";
	}

	/** Green when the connection is good, then yellow, orange and red as the ping grows. */
	@Override
	protected int valueColor(final Minecraft minecraft, final boolean preview) {
		int ms = shown(minecraft, preview);
		if (!this.setting(COLOR) || ms <= 0) {
			return Ui.TEXT;
		}
		return 0xFF000000 | (ms < 80 ? 0x55E07A : ms < 150 ? 0xE8D44D : ms < 250 ? 0xF2994A : 0xEB5757);
	}

	@Override
	public Preview preview(final Sprites sprites) {
		Minecraft minecraft = Minecraft.getMinecraft();
		return Preview.value(Preview.said(() -> shown(minecraft, true), Integer::toString), "ms").tint(() -> this.valueColor(minecraft, true));
	}
}
