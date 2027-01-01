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

package online.mistylauncher.legacy.features;

import java.io.File;
import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldProviderHell;
import online.mistylauncher.client.map.Waypoint;
import online.mistylauncher.client.map.Waypoints;
import online.mistylauncher.client.view.MarksView;
import online.mistylauncher.client.view.View;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.Keys;
import online.mistylauncher.legacy.compat.Painter;

/**
 * The waypoints in game: those of the world one is in, the key that adds one, the place of the last
 * death, and their marks in the world ({@link MarksView}).
 */
public final class Marks {
	private static final MarksView VIEW = new MarksView();
	private static float fov = 70.0F;
	private static float partial;
	/** The world they were last looked for in. */
	private static WeakReference<Object> last = new WeakReference<Object>(null);
	private static boolean dead;

	private Marks() {
	}

	/** The key that adds one, as it is written on it; null: none. */
	public static String keyName() {
		return Keys.named(Keys.WAYPOINT.getKeyCode());
	}

	/** The field of view the world is drawn with, from top to bottom, and how far between two ticks the frame is (EntityRendererMixin). */
	public static void seen(final float degrees, final float partialTicks) {
		fov = degrees;
		partial = partialTicks;
	}

	public static float partial() {
		return partial;
	}

	/** Its name as in the versions after: "minecraft:overworld". */
	public static String dimension(final WorldClient world) {
		return Waypoints.dimension(world.provider.dimensionId);
	}

	/** Under a ceiling: the top of the world says nothing of where one is. */
	public static boolean under(final WorldClient world) {
		return world.provider instanceof WorldProviderHell;
	}

	public static void tick(final Minecraft minecraft) {
		WorldClient world = minecraft.theWorld;
		EntityPlayer player = minecraft.thePlayer;
		boolean pressed = minecraft.currentScreen == null && Keys.WAYPOINT.isPressed();
		if (world == null || player == null) {
			if (Waypoints.there()) {
				Waypoints.enter(null);
				last.clear();
			}
			dead = false;
			return;
		}
		if (last.get() != world) {
			last = new WeakReference<Object>(world);
			Waypoints.enter(file(minecraft));
		}
		int x = MathHelper.floor_double(player.posX);
		int y = MathHelper.floor_double(player.boundingBox.minY);
		int z = MathHelper.floor_double(player.posZ);
		if (player.getHealth() <= 0.0F != dead) {
			dead = !dead;
			if (dead && Config.get().waypoints && Config.get().waypointDeath) {
				Waypoints.died(I18n.format("misty.waypoints.death"), x, y, z, dimension(world));
			}
		}
		if (pressed) {
			Waypoint added = Waypoints.add(I18n.format("misty.waypoints.new", "%s"), x, y, z, dimension(world));
			if (added != null) {
				on();
				minecraft.ingameGUI.func_110326_a(I18n.format("misty.waypoints.added", added.name), false);
			}
		}
	}

	/** One was added: they are shown from now on. */
	public static void on() {
		if (!Config.get().waypoints) {
			Config.get().waypoints = true;
			Config.save();
		}
	}

	private static File file(final Minecraft minecraft) {
		if (minecraft.isIntegratedServerRunning()) {
			return Waypoints.solo(new File(new File(minecraft.mcDataDir, "saves"), minecraft.getIntegratedServer().getFolderName()));
		}
		ServerData server = minecraft.func_147104_D();
		return Waypoints.server(new File(minecraft.mcDataDir, "config"), server == null ? null : server.serverIP);
	}

	/** Under the HUD. */
	public static void render(final Minecraft minecraft) {
		EntityLivingBase entity = minecraft.renderViewEntity;
		if (!Config.get().waypoints || Waypoints.all().isEmpty() || minecraft.theWorld == null || entity == null) {
			return;
		}
		Vec3 eye = ActiveRenderInfo.projectViewFromEntity(entity, partial);
		float yaw = entity.prevRotationYaw + (entity.rotationYaw - entity.prevRotationYaw) * partial;
		float pitch = entity.prevRotationPitch + (entity.rotationPitch - entity.prevRotationPitch) * partial;
		// seen from the front
		boolean front = minecraft.gameSettings.thirdPersonView == 2;
		VIEW.look(eye.xCoord, eye.yCoord, eye.zCoord, front ? yaw + 180.0F : yaw, front ? -pitch : pitch, fov);
		VIEW.draw(Painter.begin(), Waypoints.all(), dimension(minecraft.theWorld), Config.get().waypointBeam, View.clock());
		Painter.end();
	}
}
