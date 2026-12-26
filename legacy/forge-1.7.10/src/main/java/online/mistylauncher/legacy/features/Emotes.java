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

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.model.ModelRenderer;
import online.mistylauncher.legacy.Keys;
import online.mistylauncher.legacy.ui.EmoteWheelScreen;

/**
 * The Mistly emotes, the same as the launcher's and the Fabric versions' (from the Misty site's
 * emotes.bbmodel): picked with the emote wheel ({@link EmoteWheelScreen}, held key, B by
 * default), in game and in the menus. The emote moves your player (seen by the other Mistly
 * players too, through the Mistly network) and the one in the menus' preview.
 *
 * <p>In game it loops until you move, jump, sneak or hit, the camera behind you meanwhile (put
 * back as it was after); in the menus it plays twice.
 */
public final class Emotes {
	/** The emotes, in the order of the wheel, clockwise from the top: their ids (the launcher's and the website's names). */
	public static final String[] IDS = {"wave", "clap", "dance", "cheer", "facepalm", "hug"};
	/** How you greet in the main menu, as you come out of the clouds: not on the wheel. */
	public static final int GREET = IDS.length;

	/** The player model last posed was moved by an emote: its cape then follows the body. */
	public static boolean bodyMoved;

	/** In the menus, an emote plays this many times. */
	private static final int MENU_LOOPS = 2;

	/** The emote played (-1: none). */
	private static int current = -1;
	private static long startedAt;
	/** Where you stood when it started (in game): moving away ends it. */
	private static double[] startedFrom;
	/** Your camera (the third person view setting), when the emote put it behind you (-1: it was left alone). */
	private static int cameraBefore = -1;
	private static final Map<String, EmoteAnimations.Animation> ANIMATIONS = new HashMap<String, EmoteAnimations.Animation>();
	/** Development: -Dmisty.debug.emote=<id> plays that emote from the start, in a loop (to look at it). */
	private static String debugEmote = System.getProperty("misty.debug.emote");
	private static boolean debugLoop;

	private Emotes() {
	}

	/** Each tick: the key opens the wheel in game; the emote ends when you move. */
	public static void tick(final Minecraft minecraft) {
		while (Keys.EMOTES.isPressed()) {
			if (minecraft.currentScreen == null && minecraft.thePlayer != null) {
				minecraft.displayGuiScreen(new EmoteWheelScreen(null));
			}
		}
		if (current >= 0 && startedFrom != null) {
			net.minecraft.entity.player.EntityPlayer player = minecraft.thePlayer;
			if (player == null || moved(player.posX - startedFrom[0], player.posY - startedFrom[1], player.posZ - startedFrom[2]) || player.isSneaking()
				|| minecraft.gameSettings.keyBindAttack.getIsKeyPressed()) {
				stop();
			}
		}
	}

	private static boolean moved(final double dx, final double dy, final double dz) {
		return dx * dx + dy * dy + dz * dz > 0.01;
	}

	/** A key pressed in a menu (the title screen, the wardrobe): the emote key opens the wheel over it. */
	public static boolean menuKey(final GuiScreen screen, final int key) {
		if (key == 0 || key != Keys.EMOTES.getKeyCode()) {
			return false;
		}
		Minecraft.getMinecraft().displayGuiScreen(new EmoteWheelScreen(screen));
		return true;
	}

	/** The emote you play in a world, for the other players ("" none; in the menus: none). */
	public static String inWorld() {
		int playing = current;
		return playing >= 0 && startedFrom != null ? IDS[playing] : "";
	}

	/** An emote's index by its id, -1: this version does not have it. */
	public static int find(final String id) {
		for (int i = 0; i < IDS.length; i++) {
			if (IDS[i].equals(id)) {
				return i;
			}
		}
		return -1;
	}

	/** The emote's name, in the game's language. */
	public static String name(final int emote) {
		return net.minecraft.client.resources.I18n.format("misty.emote." + IDS[emote]);
	}

	/** Starts an emote. */
	public static void play(final int emote) {
		stop();
		current = emote;
		startedAt = System.currentTimeMillis();
		Minecraft minecraft = Minecraft.getMinecraft();
		net.minecraft.entity.player.EntityPlayer player = minecraft.thePlayer;
		if (player != null) {
			startedFrom = new double[] {player.posX, player.posY, player.posZ};
			// seen from behind: you would not see it in first person
			if (minecraft.gameSettings.thirdPersonView == 0) {
				cameraBefore = 0;
				minecraft.gameSettings.thirdPersonView = 1;
			}
		}
	}

	/** Ends the emote (the camera put back as it was, unless you changed it meanwhile). */
	public static void stop() {
		current = -1;
		debugLoop = false;
		startedFrom = null;
		if (cameraBefore >= 0) {
			Minecraft minecraft = Minecraft.getMinecraft();
			if (minecraft.gameSettings.thirdPersonView == 1) {
				minecraft.gameSettings.thirdPersonView = cameraBefore;
			}
			cameraBefore = -1;
		}
	}

	/** An emote and for how long it has been played. */
	public static final class Playing {
		public final int emote;
		public final float seconds;

		public Playing(final int emote, final float seconds) {
			this.emote = emote;
			this.seconds = seconds;
		}
	}

	/** The emote being played, null: none. */
	public static Playing playing() {
		float seconds = seconds();
		return seconds < 0.0F ? null : new Playing(current, seconds);
	}

	/** Plays an emote where it is shown only (the wardrobe): nobody else sees it. */
	public static void preview(final int emote) {
		stop();
		current = emote;
		startedAt = System.currentTimeMillis();
	}

	/** For how long the emote has been played (seconds), -1: none. */
	private static float seconds() {
		if (debugEmote != null) {
			for (int i = 0; i < IDS.length; i++) {
				if (IDS[i].equals(debugEmote)) {
					current = i;
					startedAt = System.currentTimeMillis();
					debugLoop = true;
				}
			}
			debugEmote = null;
		}
		if (current < 0) {
			return -1.0F;
		}
		float seconds = (System.currentTimeMillis() - startedAt) / 1000.0F;
		// out of a world (the menus), it plays a few times, then the player stands again
		if (startedFrom == null && !debugLoop && seconds > animation(current).length * MENU_LOOPS) {
			current = -1;
			return -1.0F;
		}
		return seconds;
	}

	private static EmoteAnimations.Animation animation(final int emote) {
		String id = emote == GREET ? "greet" : IDS[emote];
		EmoteAnimations.Animation animation = ANIMATIONS.get(id);
		if (animation == null) {
			animation = EmoteAnimations.of(id);
			ANIMATIONS.put(id, animation);
		}
		return animation;
	}

	// ── the emote on a player model ──

	/** The bones' pivots in Blockbench (y up, from the feet): the whole player, the head, the body... */
	private static final float[] ROOT_PIVOT = mc(0.0F, 16.0F, 0.0F);
	private static final float[] HEAD_PIVOT = mc(0.0F, 24.0F, 0.0F);
	private static final float[] BODY_PIVOT = mc(0.0F, 18.0F, 0.0F);
	private static final float[] RIGHT_ARM_PIVOT = mc(5.0F, 22.0F, 0.0F);
	private static final float[] LEFT_ARM_PIVOT = mc(-5.0F, 22.0F, 0.0F);
	private static final float[] RIGHT_LEG_PIVOT = mc(1.9F, 12.0F, 0.0F);
	private static final float[] LEFT_LEG_PIVOT = mc(-1.9F, 12.0F, 0.0F);

	/** A point of Blockbench in the game's model space: y down from the neck, x the other way. */
	private static float[] mc(final float x, final float y, final float z) {
		return new float[] {-x, 24.0F - y, z};
	}

	/**
	 * Moves the parts of a player model as the emote you play does now. False: none is played.
	 * The parts must hold this frame's pose (see {@link Rest} for what the game does not reset).
	 *
	 * <p>Blockbench's frame is the game's turned half a turn around z: x and y the other way, so
	 * are the rotations around them. A bone turns around its pivot, then the whole player
	 * ("joueur") around its own: each part gets the product, its rotation and its pivot.
	 */
	public static boolean animate(final ModelRenderer head, final ModelRenderer body, final ModelRenderer rightArm, final ModelRenderer leftArm,
		final ModelRenderer rightLeg, final ModelRenderer leftLeg) {
		float seconds = seconds();
		if (seconds < 0.0F) {
			return false;
		}
		return animate(current, seconds, head, body, rightArm, leftArm, rightLeg, leftLeg);
	}

	/** Moves the parts of a player model as {@code emote} does {@code seconds} after it started (it loops). */
	public static boolean animate(final int emote, final float seconds, final ModelRenderer head, final ModelRenderer body,
		final ModelRenderer rightArm, final ModelRenderer leftArm, final ModelRenderer rightLeg, final ModelRenderer leftLeg) {
		if (emote < 0 || seconds < 0.0F) {
			return false;
		}
		EmoteAnimations.Animation animation = animation(emote);
		float t = seconds % animation.length;
		float[] rootRotation = sample(animation, "joueur", true, t);
		float[] rootMove = sample(animation, "joueur", false, t);
		float[][] root = rootRotation == null ? null : matrix(-rad(rootRotation[0]), -rad(rootRotation[1]), rad(rootRotation[2]));
		float[] rootOffset = rootMove == null ? new float[3] : new float[] {-rootMove[0], -rootMove[1], rootMove[2]};
		boolean rootMoves = root != null || rootMove != null;
		bone(head, HEAD_PIVOT, animation, "head", t, root, rootOffset, rootMoves);
		bone(body, BODY_PIVOT, animation, "body", t, root, rootOffset, rootMoves);
		bone(rightArm, RIGHT_ARM_PIVOT, animation, "right_arm", t, root, rootOffset, rootMoves);
		bone(leftArm, LEFT_ARM_PIVOT, animation, "left_arm", t, root, rootOffset, rootMoves);
		bone(rightLeg, RIGHT_LEG_PIVOT, animation, "right_leg", t, root, rootOffset, rootMoves);
		bone(leftLeg, LEFT_LEG_PIVOT, animation, "left_leg", t, root, rootOffset, rootMoves);
		return true;
	}

	/** A layer of the skin (the hat...) where its part is. */
	public static void copy(final ModelRenderer from, final ModelRenderer to) {
		to.rotateAngleX = from.rotateAngleX;
		to.rotateAngleY = from.rotateAngleY;
		to.rotateAngleZ = from.rotateAngleZ;
		to.rotationPointX = from.rotationPointX;
		to.rotationPointY = from.rotationPointY;
		to.rotationPointZ = from.rotationPointZ;
	}

	private static void bone(final ModelRenderer part, final float[] pivot, final EmoteAnimations.Animation animation, final String name, final float t,
		final float[][] root, final float[] rootOffset, final boolean rootMoves) {
		float[] rotation = sample(animation, name, true, t);
		float[] move = sample(animation, name, false, t);
		if (rotation == null && move == null && !rootMoves) {
			// not in this emote: the game's pose stays
			return;
		}
		// its own turn: the emote's, else the game's (none under a turning player: it turns with it)
		float[][] own = rotation != null ? matrix(-rad(rotation[0]), -rad(rotation[1]), rad(rotation[2]))
			: root != null ? matrix(0.0F, 0.0F, 0.0F) : matrix(part.rotateAngleX, part.rotateAngleY, part.rotateAngleZ);
		float[] inside = apply(own, new float[] {part.rotationPointX - pivot[0], part.rotationPointY - pivot[1], part.rotationPointZ - pivot[2]});
		for (int i = 0; i < 3; i++) {
			inside[i] += pivot[i] + (move == null ? 0.0F : i == 2 ? move[i] : -move[i]) - ROOT_PIVOT[i];
		}
		// an arm is a hair in front: raised, its front would be in the very plane of the body's, and both flicker
		if (pivot == RIGHT_ARM_PIVOT || pivot == LEFT_ARM_PIVOT) {
			inside[2] -= 0.05F;
		}
		float[] placed = root == null ? inside : apply(root, inside);
		part.rotationPointX = placed[0] + ROOT_PIVOT[0] + rootOffset[0];
		part.rotationPointY = placed[1] + ROOT_PIVOT[1] + rootOffset[1];
		part.rotationPointZ = placed[2] + ROOT_PIVOT[2] + rootOffset[2];
		float[][] turn = root == null ? own : product(root, own);
		// back to the part's angles (it turns around z, then y, then x: Rz·Ry·Rx)
		float sinY = Math.max(-1.0F, Math.min(1.0F, -turn[2][0]));
		part.rotateAngleY = (float)Math.asin(sinY);
		if (Math.abs(sinY) < 0.9999F) {
			part.rotateAngleX = (float)Math.atan2(turn[2][1], turn[2][2]);
			part.rotateAngleZ = (float)Math.atan2(turn[1][0], turn[0][0]);
		} else {
			part.rotateAngleX = (float)Math.atan2(-turn[1][2], turn[1][1]);
			part.rotateAngleZ = 0.0F;
		}
	}

	private static float rad(final float degrees) {
		return degrees * (float)(Math.PI / 180.0);
	}

	/** Rz·Ry·Rx, as a model part turns. */
	private static float[][] matrix(final float x, final float y, final float z) {
		float sx = (float)Math.sin(x);
		float cx = (float)Math.cos(x);
		float sy = (float)Math.sin(y);
		float cy = (float)Math.cos(y);
		float sz = (float)Math.sin(z);
		float cz = (float)Math.cos(z);
		float[][] rx = {{1, 0, 0}, {0, cx, -sx}, {0, sx, cx}};
		float[][] ry = {{cy, 0, sy}, {0, 1, 0}, {-sy, 0, cy}};
		float[][] rz = {{cz, -sz, 0}, {sz, cz, 0}, {0, 0, 1}};
		return product(rz, product(ry, rx));
	}

	private static float[][] product(final float[][] a, final float[][] b) {
		float[][] r = new float[3][3];
		for (int i = 0; i < 3; i++) {
			for (int j = 0; j < 3; j++) {
				r[i][j] = a[i][0] * b[0][j] + a[i][1] * b[1][j] + a[i][2] * b[2][j];
			}
		}
		return r;
	}

	private static float[] apply(final float[][] m, final float[] v) {
		return new float[] {m[0][0] * v[0] + m[0][1] * v[1] + m[0][2] * v[2], m[1][0] * v[0] + m[1][1] * v[1] + m[1][2] * v[2],
			m[2][0] * v[0] + m[2][1] * v[1] + m[2][2] * v[2]};
	}

	/** A track of the bone at the time t (as Blockbench plays it), null: the emote has none. */
	private static float[] sample(final EmoteAnimations.Animation animation, final String bone, final boolean rotation, final float t) {
		for (EmoteAnimations.Track track : animation.tracks) {
			if (track.bone.equals(bone) && track.rotation == rotation) {
				return value(track.keys, t);
			}
		}
		return null;
	}

	private static float[] value(final float[] keys, final float t) {
		int n = keys.length / 5;
		if (n == 0) {
			return new float[3];
		}
		if (t <= keys[0]) {
			return new float[] {keys[1], keys[2], keys[3]};
		}
		int last = (n - 1) * 5;
		if (t >= keys[last]) {
			return new float[] {keys[last + 1], keys[last + 2], keys[last + 3]};
		}
		int i = 0;
		while (i < n - 2 && keys[(i + 1) * 5] <= t) {
			i++;
		}
		int a = i * 5;
		int b = a + 5;
		float u = (t - keys[a]) / Math.max(1.0E-6F, keys[b] - keys[a]);
		float[] out = new float[3];
		if (keys[a + 4] == 2.0F) {
			System.arraycopy(keys, a + 1, out, 0, 3);
			return out;
		}
		boolean smooth = keys[a + 4] == 1.0F || keys[b + 4] == 1.0F;
		int before = i > 0 ? a - 5 : a;
		int after = i + 2 < n ? b + 5 : b;
		for (int c = 1; c <= 3; c++) {
			float p1 = keys[a + c];
			float p2 = keys[b + c];
			if (smooth) {
				float p0 = keys[before + c];
				float p3 = keys[after + c];
				out[c - 1] = 0.5F * (2.0F * p1 + (p2 - p0) * u + (2.0F * p0 - 5.0F * p1 + 4.0F * p2 - p3) * u * u + (3.0F * p1 - p0 - 3.0F * p2 + p3) * u * u * u);
			} else {
				out[c - 1] = p1 + (p2 - p1) * u;
			}
		}
		return out;
	}

	/**
	 * The pose of a model's parts as the game made it, for the parts it does not reset each frame:
	 * taken the first time, put back after an emote moved them.
	 */
	public static final class Rest {
		private final ModelRenderer[] parts;
		private float[] rest;
		private boolean moved;

		public Rest(final ModelRenderer... parts) {
			this.parts = parts;
		}

		/** Before the game poses the model: what an emote moved, back where it was. */
		public void before() {
			if (this.rest == null) {
				this.rest = new float[this.parts.length * 6];
				for (int i = 0; i < this.parts.length; i++) {
					ModelRenderer p = this.parts[i];
					float[] pose = {p.rotationPointX, p.rotationPointY, p.rotationPointZ, p.rotateAngleX, p.rotateAngleY, p.rotateAngleZ};
					System.arraycopy(pose, 0, this.rest, i * 6, 6);
				}
			} else if (this.moved) {
				for (int i = 0; i < this.parts.length; i++) {
					ModelRenderer p = this.parts[i];
					p.rotationPointX = this.rest[i * 6];
					p.rotationPointY = this.rest[i * 6 + 1];
					p.rotationPointZ = this.rest[i * 6 + 2];
					p.rotateAngleX = this.rest[i * 6 + 3];
					p.rotateAngleY = this.rest[i * 6 + 4];
					p.rotateAngleZ = this.rest[i * 6 + 5];
				}
			}
			this.moved = false;
		}

		/** An emote moved the parts: put back before the next pose. */
		public void moved() {
			this.moved = true;
		}
	}
}
