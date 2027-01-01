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

package online.mistylauncher.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.features.Marks;
import online.mistylauncher.client.view.WaypointsView;
import org.jspecify.annotations.Nullable;

/** The waypoints of the world one is in ({@link WaypointsView}). */
public final class WaypointsScreen extends ViewScreen implements WaypointsView.Game {
	private static final WaypointsView VIEW = new WaypointsView();

	public WaypointsScreen(final @Nullable Screen parent) {
		super(new net.minecraft.network.chat.TranslatableComponent("misty.waypoints.title"), parent, VIEW);
	}

	@Override
	protected void fill() {
		VIEW.open(this, this::changed);
	}

	@Override
	protected void draw(final Canvas canvas, final float time, final float mouseX, final float mouseY) {
		VIEW.draw(canvas, time, mouseX, mouseY);
	}

	@Override
	public String text(final String key, final Object... with) {
		return new net.minecraft.network.chat.TranslatableComponent(key, with).getString();
	}

	@Override
	public String place() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.getSingleplayerServer() != null) {
			return minecraft.getSingleplayerServer().getLevelName();
		}
		ServerData server = minecraft.getCurrentServer();
		return server == null ? "" : server.ip;
	}

	@Override
	public double x() {
		LocalPlayer player = Minecraft.getInstance().player;
		return player.getX();
	}

	@Override
	public double y() {
		LocalPlayer player = Minecraft.getInstance().player;
		return player.getY();
	}

	@Override
	public double z() {
		LocalPlayer player = Minecraft.getInstance().player;
		return player.getZ();
	}

	@Override
	public String dimension() {
		return Marks.dimension(Minecraft.getInstance().level);
	}

	@Override
	public @Nullable String key() {
		return Marks.keyName();
	}

	@Override
	public void copy(final String text) {
		Minecraft.getInstance().keyboardHandler.setClipboard(text);
	}

	@Override
	public void added() {
		Marks.on();
	}

	@Override
	public void out() {
		this.onClose();
	}

	@Override
	public void quit() {
		Versions.setScreen(null);
	}
}
