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

package online.mistylauncher.legacy.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.I18n;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.view.WaypointsView;
import online.mistylauncher.legacy.features.Marks;

/** The waypoints of the world one is in ({@link WaypointsView}). */
public final class WaypointsScreen extends ViewScreen implements WaypointsView.Game {
	private static final WaypointsView VIEW = new WaypointsView();

	public WaypointsScreen(final GuiScreen parent) {
		super(parent, VIEW);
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
		return I18n.format(key, with);
	}

	@Override
	public String place() {
		Minecraft minecraft = Minecraft.getMinecraft();
		if (minecraft.isIntegratedServerRunning()) {
			return minecraft.getIntegratedServer().getWorldName();
		}
		ServerData server = minecraft.func_147104_D();
		return server == null ? "" : server.serverIP;
	}

	@Override
	public double x() {
		return Minecraft.getMinecraft().thePlayer.posX;
	}

	@Override
	public double y() {
		return Minecraft.getMinecraft().thePlayer.boundingBox.minY;
	}

	@Override
	public double z() {
		return Minecraft.getMinecraft().thePlayer.posZ;
	}

	@Override
	public String dimension() {
		return Marks.dimension(Minecraft.getMinecraft().theWorld);
	}

	@Override
	public String key() {
		return Marks.keyName();
	}

	@Override
	public void copy(final String text) {
		GuiScreen.setClipboardString(text);
	}

	@Override
	public void added() {
		Marks.on();
	}

	@Override
	public void out() {
		this.back();
	}

	@Override
	public void quit() {
		Minecraft.getMinecraft().displayGuiScreen(null);
	}
}
