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

package online.mistylauncher.legacy.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.features.Cape;
import online.mistylauncher.legacy.features.Emotes;
import online.mistylauncher.legacy.features.Extras;
import online.mistylauncher.legacy.features.OfficialCapes;
import online.mistylauncher.legacy.features.OptiFineCape;
import online.mistylauncher.legacy.features.Outfit;
import org.lwjgl.opengl.GL11;

/**
 * You in 3D, standing still, drawn with the game's own player model (like in the inventory): your
 * skin and what you wear, with the right depth from every side. No player is needed: it works on the
 * title screen too.
 */
public final class PlayerFigure {
	static final float HEIGHT = 1.8F;
	private static final float RADIANS = (float)(Math.PI / 180.0);

	/** Turns, in degrees: the whole body (over 0: to the left of the screen), then the head from there. */
	public float bodyYaw;
	public float headYaw;
	public float headPitch;
	/** Seen from above (over 0) or from below, in degrees. */
	public float tilt;
	/** With the wings worn: a block and a quarter to each side. */
	public boolean wings = true;
	/** What you do, null: you stand. */
	public Emotes.Playing emote;

	/** A model of the game (its arms are wide or slim), made once, and how its parts are at rest. */
	private static final class Body {
		final ModelPlayer model;
		final ModelRenderer[] skin;
		final ModelRenderer[] over;
		final Emotes.Rest rest;

		Body(final boolean slim) {
			ModelPlayer model = new ModelPlayer(0.0F, slim);
			this.model = model;
			this.skin = new ModelRenderer[] {model.bipedHead, model.bipedBody, model.bipedRightArm, model.bipedLeftArm, model.bipedRightLeg, model.bipedLeftLeg};
			this.over = new ModelRenderer[] {model.bipedHeadwear, model.bipedBodyWear, model.bipedRightArmwear, model.bipedLeftArmwear, model.bipedRightLegwear,
				model.bipedLeftLegwear};
			this.rest = new Emotes.Rest(this.skin);
		}
	}

	private static Body wide;
	private static Body slim;

	private static Body body(final boolean slimArms) {
		if (slimArms) {
			if (slim == null) {
				slim = new Body(true);
			}
			return slim;
		}
		if (wide == null) {
			wide = new Body(false);
		}
		return wide;
	}

	/**
	 * Draws you, with what you wear: the feet at ({@code centerX}, {@code feetY}), {@code scale} GUI
	 * pixels for one block, and nothing out of the area.
	 */
	public void draw(final float centerX, final float feetY, final float scale, final int left, final int top, final int right, final int bottom) {
		boolean cosmetics = Config.get().cape;
		ResourceLocation cape = cosmetics ? Outfit.capeTexture() : null;
		if (cape == null) {
			cape = OptiFineCape.preview();
		}
		if (cape == null) {
			// the account's official cape, as the wardrobe chose it
			cape = OfficialCapes.preview();
		}
		float age = Ease.still ? 0.0F : (Minecraft.getSystemTime() % 1_000_000L) / 50.0F;
		Body body = body(SelfSkin.slim());
		ModelPlayer model = body.model;
		this.pose(body, age);

		Ui.scissor(left, top, right - left, bottom - top);
		// what was drawn before left its depth: turned or leaning, the model went behind it
		GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
		GlStateManager.pushMatrix();
		GlStateManager.translate(centerX, feetY, 50.0F);
		GlStateManager.scale(scale, scale, -scale);
		// upside down (the GUI's y goes down), seen from a little above or below
		GlStateManager.rotate(180.0F, 0.0F, 0.0F, 1.0F);
		GlStateManager.rotate(this.tilt, 1.0F, 0.0F, 0.0F);
		RenderHelper.enableStandardItemLighting();
		GlStateManager.rotate(-this.bodyYaw, 0.0F, 1.0F, 0.0F);
		GlStateManager.scale(-0.9375F, -0.9375F, 0.9375F);
		GlStateManager.translate(0.0F, -1.501F, 0.0F);
		GlStateManager.enableDepth();
		GlStateManager.enableAlpha();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 771);
		// the normals, shrunk by the scale, made whole again: the model would be dark
		GlStateManager.enableRescaleNormal();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		Minecraft minecraft = Minecraft.getMinecraft();
		minecraft.getTextureManager().bindTexture(SelfSkin.texture());
		float unit = 0.0625F;
		for (ModelRenderer part : body.skin) {
			part.render(unit);
		}
		for (ModelRenderer part : body.over) {
			part.render(unit);
		}
		if (cape != null) {
			// as the game's cape layer, for a player standing still
			minecraft.getTextureManager().bindTexture(cape);
			GlStateManager.pushMatrix();
			// on the body, when an emote moves it
			if (this.emote != null) {
				model.bipedBody.postRender(unit);
			}
			GlStateManager.translate(0.0F, 0.0F, 0.125F);
			GlStateManager.rotate(9.0F, 1.0F, 0.0F, 0.0F);
			GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
			model.renderCape(unit);
			GlStateManager.popMatrix();
		}
		Extras.Look look = Extras.Look.self();
		if (cosmetics && Outfit.CLOUDLY.equals(Extras.hat())) {
			GlStateManager.pushMatrix();
			model.bipedHead.postRender(unit);
			Cape.drawCloud(age);
			GlStateManager.popMatrix();
		}
		Extras.draw(model.bipedHead, model.bipedBody, age, false, cape != null, this.wings ? look : look.withoutWings());
		GlStateManager.popMatrix();
		GlStateManager.disableRescaleNormal();
		RenderHelper.disableStandardItemLighting();
		// what is drawn next goes over it, however near it came
		GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		Ui.endScissor();
	}

	/** Standing still, the arms swaying a little, the head where it looks; each layer of the skin follows its part. */
	private void pose(final Body body, final float age) {
		ModelPlayer model = body.model;
		// what an emote moved last frame, back as made
		body.rest.before();
		for (ModelRenderer part : body.skin) {
			part.rotateAngleX = 0.0F;
			part.rotateAngleY = 0.0F;
			part.rotateAngleZ = 0.0F;
		}
		model.bipedHead.rotateAngleY = this.headYaw * RADIANS;
		model.bipedHead.rotateAngleX = this.headPitch * RADIANS;
		float away = MathHelper.cos(age * 0.09F) * 0.05F + 0.05F;
		float forward = MathHelper.sin(age * 0.067F) * 0.05F;
		model.bipedRightArm.rotateAngleZ = away;
		model.bipedLeftArm.rotateAngleZ = -away;
		model.bipedRightArm.rotateAngleX = forward;
		model.bipedLeftArm.rotateAngleX = -forward;
		// the emote you play
		Emotes.bodyMoved = this.emote != null && Emotes.animate(this.emote.emote, this.emote.seconds, model.bipedHead, model.bipedBody, model.bipedRightArm,
			model.bipedLeftArm, model.bipedRightLeg, model.bipedLeftLeg);
		if (Emotes.bodyMoved) {
			body.rest.moved();
		}
		for (int i = 0; i < body.skin.length; i++) {
			ModelBase.copyModelAngles(body.skin[i], body.over[i]);
		}
	}
}
