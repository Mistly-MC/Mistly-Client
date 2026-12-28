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
import online.mistylauncher.client.compat.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.Util;
import online.mistylauncher.client.compat.PlayerSkin;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.cosmetics.Cosmetic;
import online.mistylauncher.client.cosmetics.Cosmetics;
import online.mistylauncher.client.cosmetics.Extras;
import online.mistylauncher.client.cosmetics.Outfit;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.features.Emotes;
import org.jspecify.annotations.Nullable;

/**
 * You in 3D, standing still, drawn with the game's own player model (like in the inventory): your
 * skin and what you wear, with the right depth from every side. No player is needed: it works on the
 * title screen too.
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

	public PlayerFigure() {
	}

	/**
	 * Draws you, with what is in {@code worn} and the other cosmetics you have on: the feet at
	 * ({@code centerX}, {@code feetY}), {@code scale} GUI pixels for one block, and nothing out of the area.
	 */
	public void draw(final GuiGraphics graphics, final Outfit worn, final float centerX, final float feetY, final float scale,
		final int left, final int top, final int right, final int bottom) {
		// what is worn: a Misty cape (its texture also holds the elytra), or the own Mojang cape;
		// the Misty elytra alone mean no cape on the back; and the hat
		PlayerSkin own = online.mistylauncher.client.cosmetics.OfficialCapes.onSelf(PlayerPreview.skin());
		PlayerSkin skin = worn.back() == Cosmetic.ELYTRA ? own : Cosmetics.wear(worn.back(), own);
		boolean cape = worn.back() != Cosmetic.ELYTRA && Cosmetics.hasCape(skin);
		float ageInTicks = Ease.still ? 0.0F : (Util.getMillis() % 1_000_000L) / 50.0F;
		String span = this.wings ? Extras.wings() : null;
		// the player model is drawn by hand, as the game's player renderer would (body turned,
		// flipped, a little smaller), with its cape and hat
		graphics.enableScissor(left, top, right, bottom);
		// the panels drawn before left their depth: turned or leaning, the model went behind them
		// (the head cut off). Its area's depth is cleared first (the scissor keeps the rest)
		graphics.flush();
		com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, net.minecraft.client.Minecraft.ON_OSX);
		net.minecraft.client.model.PlayerModel<net.minecraft.world.entity.LivingEntity> model = model(skin.model() == PlayerSkin.Model.SLIM);
		pose(model, ageInTicks);
		PlayerSkin minime = online.mistylauncher.client.cosmetics.MinimeSkin.skin(online.mistylauncher.client.MistyClient.config().minimeSkin, skin);
		//? if >=1.15 {
		com.mojang.blaze3d.vertex.PoseStack stack = graphics.pose();
		stack.pushPose();
		stack.translate(centerX, feetY, 50.0F);
		// as the game's inventory: on the matrix only, the normals left alone (scaling them by a
		// negative depth lit the model from the wrong side before 1.20)
		Versions.scaleMatrix(stack, scale, scale, -scale);
		// upside down (the GUI's y goes down), seen from a little above or below
		stack.mulPose(com.mojang.math.Vector3f.ZP.rotation((float)Math.PI));
		stack.mulPose(com.mojang.math.Vector3f.XP.rotation(this.tilt * ((float)(Math.PI / 180.0))));
		Versions.figureLight();
		stack.mulPose(com.mojang.math.Vector3f.YP.rotationDegrees(-this.bodyYaw));
		stack.scale(-0.9375F, -0.9375F, 0.9375F);
		stack.translate(0.0F, -1.501F, 0.0F);
		net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers = graphics.bufferSource();
		int light = 0xF000F0;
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
			stack.mulPose(com.mojang.math.Vector3f.XP.rotationDegrees(9.0F));
			stack.mulPose(com.mojang.math.Vector3f.YP.rotationDegrees(180.0F));
			model.renderCloak(stack, buffers.getBuffer(net.minecraft.client.renderer.RenderType.entitySolid(skin.capeTexture())), light, overlay);
			stack.popPose();
		}
		if (worn.hat() == Cosmetic.CLOUDLY) {
			online.mistylauncher.client.cosmetics.CloudHatLayer.draw(stack, buffers, model.head, ageInTicks, overlay);
		}
		online.mistylauncher.client.cosmetics.ExtrasLayer.draw(stack, buffers, model.head, model.body, worn.hat(), span,
			Extras.minime(), ageInTicks, false, cape, light, overlay, minime);
		graphics.flush();
		com.mojang.blaze3d.platform.Lighting.setupFor3DItems();
		stack.popPose();
		//?} else {
		/*// 1.14: the model's parts drawn straight with GL, the skin bound
		com.mojang.blaze3d.platform.GlStateManager.pushMatrix();
		com.mojang.blaze3d.platform.GlStateManager.translatef(centerX, feetY, 50.0F);
		com.mojang.blaze3d.platform.GlStateManager.scalef(scale, scale, -scale);
		com.mojang.blaze3d.platform.GlStateManager.rotatef(180.0F, 0.0F, 0.0F, 1.0F);
		com.mojang.blaze3d.platform.GlStateManager.rotatef(this.tilt, 1.0F, 0.0F, 0.0F);
		com.mojang.blaze3d.platform.Lighting.turnOn();
		com.mojang.blaze3d.platform.GlStateManager.rotatef(-this.bodyYaw, 0.0F, 1.0F, 0.0F);
		com.mojang.blaze3d.platform.GlStateManager.scalef(-0.9375F, -0.9375F, 0.9375F);
		com.mojang.blaze3d.platform.GlStateManager.translatef(0.0F, -1.501F, 0.0F);
		com.mojang.blaze3d.platform.GlStateManager.enableDepthTest();
		com.mojang.blaze3d.platform.GlStateManager.enableBlend();
		// as the game's entity renderer: the normals, shrunk by the GUI's big scale, made unit
		// again (else only the ambient light is left: the model dark)
		com.mojang.blaze3d.platform.GlStateManager.enableRescaleNormal();
		com.mojang.blaze3d.platform.GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
		Minecraft.getInstance().getTextureManager().bind(skin.texture());
		float unit = 0.0625F;
		for (net.minecraft.client.model.geom.ModelPart part : new net.minecraft.client.model.geom.ModelPart[] {model.head, model.body, model.rightArm,
			model.leftArm, model.rightLeg, model.leftLeg, model.hat, model.jacket, model.rightSleeve, model.leftSleeve, model.rightPants, model.leftPants}) {
			part.render(unit);
		}
		if (cape) {
			Minecraft.getInstance().getTextureManager().bind(skin.capeTexture());
			com.mojang.blaze3d.platform.GlStateManager.pushMatrix();
			// on the body, when an emote moves it
			if (this.emote != null) {
				model.body.translateTo(unit);
			}
			com.mojang.blaze3d.platform.GlStateManager.translatef(0.0F, 0.0F, 0.125F);
			com.mojang.blaze3d.platform.GlStateManager.rotatef(9.0F, 1.0F, 0.0F, 0.0F);
			com.mojang.blaze3d.platform.GlStateManager.rotatef(180.0F, 0.0F, 1.0F, 0.0F);
			model.renderCloak(unit);
			com.mojang.blaze3d.platform.GlStateManager.popMatrix();
		}
		online.mistylauncher.client.cosmetics.ExtrasLayer.draw(model.head, model.body, worn.hat(), span, Extras.minime(), ageInTicks, false, cape, minime);
		com.mojang.blaze3d.platform.GlStateManager.disableRescaleNormal();
		com.mojang.blaze3d.platform.Lighting.turnOff();
		com.mojang.blaze3d.platform.GlStateManager.disableDepthTest();
		com.mojang.blaze3d.platform.GlStateManager.popMatrix();
		*///?}
		// what is drawn next goes over it, however near it came
		com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, net.minecraft.client.Minecraft.ON_OSX);
		graphics.disableScissor();
	}

	private static net.minecraft.client.model.PlayerModel<net.minecraft.world.entity.LivingEntity> wide;
	private static net.minecraft.client.model.PlayerModel<net.minecraft.world.entity.LivingEntity> slim;

	// the game's player model (wide or slim arms), made once
	private static net.minecraft.client.model.PlayerModel<net.minecraft.world.entity.LivingEntity> model(final boolean slimArms) {
		if (slimArms) {
			if (slim == null) {
				slim = new net.minecraft.client.model.PlayerModel<>(0.0F, true);
			}
			return slim;
		}
		if (wide == null) {
			wide = new net.minecraft.client.model.PlayerModel<>(0.0F, false);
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
		model.head.yRot = this.headYaw * ((float)(Math.PI / 180.0));
		model.head.xRot = this.headPitch * ((float)(Math.PI / 180.0));
		model.rightArm.zRot += Mth.cos(ageInTicks * 0.09F) * 0.05F + 0.05F;
		model.leftArm.zRot -= Mth.cos(ageInTicks * 0.09F) * 0.05F + 0.05F;
		model.rightArm.xRot += Mth.sin(ageInTicks * 0.067F) * 0.05F;
		model.leftArm.xRot -= Mth.sin(ageInTicks * 0.067F) * 0.05F;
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
}
