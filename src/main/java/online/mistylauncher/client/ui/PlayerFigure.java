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
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? if >=1.21.2 {
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
//?}
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.PlayerSkin;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.cosmetics.Cosmetic;
import online.mistylauncher.client.cosmetics.Cosmetics;
import online.mistylauncher.client.cosmetics.Extras;
//? if >=1.21.2 {
import online.mistylauncher.client.cosmetics.HatHolder;
//?}
import online.mistylauncher.client.cosmetics.Outfit;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.features.Emotes;
//? if >=1.21.2 {
import org.joml.Quaternionf;
import org.joml.Vector3f;
//?}
import org.jspecify.annotations.Nullable;

/**
 * You in 3D, standing still, drawn by the game's own player renderer (like in the inventory): your
 * skin and what you wear, with the right depth from every side.
 *
 * <p>No entity is needed: a player render state is filled by hand, so it works on the title
 * screen too. The game draws only one such 3D picture per area of a screen, so the body and the
 * cape must be one render, not two.
 */
public final class PlayerFigure {
	static final float HEIGHT = 1.8F;

	/** Turns, in degrees: the whole body (over 0: to the left of the screen), then the head from there. */
	public float bodyYaw;
	public float headYaw;
	public float headPitch;
	/** Seen from above (over 0) or from below, in degrees. */
	public float tilt;
	/** With the wings worn: a block and a quarter to each side. */
	public boolean wings = true;
	public Emotes.@Nullable Playing emote;
	//? if >=1.21.2 {
	private final AvatarRenderState state = new AvatarRenderState();
	//?}

	public PlayerFigure() {
		//? if >=1.21.2 {
		AvatarRenderState s = this.state;
		s.entityType = Versions.playerType();
		//? if >=1.21.9 {
		s.lightCoords = LightCoordsUtil.FULL_BRIGHT;
		//?}
		s.boundingBoxWidth = 0.6F;
		s.boundingBoxHeight = HEIGHT;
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
	/**
	 * Where the model sits in depth, in blocks. Since 1.21.6 it is drawn alone in an orthographic
	 * picture, each block {@code scale × GUI scale} deep: big as it is here, its back went past
	 * 100 behind the middle, where some server resource packs' entity shaders (CubeCraft's)
	 * take a 64-pixel-wide texture (a skin, a cape) for a head portrait and squash it. Brought
	 * forward, the whole model stays in front of that, and inside the picture's ±1000. Seen
	 * straight on, the picture does not change.
	 */
	private float depth(final float scale) {
		//? if >=1.21.6 {
		// how far it reaches in front of the middle of the body and behind it: the wing tips, or the arms of an emote
		float reach = this.wings ? 1.3F : 0.9F;
		float perBlock = scale * (float)Minecraft.getInstance().getWindow().getGuiScale();
		return Math.max(90.0F / perBlock - reach, reach - 990.0F / perBlock);
		//?} else {
		/*return 0.0F;
		*///?}
	}
	//?}

	/**
	 * False while the game still loads what it draws a player with: {@link #draw} then draws nothing.
	 * Mods such as RRLS show the title screen before that, and the game crashed ("No model for layer
	 * minecraft:player", "Block models not yet initialized").
	 */
	public boolean ready() {
		//? if >=1.21.2 {
		// made once the shaders and the models are there
		return Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(this.state) != null;
		//?} else if >=1.17 {
		/*// the shaders come last, after the models
		return net.minecraft.client.renderer.GameRenderer.getRendertypeEntityTranslucentShader() != null;
		*///?} else {
		/*return true;
		*///?}
	}

	/**
	 * Draws you, with what is in {@code worn} and the other cosmetics you have on: the feet at
	 * ({@code centerX}, {@code feetY}), {@code scale} GUI pixels for one block, and nothing out of the area.
	 */
	public void draw(final GuiGraphicsExtractor graphics, final Outfit worn, final float centerX, final float feetY, final float scale,
		final int left, final int top, final int right, final int bottom) {
		if (!this.ready()) {
			return;
		}
		// what is worn: a Misty cape (its texture also holds the elytra), or the own Mojang cape;
		// the Misty elytra alone mean no cape on the back; and the hat
		PlayerSkin own = online.mistylauncher.client.cosmetics.OfficialCapes.onSelf(PlayerPreview.skin());
		PlayerSkin skin = worn.back() == Cosmetic.ELYTRA ? own : Cosmetics.wear(worn.back(), own);
		boolean cape = worn.back() != Cosmetic.ELYTRA && Cosmetics.hasCape(skin);
		float ageInTicks = Ease.still ? 0.0F : (Util.getMillis() % 1_000_000L) / 50.0F;
		String span = this.wings ? Extras.wings() : null;
		//? if >=1.21.2 {
		// the game draws it from the middle of the area
		Vector3f translation = new Vector3f((centerX - (left + right) / 2.0F) / scale, (feetY - (top + bottom) / 2.0F) / scale, depth(scale));
		Quaternionf camera = new Quaternionf().rotateX(this.tilt * Mth.DEG_TO_RAD);
		Quaternionf pose = new Quaternionf().rotateZ((float)Math.PI).mul(camera);
		AvatarRenderState s = this.state;
		s.skin = skin;
		s.showCape = cape;
		((HatHolder)s).misty$setHat(worn.hat());
		// the cosmetics only Mistly Client has (yours: the preview shows you)
		((HatHolder)s).misty$setWings(span);
		((HatHolder)s).misty$setMinime(Extras.minime());
		((HatHolder)s).misty$setMinimeSkin(online.mistylauncher.client.MistyClient.config().minimeSkin);
		((HatHolder)s).misty$setEmote(this.emote);
		s.ageInTicks = ageInTicks;
		s.bodyRot = 180.0F + this.bodyYaw;
		s.yRot = this.headYaw;
		s.xRot = this.headPitch;
		graphics.entity(s, scale, translation, pose, camera, left, top, right, bottom);
		//?} else {
		/*// no player render state before 1.21.2: the player model is drawn by hand, as the game's
		// player renderer would (body turned, flipped, a little smaller), with its cape and hat
		graphics.enableScissor(left, top, right, bottom);
		// the panels drawn before left their depth: turned or leaning, the model went behind them
		// (the head cut off). Its area's depth is cleared first (the scissor keeps the rest)
		graphics.flush();
		com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, net.minecraft.client.Minecraft.ON_OSX);
		com.mojang.blaze3d.vertex.PoseStack stack = graphics.pose();
		stack.pushPose();
		stack.translate(centerX, feetY, 50.0F);
		// as the game's inventory: on the matrix only, the normals left alone (scaling them by a
		// negative depth lit the model from the wrong side before 1.20)
		Versions.scaleMatrix(stack, scale, scale, -scale);
		// upside down (the GUI's y goes down), seen from a little above or below
		stack.mulPose(com.mojang.math.Axis.ZP.rotation((float)Math.PI));
		stack.mulPose(com.mojang.math.Axis.XP.rotation(this.tilt * Mth.DEG_TO_RAD));
		Versions.figureLight();
		stack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-this.bodyYaw));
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
			if (this.emote != null) {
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
		online.mistylauncher.client.cosmetics.ExtrasLayer.draw(stack, buffers, model.head, model.body, worn.hat(), span,
			Extras.minime(), ageInTicks, false, cape, light, overlay);
		graphics.flush();
		com.mojang.blaze3d.platform.Lighting.setupFor3DItems();
		stack.popPose();
		// what is drawn next goes over it, however near it came
		com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, net.minecraft.client.Minecraft.ON_OSX);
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

	private static Emotes.@Nullable Rest restWide;
	private static Emotes.@Nullable Rest restSlim;

	// standing still, the arms swaying a little, the head where it looks; each layer of the skin
	// (hat, jacket, sleeves, trousers) follows its part
	private void pose(final net.minecraft.client.model.PlayerModel<net.minecraft.world.entity.LivingEntity> model, final float ageInTicks) {
		// what an emote moved last frame, back as made
		Emotes.Rest rest = model == wide ? restWide : restSlim;
		if (rest == null) {
			rest = new Emotes.Rest(model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg);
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
		Emotes.Playing emote = this.emote;
		if (emote != null) {
			Emotes.animate(emote, model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg);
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
}
