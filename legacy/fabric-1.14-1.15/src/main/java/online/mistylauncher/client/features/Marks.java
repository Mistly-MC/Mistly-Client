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
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.GameItems;
import online.mistylauncher.client.compat.GuiGraphics;
import online.mistylauncher.client.compat.Painter;
import online.mistylauncher.client.compat.TintQuads;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.map.Tint;
import online.mistylauncher.client.map.Waypoint;
import online.mistylauncher.client.map.Waypoints;
import online.mistylauncher.client.ui.WaypointsScreen;
import online.mistylauncher.client.view.LyricsView;
import online.mistylauncher.client.view.MarksView;
import online.mistylauncher.client.view.PaintView;
import online.mistylauncher.client.view.View;
import org.jspecify.annotations.Nullable;

/**
 * The waypoints in game: those of the world one is in, the key that adds one, the place of the last
 * death, and their marks in the world ({@link MarksView}).
 */
public final class Marks {
	private static final MarksView VIEW = new MarksView();
	// those of GLFW
	private static final int ESCAPE = 256;
	private static final int ENTER = 257;
	private static final int KEYPAD_ENTER = 335;
	private static final PaintView BAR = new PaintView();
	private static final Tint TINT = new Tint();
	/** How far a block can be chosen from, in blocks. */
	private static final double REACH = 32.0;
	private static KeyMapping key;
	private static KeyMapping openKey;
	private static float fov = 70.0F;
	/** The world they were last looked for in. */
	private static WeakReference<Object> world = new WeakReference<>(null);
	private static boolean dead;
	/** The point whose blocks are being chosen, and the page it was asked from; null: none. */
	private static @Nullable Waypoint painted;
	private static @Nullable WaypointsScreen from;
	/** The block under the crosshair then. */
	private static @Nullable BlockPos aimed;
	/** The mouse button that is held: 0 colours, 1 removes; under 0: none. */
	private static int held = -1;

	private Marks() {
	}

	public static void bind(final KeyMapping add, final KeyMapping open) {
		key = add;
		openKey = open;
	}

	/** The key that adds one, as it is written on it; null: none. */
	public static @Nullable String keyName() {
		return key.isUnbound() ? null : Versions.keyName(key);
	}

	/** The one that opens their page. */
	public static @Nullable String openKeyName() {
		return openKey.isUnbound() ? null : Versions.keyName(openKey);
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
				GameItems.forget();
				TINT.tick(null, "", 0.0, 0.0, 0.0, SHAPES);
			}
			dead = false;
			painted = null;
			while (openKey.consumeClick()) {
				// out of a world
			}
			while (key.consumeClick()) {
				// out of a world
			}
			return;
		}
		if (world.get() != level) {
			world = new WeakReference<>(level);
			Waypoints.enter(file(minecraft));
			GameItems.forget();
		}
		if ((player.getHealth() <= 0.0F) != dead) {
			dead = !dead;
			if (dead && MistyClient.config().waypoints && MistyClient.config().waypointDeath) {
				Waypoints.died(new net.minecraft.network.chat.TranslatableComponent("misty.waypoints.death").getString(), Mth.floor(player.getX()), Mth.floor(player.getY()), Mth.floor(player.getZ()), dimension(level));
			}
		}
		if (painted != null && (dead || !Waypoints.all().contains(painted) || !painted.dimension.equals(dimension(level)))) {
			done(false);
		}
		TINT.tick(MistyClient.config().waypoints ? Waypoints.all() : null, dimension(level), player.getX(), player.getY(), player.getZ(), SHAPES);
		while (openKey.consumeClick()) {
			if (Versions.screen() == null && painted == null) {
				Versions.setScreen(new WaypointsScreen(null));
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

	// ── its coloured blocks ──

	private static final Tint.Shapes SHAPES = new Tint.Shapes() {
		private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

		@Override
		public boolean box(final int x, final int y, final int z, final float[] box) {
			ClientLevel level = Minecraft.getInstance().level;
			if (level == null || !level.getChunkSource().hasChunk(x >> 4, z >> 4)) {
				return false;
			}
			VoxelShape shape = level.getBlockState(this.pos.set(x, y, z)).getShape(level, this.pos);
			AABB bounds = shape.isEmpty() ? null : shape.bounds();
			box[0] = bounds == null ? 0.0F : (float)bounds.minX;
			box[1] = bounds == null ? 0.0F : (float)bounds.minY;
			box[2] = bounds == null ? 0.0F : (float)bounds.minZ;
			box[3] = bounds == null ? 1.0F : (float)bounds.maxX;
			box[4] = bounds == null ? 1.0F : (float)bounds.maxY;
			box[5] = bounds == null ? 1.0F : (float)bounds.maxZ;
			return true;
		}

		@Override
		public boolean solid(final int x, final int y, final int z) {
			ClientLevel level = Minecraft.getInstance().level;
			return level != null && level.getBlockState(this.pos.set(x, y, z)).isSolidRender(level, this.pos);
		}
	};

	/** To the game, to choose the blocks of this point: the left button colours the one under the crosshair, the right one removes it. */
	public static void paint(final WaypointsScreen screen, final Waypoint point) {
		painted = point;
		from = screen;
		held = -1;
		aimed = null;
		point.shown = true;
		on();
		BAR.start(screen, point);
		Versions.setScreen(null);
	}

	/** They are chosen: {@code back} to the page. */
	private static void done(final boolean back) {
		WaypointsScreen screen = from;
		painted = null;
		from = null;
		TINT.aimAtNothing();
		Waypoints.save();
		if (back) {
			Versions.setScreen(screen);
		}
	}

	private static boolean painting() {
		return painted != null && Versions.screen() == null;
	}

	/** A button of the mouse, before the game gets it; true: it was for this. */
	public static boolean click(final int button, final boolean down) {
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

	/** A key that goes down, before the game gets it; true: it was for this. */
	public static boolean key(final int code) {
		if (!painting() || code != ENTER && code != KEYPAD_ENTER && code != ESCAPE) {
			return false;
		}
		done(true);
		return true;
	}

	/** While the button is held: each block the crosshair goes over. */
	private static void brush() {
		if (held < 0 || aimed == null || painted == null) {
			return;
		}
		if (held == 0 ? painted.paint(aimed.getX(), aimed.getY(), aimed.getZ()) : painted.wipe(aimed.getX(), aimed.getY(), aimed.getZ())) {
			Waypoints.changed();
		}
	}

	private static void aim(final Minecraft minecraft) {
		if (!painting() || minecraft.player == null) {
			TINT.aimAtNothing();
			return;
		}
		HitResult hit = minecraft.player.pick(REACH, partial(minecraft), false);
		aimed = hit.getType() == HitResult.Type.BLOCK ? ((BlockHitResult)hit).getBlockPos() : null;
		if (aimed == null) {
			TINT.aimAtNothing();
		} else {
			TINT.aim(aimed.getX(), aimed.getY(), aimed.getZ(), SHAPES);
			brush();
		}
	}

	/** In each frame, while the game draws its world, seen from there. */
	public static void tint(final double x, final double y, final double z) {
		aim(Minecraft.getInstance());
		if (TINT.any()) {
			TintQuads.draw(TINT, x, y, z);
		}
	}

	/** Where one looks, for the words that are in the world. */
	public static void look(final Minecraft minecraft, final LyricsView view) {
		Camera camera = minecraft.gameRenderer.getMainCamera();
		view.look(camera.getYRot(), camera.getXRot(), fov);
	}

	/** Under the HUD. */
	public static void render(final GuiGraphics graphics, final Minecraft minecraft) {
		if (!MistyClient.config().waypoints || Waypoints.all().isEmpty() || minecraft.level == null || minecraft.player == null) {
			return;
		}
		if (painted != null) {
			// over the bar of the game, whatever its "GUI Scale"
			Canvas canvas = Painter.begin(graphics);
			BAR.draw(canvas, 62.0F * (float)minecraft.getWindow().getGuiScale() / canvas.scale(), View.clock());
			Painter.end();
			return;
		}
		Camera camera = minecraft.gameRenderer.getMainCamera();
		Vec3 eye = camera.getPosition();
		VIEW.look(eye.x, eye.y, eye.z, camera.getYRot(), camera.getXRot(), fov);
		VIEW.draw(Painter.begin(graphics), Waypoints.all(), dimension(minecraft.level), MistyClient.config().waypointBeam, MistyClient.config().waypointShrink, View.clock());
		Painter.end();
	}
}
