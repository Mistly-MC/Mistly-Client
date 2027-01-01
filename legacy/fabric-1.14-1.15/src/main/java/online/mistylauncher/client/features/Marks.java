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

package online.mistylauncher.client.features;

import java.io.File;
import java.lang.ref.WeakReference;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.GuiGraphics;
import online.mistylauncher.client.compat.Painter;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.map.Waypoint;
import online.mistylauncher.client.map.Waypoints;
import online.mistylauncher.client.view.MarksView;
import online.mistylauncher.client.view.View;
import org.jspecify.annotations.Nullable;

/**
 * The waypoints in game: those of the world one is in, the key that adds one, the place of the last
 * death, and their marks in the world ({@link MarksView}).
 */
public final class Marks {
	private static final MarksView VIEW = new MarksView();
	private static KeyMapping key;
	private static float fov = 70.0F;
	/** The world they were last looked for in. */
	private static WeakReference<Object> world = new WeakReference<>(null);
	private static boolean dead;

	private Marks() {
	}

	public static void bind(final KeyMapping mapping) {
		key = mapping;
	}

	/** The key that adds one, as it is written on it; null: none. */
	public static @Nullable String keyName() {
		return key.isUnbound() ? null : Versions.keyName(key);
	}

	/** The field of view the world is drawn with, from top to bottom (CameraMixin). */
	public static void fov(final float degrees) {
		fov = degrees;
	}

	/** The name of the dimension, "minecraft:overworld". */
	public static String dimension(final ClientLevel level) {
		return net.minecraft.world.level.dimension.DimensionType.getName(level.getDimension().getType()).toString();
	}

	/** How far between two ticks the frame is. */
	public static float partial(final Minecraft minecraft) {
		return minecraft.getFrameTime();
	}

	public static void tick(final Minecraft minecraft) {
		ClientLevel level = minecraft.level;
		LocalPlayer player = minecraft.player;
		if (level == null || player == null) {
			if (Waypoints.there()) {
				Waypoints.enter(null);
				world.clear();
			}
			dead = false;
			while (key.consumeClick()) {
				// out of a world
			}
			return;
		}
		if (world.get() != level) {
			world = new WeakReference<>(level);
			Waypoints.enter(file(minecraft));
		}
		if ((player.getHealth() <= 0.0F) != dead) {
			dead = !dead;
			if (dead && MistyClient.config().waypoints && MistyClient.config().waypointDeath) {
				Waypoints.died(new net.minecraft.network.chat.TranslatableComponent("misty.waypoints.death").getString(), Mth.floor(player.getX()), Mth.floor(player.getY()), Mth.floor(player.getZ()), dimension(level));
			}
		}
		while (key.consumeClick()) {
			Waypoint added = Waypoints.add(new net.minecraft.network.chat.TranslatableComponent("misty.waypoints.new", "%s").getString(), Mth.floor(player.getX()), Mth.floor(player.getY()), Mth.floor(player.getZ()), dimension(level));
			if (added != null) {
				on();
				Versions.overlayMessage(new net.minecraft.network.chat.TranslatableComponent("misty.waypoints.added", added.name));
			}
		}
	}

	/** One was added: they are shown from now on. */
	public static void on() {
		if (!MistyClient.config().waypoints) {
			MistyClient.config().waypoints = true;
			MistyClient.config().save();
		}
	}

	private static File file(final Minecraft minecraft) {
		if (minecraft.getSingleplayerServer() != null) {
			return Waypoints.solo(minecraft.getLevelSource().getBaseDir().resolve(minecraft.getSingleplayerServer().getLevelIdName()).toFile());
		}
		ServerData server = minecraft.getCurrentServer();
		return Waypoints.server(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().toFile(), server == null ? null : server.ip);
	}

	/** Under the HUD. */
	public static void render(final GuiGraphics graphics, final Minecraft minecraft) {
		if (!MistyClient.config().waypoints || Waypoints.all().isEmpty() || minecraft.level == null || minecraft.player == null) {
			return;
		}
		Camera camera = minecraft.gameRenderer.getMainCamera();
		Vec3 eye = camera.getPosition();
		VIEW.look(eye.x, eye.y, eye.z, camera.getYRot(), camera.getXRot(), fov);
		VIEW.draw(Painter.begin(graphics), Waypoints.all(), dimension(minecraft.level), MistyClient.config().waypointBeam, View.clock());
		Painter.end();
	}
}
