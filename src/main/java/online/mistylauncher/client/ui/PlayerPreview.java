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

import online.mistylauncher.client.compat.Versions;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
//? if >=1.21.2 {
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
//?}
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.PlayerSkin;
import online.mistylauncher.client.cosmetics.Cosmetic;
import online.mistylauncher.client.cosmetics.Cosmetics;
//? if >=1.21.2 {
import online.mistylauncher.client.cosmetics.HatHolder;
//?}
import online.mistylauncher.client.cosmetics.Outfit;
//? if >=1.21.2 {
import org.joml.Quaternionf;
import org.joml.Vector3f;
//?}

/**
 * The player in 3D, drawn by the game's own player renderer (like in the inventory): their
 * skin and what they wear on the back (the Misty cape, or their own Mojang cape), with the
 * right depth from every side. It turns slowly on its own; drag to turn it yourself.
 *
 * <p>No entity is needed: a player render state is filled by hand, so it works on the title
 * screen too. The game draws only one such 3D picture per area of a screen, so the body and the
 * cape must be one render, not two.
 */
public class PlayerPreview extends AbstractWidget {
	/** Degrees per second of the slow turn, while nobody drags. */
	private static final float AUTO_TURN = 18.0F;
	private static final float PLAYER_HEIGHT = 1.8F;
	/** The player is 1.8 blocks tall: a little room above the head and under the feet. */
	private static final float HEIGHT_IN_BLOCKS = 2.05F;
	/** Room added above the head for a hat (it floats up to half a block over the head). */
	private static final float HAT_ROOM = 0.5F;
	/** The width the mist wings need, in blocks: their tips go a little over a block from the middle of the body. */
	private static final float WINGS_SPAN = 2.5F;
	/** During an emote the arms go out to the sides (about two blocks across) and up over the head (a fifth of a block). */
	private static final float EMOTE_SPAN = 2.2F;
	private static final float EMOTE_ROOM = 0.2F;

	private final Supplier<Outfit> outfit;
	//? if >=1.21.2 {
	private final AvatarRenderState state = new AvatarRenderState();
	//?}
	private float rotationX = 0.0F;
	private float rotationY = -25.0F;
	private float headYaw;
	private float headPitch;
	private long lastFrame = Util.getMillis();
	/** Last time the player turned it: the slow turn starts again a moment after. */
	private long draggedAt;

	/** How far the drawing may go past each side of the area (for spread wings), in GUI pixels. */
	private int sideRoom;

	/** Lets the drawing go up to {@code room} pixels past each side of the area (the screen leaves it empty). */
	public PlayerPreview sideRoom(final int room) {
		this.sideRoom = Math.max(0, room);
		return this;
	}

	public PlayerPreview(final int x, final int y, final int width, final int height, final Supplier<Outfit> outfit) {
		super(x, y, width, height, Component.empty());
		this.outfit = outfit;
		//? if >=1.21.2 {
		AvatarRenderState s = this.state;
		s.entityType = Versions.playerType();
		//? if >=1.21.9 {
		s.lightCoords = LightCoordsUtil.FULL_BRIGHT;
		//?}
		s.boundingBoxWidth = 0.6F;
		s.boundingBoxHeight = PLAYER_HEIGHT;
		s.eyeHeight = 1.62F;
		s.scale = 1.0F;
		s.ageScale = 1.0F;
		s.pose = Pose.STANDING;
		// every layer of the skin (hat, jacket, sleeves, trousers)
		s.showHat = true;
		s.showJacket = true;
		s.showLeftSleeve = true;
		s.showRightSleeve = true;
		s.showLeftPants = true;
		s.showRightPants = true;
		// the cape hangs a little away from the back, as when standing in the game
		s.capeLean = 6.0F;
		//?}
	}

	//? if >=1.21.2 {
	/** How far the drawing reaches in front of and behind the middle of the body, in blocks (the wing tips, the arms of an emote). */
	private static final float DEPTH_REACH = 1.3F;

	/**
	 * Where the model sits in depth, in blocks. Since 1.21.6 it is drawn alone in an orthographic
	 * picture, each block {@code scale × GUI scale} deep: big as it is here, its back went past
	 * 100 behind the middle, where some server resource packs' entity shaders (CubeCraft's)
	 * take a 64-pixel-wide texture (a skin, a cape) for a head portrait and squash it. Brought
	 * forward, the whole model stays in front of that, and inside the picture's ±1000. Seen
	 * straight on, the picture does not change.
	 */
	private static float depth(final float scale) {
		//? if >=1.21.6 {
		float perBlock = scale * (float)Minecraft.getInstance().getWindow().getGuiScale();
		return Math.max(90.0F / perBlock - DEPTH_REACH, DEPTH_REACH - 990.0F / perBlock);
		//?} else {
		/*return 0.0F;
		*///?}
	}
	//?}

	/** The local player's skin (kept and asked again when Mojang refused it at start, see SelfSkin). */
	public static PlayerSkin skin() {
		return skin(online.mistylauncher.client.features.SelfSkin.profile());
	}

	/** The skin of this player (another's too: their Minime wears it). */
	public static PlayerSkin skin(final com.mojang.authlib.GameProfile profile) {
		Minecraft minecraft = Minecraft.getInstance();
		//? if >=1.21.9 {
		return minecraft.getSkinManager().createLookup(profile, false).get();
		//?} else if >=1.20.2 {
		/*return minecraft.getSkinManager().getInsecureSkin(profile);
		*///?} else {
		/*// before 1.20.2 the skin manager gives the textures one by one
		var textures = minecraft.getSkinManager().getInsecureSkinInformation(profile);
		var body = textures.get(com.mojang.authlib.minecraft.MinecraftProfileTexture.Type.SKIN);
		var cape = textures.get(com.mojang.authlib.minecraft.MinecraftProfileTexture.Type.CAPE);
		String model = body != null ? body.getMetadata("model") : net.minecraft.client.resources.DefaultPlayerSkin.getSkinModelName(Versions.id(profile));
		return new PlayerSkin(minecraft.getSkinManager().getInsecureSkinLocation(profile), body != null ? body.getUrl() : null,
			cape != null ? minecraft.getSkinManager().registerTexture(cape, com.mojang.authlib.minecraft.MinecraftProfileTexture.Type.CAPE) : null, null,
			"slim".equals(model) ? PlayerSkin.Model.SLIM : PlayerSkin.Model.WIDE, false);
		*///?}
	}

	@Override
	protected void extractWidgetRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		// the title screen can show while the game still loads (RRLS): the player comes once it is done
		if (!online.mistylauncher.client.compat.Versions.modelsReady()) {
			return;
		}
		long now = Util.getMillis();
		float seconds = Math.min(0.1F, (now - this.lastFrame) / 1000.0F);
		this.lastFrame = now;
		if (now - this.draggedAt > 2500L) {
			this.rotationY = Mth.wrapDegrees(this.rotationY + AUTO_TURN * seconds);
		}
		// what is worn: a Misty cape (its texture also holds the elytra), or the own Mojang cape;
		// the Misty elytra alone mean no cape on the back; and the hat
		Outfit worn = this.outfit.get();
		PlayerSkin own = online.mistylauncher.client.cosmetics.OfficialCapes.onSelf(skin());
		PlayerSkin skin = worn.back() == Cosmetic.ELYTRA ? own : Cosmetics.wear(worn.back(), own);
		boolean cape = worn.back() != Cosmetic.ELYTRA && Cosmetics.hasCape(skin);
		float ageInTicks = (now % 1_000_000L) / 50.0F;
		// the whole body turns; the head looks at the mouse (as in the inventory), as long as the
		// body faces you: seen from behind, the head goes back to straight ahead
		float headX = this.getX() + this.getWidth() / 2.0F;
		float headY = this.getY() + this.getHeight() * 0.18F;
		float lookX = (float)Math.atan((headX - mouseX) / 40.0F);
		float lookY = (float)Math.atan((headY - mouseY) / 40.0F);
		float facing = Mth.wrapDegrees(this.rotationY);
		float weight = Mth.clamp(1.0F - Math.abs(facing) / 100.0F, 0.0F, 1.0F);
		float targetYaw = Mth.clamp(lookX * 60.0F - facing, -70.0F, 70.0F) * weight;
		float targetPitch = Mth.clamp(-lookY * 20.0F, -30.0F, 30.0F) * weight;
		// eased, so the head turns smoothly instead of jumping
		this.headYaw = Mth.lerp(0.25F, this.headYaw, targetYaw);
		this.headPitch = Mth.lerp(0.25F, this.headPitch, targetPitch);

		// like the inventory: the model centred in its area, seen from a little above or below
		float room = worn.hat() == Cosmetic.NONE ? 0.0F : HAT_ROOM;
		float scale = this.getHeight() / (HEIGHT_IN_BLOCKS + room);
		// spread wings are wider than the area: it is widened on both sides into the room the screen
		// leaves there, and the model made smaller only if that is not enough
		int side = 0;
		if (online.mistylauncher.client.cosmetics.Extras.wings() != null) {
			side = Math.min(this.sideRoom, Math.max(0, (int)Math.ceil((scale * WINGS_SPAN - this.getWidth()) / 2.0F)));
			scale = Math.min(scale, (this.getWidth() + 2 * side) / WINGS_SPAN);
		}
		// during an emote the drawing goes past the area too, over the head and to the sides (the
		// model stays where it is, a little smaller only if the sides lack room)
		int up = 0;
		if (online.mistylauncher.client.features.Emotes.playing() != null) {
			int needed = Math.max(0, (int)Math.ceil((scale * EMOTE_SPAN - this.getWidth()) / 2.0F));
			side = Math.max(side, Math.min(this.sideRoom, needed));
			scale = Math.min(scale, (this.getWidth() + 2 * side) / EMOTE_SPAN);
			up = (int)Math.ceil(scale * EMOTE_ROOM);
		}
		// the extra room goes above the head: the feet stay where they were
		float lift = PLAYER_HEIGHT / 2.0F + 0.0625F + room / 2.0F;
		//? if >=1.21.2 {
		// drawn in the middle of its area: the area grown upwards, the model goes down as much
		Vector3f translation = new Vector3f(0.0F, lift + up / 2.0F / scale, depth(scale));
		Quaternionf camera = new Quaternionf().rotateX(this.rotationX * Mth.DEG_TO_RAD);
		Quaternionf pose = new Quaternionf().rotateZ((float)Math.PI).mul(camera);
		AvatarRenderState s = this.state;
		s.skin = skin;
		s.showCape = cape;
		((HatHolder)s).misty$setHat(worn.hat());
		// the cosmetics only Mistly Client has (yours: the preview shows you)
		((HatHolder)s).misty$setWings(online.mistylauncher.client.cosmetics.Extras.wings());
		((HatHolder)s).misty$setMinime(online.mistylauncher.client.cosmetics.Extras.minime());
		((HatHolder)s).misty$setMinimeSkin(online.mistylauncher.client.MistyClient.config().minimeSkin);
		((HatHolder)s).misty$setEmote(online.mistylauncher.client.features.Emotes.playing());
		s.ageInTicks = ageInTicks;
		s.bodyRot = 180.0F + this.rotationY;
		s.yRot = this.headYaw;
		s.xRot = this.headPitch;
		graphics.entity(s, scale, translation, pose, camera, this.getX() - side, this.getY() - up, this.getRight() + side, this.getBottom());
		//?} else {
		/*// no player render state before 1.21.2: the player model is drawn by hand, as the game's
		// player renderer would (body turned, flipped, a little smaller), with its cape and hat
		graphics.enableScissor(this.getX() - side, this.getY() - up, this.getRight() + side, this.getBottom());
		// the panels drawn before left their depth: turned or leaning, the model went behind them
		// (the head cut off). Its area's depth is cleared first (the scissor keeps the rest)
		graphics.flush();
		com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, net.minecraft.client.Minecraft.ON_OSX);
		com.mojang.blaze3d.vertex.PoseStack stack = graphics.pose();
		stack.pushPose();
		stack.translate(this.getX() + this.getWidth() / 2.0F, this.getY() + this.getHeight() / 2.0F, 50.0F);
		// as the game's inventory: on the matrix only, the normals left alone (scaling them by a
		// negative depth lit the model from the wrong side before 1.20)
		Versions.scaleMatrix(stack, scale, scale, -scale);
		stack.translate(0.0F, lift, 0.0F);
		// upside down (the GUI's y goes down), seen from a little above or below
		stack.mulPose(com.mojang.math.Axis.ZP.rotation((float)Math.PI));
		stack.mulPose(com.mojang.math.Axis.XP.rotation(this.rotationX * Mth.DEG_TO_RAD));
		com.mojang.blaze3d.platform.Lighting.setupForEntityInInventory();
		stack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-this.rotationY));
		stack.scale(-0.9375F, -0.9375F, 0.9375F);
		stack.translate(0.0F, -1.501F, 0.0F);
		net.minecraft.client.model.PlayerModel<net.minecraft.world.entity.LivingEntity> model = model(skin.model() == PlayerSkin.Model.SLIM);
		pose(model, ageInTicks);
		net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers = graphics.bufferSource();
		int light = LightCoordsUtil.FULL_BRIGHT;
		int overlay = net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;
		Versions.renderModel(model, stack, buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityTranslucent(skin.texture())), light, overlay);
		if (cape) {
			// as the game's cape layer, for a player standing still
			stack.pushPose();
			// on the body, when an emote moves it
			if (online.mistylauncher.client.features.Emotes.playing() != null) {
				model.body.translateAndRotate(stack);
			}
			stack.translate(0.0F, 0.0F, 0.125F);
			stack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(9.0F));
			stack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180.0F));
			model.renderCloak(stack, buffers.getBuffer(net.minecraft.client.renderer.RenderType.entitySolid(skin.capeTexture())), light, overlay);
			stack.popPose();
		}
		if (worn.hat() == Cosmetic.CLOUDLY) {
			online.mistylauncher.client.cosmetics.CloudHatLayer.draw(stack, buffers, model.head, ageInTicks, overlay);
		}
		online.mistylauncher.client.cosmetics.ExtrasLayer.draw(stack, buffers, model.head, model.body, worn.hat(), online.mistylauncher.client.cosmetics.Extras.wings(),
			online.mistylauncher.client.cosmetics.Extras.minime(), ageInTicks, false, cape, light, overlay);
		graphics.flush();
		com.mojang.blaze3d.platform.Lighting.setupFor3DItems();
		stack.popPose();
		graphics.disableScissor();
		*///?}
	}

	//? if <1.21.2 {
	/*private static net.minecraft.client.model.PlayerModel<net.minecraft.world.entity.LivingEntity> wide;
	private static net.minecraft.client.model.PlayerModel<net.minecraft.world.entity.LivingEntity> slim;

	// the game's player model (wide or slim arms), made once
	private static net.minecraft.client.model.PlayerModel<net.minecraft.world.entity.LivingEntity> model(final boolean slimArms) {
		if (slimArms) {
			if (slim == null) {
				slim = new net.minecraft.client.model.PlayerModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(net.minecraft.client.model.geom.ModelLayers.PLAYER_SLIM), true);
			}
			return slim;
		}
		if (wide == null) {
			wide = new net.minecraft.client.model.PlayerModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(net.minecraft.client.model.geom.ModelLayers.PLAYER), false);
		}
		return wide;
	}

	private static online.mistylauncher.client.features.Emotes.@org.jspecify.annotations.Nullable Rest restWide;
	private static online.mistylauncher.client.features.Emotes.@org.jspecify.annotations.Nullable Rest restSlim;

	// standing still, the arms swaying a little, the head where it looks; each layer of the skin
	// (hat, jacket, sleeves, trousers) follows its part
	private void pose(final net.minecraft.client.model.PlayerModel<net.minecraft.world.entity.LivingEntity> model, final float ageInTicks) {
		// what an emote moved last frame, back as made
		online.mistylauncher.client.features.Emotes.Rest rest = model == wide ? restWide : restSlim;
		if (rest == null) {
			rest = new online.mistylauncher.client.features.Emotes.Rest(model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg);
			if (model == wide) {
				restWide = rest;
			} else {
				restSlim = rest;
			}
		}
		rest.before();
		// a model is a baby's until told otherwise (the game sets it each frame)
		model.young = false;
		model.setAllVisible(true);
		for (net.minecraft.client.model.geom.ModelPart part : new net.minecraft.client.model.geom.ModelPart[] {model.head, model.body, model.rightArm,
			model.leftArm, model.rightLeg, model.leftLeg}) {
			// straight, as made (only the rotations move here)
			part.xRot = 0.0F;
			part.yRot = 0.0F;
			part.zRot = 0.0F;
		}
		model.head.yRot = this.headYaw * Mth.DEG_TO_RAD;
		model.head.xRot = this.headPitch * Mth.DEG_TO_RAD;
		net.minecraft.client.model.AnimationUtils.bobArms(model.rightArm, model.leftArm, ageInTicks);
		// the emote you play (picked with the wheel)
		online.mistylauncher.client.features.Emotes.Playing emote = online.mistylauncher.client.features.Emotes.playing();
		if (emote != null) {
			online.mistylauncher.client.features.Emotes.animate(emote, model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg);
			rest.moved();
		}
		model.hat.copyFrom(model.head);
		model.jacket.copyFrom(model.body);
		model.rightSleeve.copyFrom(model.rightArm);
		model.leftSleeve.copyFrom(model.leftArm);
		model.rightPants.copyFrom(model.rightLeg);
		model.leftPants.copyFrom(model.leftLeg);
	}
	*///?}

	@Override
	//? if >=1.21.9 {
	protected void onDrag(final net.minecraft.client.input.MouseButtonEvent event, final double dragX, final double dragY) {
	//?} else {
	/*protected void onDrag(final double mouseX, final double mouseY, final double dragX, final double dragY) {
	*///?}
		// both ways reversed from 1.0.4, where players found them inverted
		this.rotationX = Mth.clamp(this.rotationX - (float)dragY * 1.5F, -35.0F, 35.0F);
		this.rotationY -= (float)dragX * 2.5F;
		this.draggedAt = Util.getMillis();
	}

	@Override
	public void playDownSound(final SoundManager soundManager) {
	}

	@Override
	protected void updateWidgetNarration(final NarrationElementOutput output) {
	}
}
