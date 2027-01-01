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

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.compat.GameItems;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.features.Marks;
import online.mistylauncher.client.map.Waypoint;
import online.mistylauncher.client.view.Field;
import online.mistylauncher.client.view.Spot;
import online.mistylauncher.client.view.WaypointsView;
import org.jspecify.annotations.Nullable;

/** The waypoints of the world one is in ({@link WaypointsView}). */
public final class WaypointsScreen extends ViewScreen implements WaypointsView.Game {
	private static final WaypointsView VIEW = new WaypointsView();
	/** The text box the keyboard goes to, once it is there. */
	private @Nullable Spot wanted;

	public WaypointsScreen(final @Nullable Screen parent) {
		super(Component.translatable("misty.waypoints.title"), parent, VIEW);
	}

	@Override
	protected void fill() {
		VIEW.open(this, this::changed);
	}

	@Override
	protected void draw(final Canvas canvas, final float time, final float mouseX, final float mouseY) {
		if (this.wanted != null) {
			this.spots.focus(this, this.wanted);
			this.wanted = null;
		}
		VIEW.draw(canvas, time, mouseX, mouseY);
	}

	//? if >=1.21.9 {
	@Override
	public boolean keyPressed(final net.minecraft.client.input.KeyEvent event) {
		if (this.spots.writing() && (event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN || event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_NUMPADENTER) && VIEW.enterKey()) {
			return true;
		}
		return super.keyPressed(event);
	}
	//?} else {
	/*@Override
	public boolean keyPressed(final int keyCode, final int scanCode, final int modifiers) {
		if (this.spots.writing() && (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER || keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER) && VIEW.enterKey()) {
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}
	*///?}

	private static LocalPlayer player() {
		return Minecraft.getInstance().player;
	}

	@Override
	public String text(final String key, final Object... with) {
		return Component.translatable(key, with).getString();
	}

	@Override
	public String place() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.getSingleplayerServer() != null) {
			return minecraft.getSingleplayerServer().getWorldData().getLevelName();
		}
		ServerData server = minecraft.getCurrentServer();
		return server == null ? "" : server.ip;
	}

	@Override
	public double x() {
		return player().getX();
	}

	@Override
	public double y() {
		return player().getY();
	}

	@Override
	public double z() {
		return player().getZ();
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
	public @Nullable String openKey() {
		return Marks.openKeyName();
	}

	@Override
	public List<String> items() {
		return GameItems.all();
	}

	@Override
	public String named(final String item) {
		return GameItems.name(item);
	}

	@Override
	public void write(final Field field) {
		this.wanted = field;
	}

	@Override
	public void paint(final Waypoint point) {
		VIEW.enter();
		Marks.paint(this, point);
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
