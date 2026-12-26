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

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;
import online.mistylauncher.client.compat.Versions;
import org.jspecify.annotations.Nullable;

/**
 * The Mistly emotes, the same as the launcher's (its wardrobe plays them on the player, from the
 * website's emotes.bbmodel): picked with the emote wheel ({@link EmoteWheelScreen}, held key, B
 * by default), in game and in the menus. The emote moves your player and the one in the menus'
 * preview; in a world the Mistly network shows it to the other Mistly players too, and theirs to
 * you ({@link #of}).
 *
 * <p>In game it loops until you move, jump, sneak or hit, the camera behind you meanwhile (put
 * back as it was after); in the menus it plays twice.
 */
public final class Emotes {
	/** An emote: its id (the launcher's and the website's name) and its colour on the wheel. */
	public record Emote(String id, int color) {
		public Component name() {
			return Component.translatable("misty.emote." + this.id);
		}
	}

	/** The emote being played, and for how long it has been (seconds). */
	public record Playing(Emote emote, float seconds) {
	}

	/** In the order of the wheel, clockwise from the top. */
	public static final List<Emote> ALL = List.of(
		new Emote("wave", 0xFF9CC0FF),
		new Emote("clap", 0xFFFFC46B),
		new Emote("dance", 0xFFC9A8FF),
		new Emote("cheer", 0xFF7BE0A0),
		new Emote("facepalm", 0xFFFF9C9C),
		new Emote("hug", 0xFFFF9CB7),
		new Emote(Piggyback.RIDE, 0xFFFFB38A));

	/** How you greet on the main menu, as you come out of the clouds: not on the wheel. */
	public static final Emote GREET = new Emote("greet", 0);

	/** Carrying a player on your back (the answer to a piggyback): not on the wheel. */
	static final Emote CARRY = new Emote(Piggyback.CARRY, 0xFFFFB38A);

	/** In the menus, an emote plays this many times. */
	private static final int MENU_LOOPS = 2;

	/**
	 * The player model last posed was moved by an emote (before 1.21.2, where the cape is not a
	 * part of the body): its cape then follows the body.
	 */
	public static boolean bodyMoved;

	private static @Nullable KeyMapping key;
	private static @Nullable Emote current;
	/** The other player of an emote for two (piggyback), null: none. */
	private static java.util.@Nullable UUID with;
	private static long startedAt;
	/** Where you stood when it started (in game): moving away ends it. */
	private static @Nullable Vec3 startedFrom;
	/** The camera you had, when the emote put it behind you (null: it was left alone). */
	private static @Nullable CameraType cameraBefore;
	private static final Map<String, EmoteAnimations.Animation> ANIMATIONS = new HashMap<>();
	/** Development: -Dmisty.debug.emote=<id> plays that emote from the start, in a loop (to look at it). */
	private static @Nullable String debugEmote = System.getProperty("misty.debug.emote");
	private static boolean debugLoop;

	private Emotes() {
	}

	public static void bind(final KeyMapping emoteKey) {
		key = emoteKey;
	}

	/** The key that opens the wheel (held: released over an emote, it plays it). */
	public static @Nullable KeyMapping key() {
		return key;
	}

	/** Each tick: the key opens the wheel in game; the emote ends when you move. */
	public static void tick(final Minecraft minecraft) {
		if (key == null) {
			return;
		}
		while (key.consumeClick()) {
			if (Versions.screen() == null && minecraft.player != null) {
				Versions.setScreen(new EmoteWheelScreen(null));
			}
		}
		if (current != null && startedFrom != null) {
			var player = minecraft.player;
			// the emotes for two move (the carrier walks, the rider follows): sneaking ends them
			boolean moves = current != null && Piggyback.forTwo(current.id());
			if (player == null || !moves && player.position().distanceToSqr(startedFrom) > 0.01 || player.isShiftKeyDown()
				|| !moves && minecraft.options.keyAttack.isDown()) {
				stop();
			}
		}
		Piggyback.tick(minecraft);
	}

	// The key in a menu (the title screen, the wardrobe): it opens the wheel over it
	//? if >=1.21.9 {
	public static boolean menuKey(final Screen screen, final net.minecraft.client.input.KeyEvent event) {
		if (key == null || !key.matches(event)) {
			return false;
		}
	//?} else {
	/*public static boolean menuKey(final Screen screen, final int keyCode, final int scanCode) {
		if (key == null || !key.matches(keyCode, scanCode)) {
			return false;
		}
	*///?}
		Versions.setScreen(new EmoteWheelScreen(screen));
		return true;
	}

	/** Starts an emote (the piggyback asks the player next to you first). */
	public static void play(final Emote emote) {
		if (emote.id().equals(Piggyback.RIDE)) {
			Piggyback.ask(Minecraft.getInstance());
			return;
		}
		play(emote, null);
	}

	/** It takes another player. */
	public static boolean forTwo(final Emote emote) {
		return Piggyback.forTwo(emote.id());
	}

	/** Plays an emote on you in the wardrobe, as in the menus: in a world, the others do not see it. */
	public static void preview(final Emote emote) {
		stop();
		current = emote;
		startedAt = Util.getMillis();
	}

	/** Starts an emote, with the other player of an emote for two. */
	static void play(final Emote emote, final java.util.@Nullable UUID other) {
		stop();
		current = emote;
		with = other;
		startedAt = Util.getMillis();
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player != null) {
			startedFrom = minecraft.player.position();
			if (other == null) {
				Versions.overlayMessage(Component.translatable("misty.emote.playing", emote.name()));
			}
			// seen from behind: you would not see it in first person
			if (minecraft.options.getCameraType().isFirstPerson()) {
				cameraBefore = minecraft.options.getCameraType();
				minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			}
		}
	}

	/** Ends the emote (the camera put back as it was, unless you changed it meanwhile). */
	public static void stop() {
		current = null;
		with = null;
		debugLoop = false;
		startedFrom = null;
		if (cameraBefore != null) {
			Minecraft minecraft = Minecraft.getInstance();
			if (minecraft.options.getCameraType() == CameraType.THIRD_PERSON_BACK) {
				minecraft.options.setCameraType(cameraBefore);
			}
			cameraBefore = null;
		}
	}

	/** An emote by its id, null: none such. */
	public static @Nullable Emote find(final String id) {
		for (Emote known : ALL) {
			if (known.id().equals(id)) {
				return known;
			}
		}
		return CARRY.id().equals(id) ? CARRY : null;
	}

	/** The emote you play in a world, for the other players ("" none: in the menus they do not see it). */
	public static String inWorld() {
		Emote emote = current;
		return emote != null && startedFrom != null ? emote.id() : "";
	}

	/** The other player of the emote for two you play in a world ("" none). */
	public static String withInWorld() {
		java.util.UUID other = with;
		return current != null && startedFrom != null && other != null ? other.toString() : "";
	}

	/** Your emote in a world (id and other player), null: none. For {@link Piggyback}. */
	static online.mistylauncher.client.net.MistyPlayers.@Nullable Emote mine() {
		Emote emote = current;
		return emote != null && startedFrom != null ? new online.mistylauncher.client.net.MistyPlayers.Emote(emote.id(), 0L, with) : null;
	}

	/** The emote another Mistly player plays (the network says it), and for how long; null: none. */
	public static @Nullable Playing of(final java.util.UUID player) {
		online.mistylauncher.client.net.MistyPlayers.Emote playing = online.mistylauncher.client.net.MistyPlayers.emote(player);
		Emote emote = playing != null ? find(playing.id()) : null;
		// a piggyback shows once both players are in it (not while it is asked)
		if (emote == null || Piggyback.forTwo(emote.id()) && (!Piggyback.DRAWN || !Piggyback.together(player))) {
			return null;
		}
		return new Playing(emote, Math.max(0L, System.currentTimeMillis() - playing.startedAt()) / 1000.0F);
	}

	/** The emote being played and for how long, null: none. */
	public static @Nullable Playing playing() {
		if (debugEmote != null) {
			for (Emote known : ALL) {
				if (known.id().equals(debugEmote)) {
					current = known;
					startedAt = Util.getMillis();
					debugLoop = true;
				}
			}
			debugEmote = null;
		}
		Emote emote = current;
		if (emote == null) {
			return null;
		}
		Minecraft minecraft = Minecraft.getInstance();
		if (Piggyback.forTwo(emote.id()) && (minecraft.player == null || !Piggyback.together(minecraft.player.getUUID()))) {
			return null;
		}
		float seconds = (Util.getMillis() - startedAt) / 1000.0F;
		// out of a world (the menus), it plays a few times, then the player stands again
		if (startedFrom == null && !debugLoop && seconds > animation(emote).length() * MENU_LOOPS) {
			current = null;
			return null;
		}
		return new Playing(emote, seconds);
	}

	private static EmoteAnimations.Animation animation(final Emote emote) {
		return ANIMATIONS.computeIfAbsent(emote.id(), EmoteAnimations::of);
	}

	// ── the emote on a player model ──

	/** The bones' pivots in Blockbench (y up, from the feet): the whole player, the head, the body. */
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
	 * Moves the parts of a player model as the emote does at this moment. The parts must hold
	 * this frame's pose (the game's, before any emote: see {@link Rest} for the models the game
	 * does not reset).
	 *
	 * <p>Blockbench's frame is the game's turned half a turn around z: x and y the other way, so
	 * are the rotations around them. A bone turns around its pivot, then the whole player
	 * ("joueur") around its own: each part gets the product, its rotation and its pivot.
	 */
	public static void animate(final Playing playing, final ModelPart head, final ModelPart body, final ModelPart rightArm, final ModelPart leftArm,
		final ModelPart rightLeg, final ModelPart leftLeg) {
		EmoteAnimations.Animation animation = animation(playing.emote());
		float t = playing.seconds() % animation.length();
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
	}

	private static void bone(final ModelPart part, final float[] pivot, final EmoteAnimations.Animation animation, final String name, final float t,
		final float @Nullable [][] root, final float[] rootOffset, final boolean rootMoves) {
		float[] rotation = sample(animation, name, true, t);
		float[] move = sample(animation, name, false, t);
		if (rotation == null && move == null && !rootMoves) {
			// not in this emote: the game's pose stays
			return;
		}
		// its own turn: the emote's, else the game's (none under a turning player: it turns with it)
		float[][] own = rotation != null ? matrix(-rad(rotation[0]), -rad(rotation[1]), rad(rotation[2]))
			: root != null ? matrix(0.0F, 0.0F, 0.0F) : matrix(part.xRot, part.yRot, part.zRot);
		float[] at = {part.x, part.y, part.z};
		float[] inside = apply(own, new float[] {at[0] - pivot[0], at[1] - pivot[1], at[2] - pivot[2]});
		for (int i = 0; i < 3; i++) {
			inside[i] += pivot[i] + (move == null ? 0.0F : i == 2 ? move[i] : -move[i]) - ROOT_PIVOT[i];
		}
		// an arm is a hair in front: raised, its front would be in the very plane of the body's, and both flicker
		if (pivot == RIGHT_ARM_PIVOT || pivot == LEFT_ARM_PIVOT) {
			inside[2] -= 0.05F;
		}
		float[] placed = root == null ? inside : apply(root, inside);
		part.x = placed[0] + ROOT_PIVOT[0] + rootOffset[0];
		part.y = placed[1] + ROOT_PIVOT[1] + rootOffset[1];
		part.z = placed[2] + ROOT_PIVOT[2] + rootOffset[2];
		float[][] turn = root == null ? own : product(root, own);
		// back to the part's angles (it turns around z, then y, then x: Rz·Ry·Rx)
		float sinY = Math.max(-1.0F, Math.min(1.0F, -turn[2][0]));
		part.yRot = (float)Math.asin(sinY);
		if (Math.abs(sinY) < 0.9999F) {
			part.xRot = (float)Math.atan2(turn[2][1], turn[2][2]);
			part.zRot = (float)Math.atan2(turn[1][0], turn[0][0]);
		} else {
			part.xRot = (float)Math.atan2(-turn[1][2], turn[1][1]);
			part.zRot = 0.0F;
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
	private static float @Nullable [] sample(final EmoteAnimations.Animation animation, final String bone, final boolean rotation, final float t) {
		for (EmoteAnimations.Track track : animation.tracks()) {
			if (track.bone().equals(bone) && track.rotation() == rotation) {
				return value(track.keys(), t);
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
	 * The pose of a model's parts as the game made it, for the models it does not reset each
	 * frame (before 1.21.2): taken the first time, put back after an emote moved them.
	 */
	public static final class Rest {
		private final ModelPart[] parts;
		private float @Nullable [] rest;
		private boolean moved;

		public Rest(final ModelPart... parts) {
			this.parts = parts;
		}

		/** Before the game poses the model: what an emote moved, back where it was. */
		public void before() {
			if (this.rest == null) {
				this.rest = new float[this.parts.length * 6];
				for (int i = 0; i < this.parts.length; i++) {
					ModelPart p = this.parts[i];
					System.arraycopy(new float[] {p.x, p.y, p.z, p.xRot, p.yRot, p.zRot}, 0, this.rest, i * 6, 6);
				}
			} else if (this.moved) {
				for (int i = 0; i < this.parts.length; i++) {
					ModelPart p = this.parts[i];
					p.x = this.rest[i * 6];
					p.y = this.rest[i * 6 + 1];
					p.z = this.rest[i * 6 + 2];
					p.xRot = this.rest[i * 6 + 3];
					p.yRot = this.rest[i * 6 + 4];
					p.zRot = this.rest[i * 6 + 5];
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
