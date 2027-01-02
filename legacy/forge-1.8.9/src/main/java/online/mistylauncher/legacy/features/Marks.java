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
import java.util.Arrays;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldProviderHell;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.map.Tint;
import online.mistylauncher.client.map.Waypoint;
import online.mistylauncher.client.map.Waypoints;
import online.mistylauncher.client.view.LyricsView;
import online.mistylauncher.client.view.MarksView;
import online.mistylauncher.client.view.PaintView;
import online.mistylauncher.client.view.View;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.Keys;
import online.mistylauncher.legacy.compat.Painter;
import online.mistylauncher.legacy.ui.WaypointsScreen;
import org.lwjgl.input.Keyboard;

/**
 * The waypoints in game: those of the world one is in, the key that adds one, the place of the last
 * death, and their marks in the world ({@link MarksView}).
 */
public final class Marks {
	private static final MarksView VIEW = new MarksView();
	private static final PaintView BAR = new PaintView();
	private static final Tint TINT = new Tint();
	/** How far a block can be chosen from, in blocks. */
	private static final double REACH = 32.0;
	private static float fov = 70.0F;
	private static float partial;
	/** The world they were last looked for in. */
	private static WeakReference<Object> last = new WeakReference<Object>(null);
	private static boolean dead;
	/** The point whose blocks are being chosen, and the page it was asked from; null: none. */
	private static Waypoint painted;
	private static WaypointsScreen from;
	/** The block under the crosshair then. */
	private static boolean aimed;
	private static int aimedX;
	private static int aimedY;
	private static int aimedZ;
	/** The mouse button that is held: 0 colours, 1 removes; under 0: none. */
	private static int held = -1;

	private Marks() {
	}

	/** The key that adds one, as it is written on it; null: none. */
	public static String keyName() {
		return Keys.named(Keys.WAYPOINT.getKeyCode());
	}

	/** The one that opens their page. */
	public static String openKeyName() {
		return Keys.named(Keys.WAYPOINTS.getKeyCode());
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
		return Waypoints.dimension(world.provider.getDimensionId());
	}

	/** Under a ceiling: the top of the world says nothing of where one is. */
	public static boolean under(final WorldClient world) {
		return world.provider instanceof WorldProviderHell;
	}

	public static void tick(final Minecraft minecraft) {
		WorldClient world = minecraft.theWorld;
		EntityPlayer player = minecraft.thePlayer;
		boolean pressed = minecraft.currentScreen == null && Keys.WAYPOINT.isPressed();
		boolean open = minecraft.currentScreen == null && Keys.WAYPOINTS.isPressed();
		if (world == null || player == null) {
			if (Waypoints.there()) {
				Waypoints.enter(null);
				last.clear();
				TINT.tick(null, "", 0.0, 0.0, 0.0, SHAPES);
			}
			dead = false;
			painted = null;
			return;
		}
		if (last.get() != world) {
			last = new WeakReference<Object>(world);
			Waypoints.enter(file(minecraft));
		}
		int x = MathHelper.floor_double(player.posX);
		int y = MathHelper.floor_double(player.posY);
		int z = MathHelper.floor_double(player.posZ);
		if (player.getHealth() <= 0.0F != dead) {
			dead = !dead;
			if (dead && Config.get().waypoints && Config.get().waypointDeath) {
				Waypoints.died(I18n.format("misty.waypoints.death"), x, y, z, dimension(world));
			}
		}
		if (painted != null && (dead || !Waypoints.all().contains(painted) || !painted.dimension.equals(dimension(world)))) {
			done(false);
		}
		TINT.tick(Config.get().waypoints ? Waypoints.all() : null, dimension(world), player.posX, player.posY, player.posZ, SHAPES);
		if (open && painted == null) {
			minecraft.displayGuiScreen(new WaypointsScreen(null));
		}
		if (pressed) {
			Waypoint added = Waypoints.add(I18n.format("misty.waypoints.new", "%s"), x, y, z, dimension(world));
			if (added != null) {
				on();
				minecraft.ingameGUI.setRecordPlaying(I18n.format("misty.waypoints.added", added.name), false);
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
		ServerData server = minecraft.getCurrentServerData();
		return Waypoints.server(new File(minecraft.mcDataDir, "config"), server == null ? null : server.serverIP);
	}

	// ── its coloured blocks ──

	private static final Tint.Shapes SHAPES = new Tint.Shapes() {
		private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

		@Override
		public boolean box(final int x, final int y, final int z, final float[] box) {
			WorldClient world = Minecraft.getMinecraft().theWorld;
			if (world == null || world.getChunkFromChunkCoords(x >> 4, z >> 4).isEmpty()) {
				return false;
			}
			this.pos.set(x, y, z);
			Block block = world.getBlockState(this.pos).getBlock();
			if (block.getMaterial() == Material.air) {
				whole(box);
				return true;
			}
			block.setBlockBoundsBasedOnState(world, this.pos);
			AxisAlignedBB bounds = block.getSelectedBoundingBox(world, this.pos);
			if (bounds == null) {
				whole(box);
				return true;
			}
			box[0] = (float)(bounds.minX - x);
			box[1] = (float)(bounds.minY - y);
			box[2] = (float)(bounds.minZ - z);
			box[3] = (float)(bounds.maxX - x);
			box[4] = (float)(bounds.maxY - y);
			box[5] = (float)(bounds.maxZ - z);
			return true;
		}

		private void whole(final float[] box) {
			Arrays.fill(box, 0, 3, 0.0F);
			Arrays.fill(box, 3, 6, 1.0F);
		}

		@Override
		public boolean solid(final int x, final int y, final int z) {
			WorldClient world = Minecraft.getMinecraft().theWorld;
			return world != null && world.getBlockState(this.pos.set(x, y, z)).getBlock().isOpaqueCube();
		}
	};

	/** The mouse while one chooses them: Forge asks before the game gets it. The game's own keys come after. */
	public static final class Input {
		@SubscribeEvent
		public void mouse(final MouseEvent event) {
			if (event.button >= 0 && click(event.button, event.buttonstate)) {
				event.setCanceled(true);
			}
		}

		@SubscribeEvent
		public void key(final InputEvent.KeyInputEvent event) {
			if (Keyboard.getEventKeyState() && (Keyboard.getEventKey() == Keyboard.KEY_RETURN || Keyboard.getEventKey() == Keyboard.KEY_NUMPADENTER) && painting()) {
				done(true);
			}
		}
	}

	/** To the game, to choose the blocks of this point: the left button colours the one under the crosshair, the right one removes it. */
	public static void paint(final WaypointsScreen screen, final Waypoint point) {
		painted = point;
		from = screen;
		held = -1;
		aimed = false;
		point.shown = true;
		on();
		BAR.start(screen, point);
		Minecraft.getMinecraft().displayGuiScreen(null);
	}

	/** They are chosen: {@code back} to the page. */
	private static void done(final boolean back) {
		WaypointsScreen screen = from;
		painted = null;
		from = null;
		TINT.aimAtNothing();
		Waypoints.save();
		if (back) {
			Minecraft.getMinecraft().displayGuiScreen(screen);
		}
	}

	private static boolean painting() {
		return painted != null && Minecraft.getMinecraft().currentScreen == null;
	}

	/** Escape, in place of the pause menu (MinecraftMixin); true: it was for this. */
	public static boolean escape() {
		// the game also opens its menu when its window is left
		if (!painting() || !Keyboard.isKeyDown(Keyboard.KEY_ESCAPE)) {
			return false;
		}
		done(true);
		return true;
	}

	/** A button of the mouse, before the game gets it; true: it was for this. */
	private static boolean click(final int button, final boolean down) {
		if (!down) {
			held = -1;
			return false;
		}
		if (!painting() || button > 1) {
			return false;
		}
		held = button;
		brush();
		return true;
	}

	/** While the button is held: each block the crosshair goes over. */
	private static void brush() {
		if (held < 0 || !aimed || painted == null) {
			return;
		}
		if (held == 0 ? painted.paint(aimedX, aimedY, aimedZ) : painted.wipe(aimedX, aimedY, aimedZ)) {
			Waypoints.changed();
		}
	}

	/** In each frame, while the world is drawn: what is under the crosshair; true when there are blocks to draw ({@link #tint}). */
	static boolean aim(final Minecraft minecraft) {
		Entity entity = minecraft.getRenderViewEntity();
		aimed = false;
		if (painting() && entity != null) {
			MovingObjectPosition hit = entity.rayTrace(REACH, partial);
			if (hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
				aimed = true;
				aimedX = hit.getBlockPos().getX();
				aimedY = hit.getBlockPos().getY();
				aimedZ = hit.getBlockPos().getZ();
			}
		}
		if (aimed) {
			TINT.aim(aimedX, aimedY, aimedZ, SHAPES);
			brush();
		} else {
			TINT.aimAtNothing();
		}
		return TINT.any();
	}

	/** Draws them, where the game draws from there (WorldLines). */
	static void tint(final Entity entity, final double x, final double y, final double z) {
		Vec3 eye = ActiveRenderInfo.projectViewFromEntity(entity, partial);
		int count = TINT.draw(eye.xCoord, eye.yCoord, eye.zCoord);
		if (count == 0) {
			return;
		}
		double toX = eye.xCoord - x;
		double toY = eye.yCoord - y;
		double toZ = eye.zCoord - z;
		WorldRenderer to = Tessellator.getInstance().getWorldRenderer();
		to.begin(7, DefaultVertexFormats.POSITION_COLOR);
		float[] at = TINT.corners;
		for (int i = 0; i < count; i++) {
			int color = TINT.colors[i];
			for (int corner = i * 12; corner < i * 12 + 12; corner += 3) {
				to.pos(toX + at[corner], toY + at[corner + 1], toZ + at[corner + 2]).color(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, color >>> 24).endVertex();
			}
		}
		Tessellator.getInstance().draw();
	}

	/** Where one looks, for the words that are in the world. */
	public static void look(final Minecraft minecraft, final LyricsView view) {
		Entity entity = minecraft.getRenderViewEntity();
		if (entity != null) {
			float yaw = entity.prevRotationYaw + (entity.rotationYaw - entity.prevRotationYaw) * partial;
			float pitch = entity.prevRotationPitch + (entity.rotationPitch - entity.prevRotationPitch) * partial;
			boolean front = minecraft.gameSettings.thirdPersonView == 2;
			view.look(front ? yaw + 180.0F : yaw, front ? -pitch : pitch, fov);
		}
	}

	/** Under the HUD. */
	public static void render(final Minecraft minecraft) {
		Entity entity = minecraft.getRenderViewEntity();
		if (!Config.get().waypoints || Waypoints.all().isEmpty() || minecraft.theWorld == null || entity == null) {
			return;
		}
		if (painted != null) {
			// over the bar of the game, whatever its "GUI Scale"
			Canvas canvas = Painter.begin();
			BAR.draw(canvas, 62.0F * Painter.pixels() / canvas.scale(), View.clock());
			Painter.end();
			return;
		}
		Vec3 eye = ActiveRenderInfo.projectViewFromEntity(entity, partial);
		float yaw = entity.prevRotationYaw + (entity.rotationYaw - entity.prevRotationYaw) * partial;
		float pitch = entity.prevRotationPitch + (entity.rotationPitch - entity.prevRotationPitch) * partial;
		// seen from the front
		boolean front = minecraft.gameSettings.thirdPersonView == 2;
		VIEW.look(eye.xCoord, eye.yCoord, eye.zCoord, front ? yaw + 180.0F : yaw, front ? -pitch : pitch, fov);
		VIEW.draw(Painter.begin(), Waypoints.all(), dimension(minecraft.theWorld), Config.get().waypointBeam, Config.get().waypointShrink, View.clock());
		Painter.end();
	}
}
