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

package online.mistylauncher.client.cosmetics;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.PlayerSkin;
import online.mistylauncher.client.net.MistyPlayers;
import online.mistylauncher.client.ui.PlayerPreview;

/**
 * The cosmetics only Mistly Client has (see {@link Extras}), on yourself: the bunny ears on the
 * head, the mist wings on the back (behind the cape when one is worn), the Minime on a shoulder.
 * The layer looks at the player itself (no player render state before 1.21.2); the menus' player
 * preview draws them too ({@code draw}).
 */
public final class ExtrasLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
	private static Shapes.Baked ears;
	private static Shapes.Baked wings;
	private static final java.util.Map<Cosmetic, Shapes.Baked> HATS = new java.util.EnumMap<>(Cosmetic.class);
	private static PlayerModel<LivingEntity> wide;
	private static PlayerModel<LivingEntity> slim;

	public ExtrasLayer(final RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
		super(parent);
	}

	private static boolean worn(final AbstractClientPlayer player) {
		return MistyClient.config().cosmetics && !player.isInvisible() && MistyPlayers.isSelf(player.getUUID());
	}

	/** Another Mistly player's hat seen by everyone (the rest is still yours alone), else NONE. */
	private static Cosmetic otherHat(final AbstractClientPlayer player) {
		if (!MistyClient.config().cosmetics || player.isInvisible() || MistyPlayers.isSelf(player.getUUID())) {
			return Cosmetic.NONE;
		}
		Cosmetic hat = MistyPlayers.outfit(player.getUUID()).hat();
		return Extras.sharedHat(hat) != null ? hat : Cosmetic.NONE;
	}

	private static Shapes.Baked hat(final Cosmetic hat) {
		return HATS.computeIfAbsent(hat, h -> Shapes.bake(Extras.sharedHat(h)));
	}

	private static boolean cape(final AbstractClientPlayer player) {
		return player.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.CAPE)
			&& Cosmetics.hasCape(Cosmetics.dress(player.getUUID(), PlayerPreview.skin()));
	}

	private static void bake() {
		if (ears == null) {
			ears = Shapes.bake(Shapes.BUNNY_EARS);
			wings = Shapes.bake(Shapes.WINGS);
		}
	}

	// a mini you: the game's player model, wide or slim arms like your skin
	private static PlayerModel<LivingEntity> minime(final boolean slimArms) {
		if (slimArms) {
			if (slim == null) {
				slim = new PlayerModel<>(0.0F, true);
			}
			return slim;
		}
		if (wide == null) {
			wide = new PlayerModel<>(0.0F, false);
		}
		return wide;
	}

	/** The Minime posed sitting, the layers of the skin (hat, jacket, sleeves, trousers) following their parts. */
	private static PlayerModel<LivingEntity> posedMinime(final PlayerSkin skin, final int side, final float ageInTicks) {
		PlayerModel<LivingEntity> minime = minime(skin.model() == PlayerSkin.Model.SLIM);
		// a model is a baby's until told otherwise
		minime.young = false;
		minime.setAllVisible(true);
		minime.body.xRot = 0.0F;
		minime.body.yRot = 0.0F;
		minime.body.zRot = 0.0F;
		Extras.sit(minime.head, minime.rightArm, minime.leftArm, minime.rightLeg, minime.leftLeg, ageInTicks, side);
		minime.hat.copyFrom(minime.head);
		minime.jacket.copyFrom(minime.body);
		minime.rightSleeve.copyFrom(minime.rightArm);
		minime.leftSleeve.copyFrom(minime.leftArm);
		minime.rightPants.copyFrom(minime.rightLeg);
		minime.leftPants.copyFrom(minime.leftLeg);
		return minime;
	}

	//? if >=1.15 {
	@Override
	public void render(final com.mojang.blaze3d.vertex.PoseStack pose, final net.minecraft.client.renderer.MultiBufferSource buffers, final int light,
		final AbstractClientPlayer player, final float limbSwing, final float limbSwingAmount, final float partialTicks, final float ageInTicks,
		final float headYaw, final float headPitch) {
		PlayerModel<AbstractClientPlayer> model = this.getParentModel();
		if (!worn(player)) {
			Cosmetic other = otherHat(player);
			if (other != Cosmetic.NONE) {
				draw(pose, buffers, model.head, model.body, other, null, 0, ageInTicks, false, false,
					light, net.minecraft.client.renderer.entity.LivingEntityRenderer.getOverlayCoords(player, 0.0F));
			}
			return;
		}
		draw(pose, buffers, model.head, model.body, Extras.outfit().hat(), Extras.wings(), Extras.minime(), ageInTicks, player.isFallFlying(), cape(player),
			light, net.minecraft.client.renderer.entity.LivingEntityRenderer.getOverlayCoords(player, 0.0F));
	}

	// the cosmetics on this head and body (also drawn by the player preview of the menus)
	public static void draw(final com.mojang.blaze3d.vertex.PoseStack pose, final net.minecraft.client.renderer.MultiBufferSource buffers, final ModelPart head,
		final ModelPart body, final Cosmetic hat, final String tint, final int side, final float ageInTicks, final boolean flying, final boolean cape,
		final int light, final int overlay) {
		bake();
		if (hat == Cosmetic.BUNNY) {
			pose.pushPose();
			head.translateAndRotate(pose);
			Extras.quiver(ears, ageInTicks);
			ears.root().render(pose, buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityTranslucent(Extras.BUNNY_TEXTURE)), light, overlay);
			pose.popPose();
		}
		if (Extras.sharedHat(hat) != null) {
			pose.pushPose();
			head.translateAndRotate(pose);
			hat(hat).root().render(pose, buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityTranslucent(Extras.hatTexture(hat))), light, overlay);
			pose.popPose();
		}
		if (tint != null) {
			pose.pushPose();
			body.translateAndRotate(pose);
			// against the back, or a little further when a cape hangs there
			pose.translate(0.0F, 0.0F, (cape ? 1.5F : 0.4F) / 16.0F);
			Extras.flap(wings, ageInTicks, flying);
			wings.root().render(pose, buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityTranslucent(Extras.wingsTexture(tint))), light, overlay);
			pose.popPose();
		}
		if (side != 0) {
			// your skin, or the one of the player chosen in the wardrobe
			PlayerSkin skin = MinimeSkin.skin(MistyClient.config().minimeSkin, PlayerPreview.skin());
			PlayerModel<LivingEntity> minime = posedMinime(skin, side, ageInTicks);
			pose.pushPose();
			body.translateAndRotate(pose);
			pose.translate(side * Extras.MINIME_X / 16.0F, Extras.MINIME_Y / 16.0F, Extras.MINIME_Z / 16.0F);
			pose.scale(Extras.MINIME_SCALE, Extras.MINIME_SCALE, Extras.MINIME_SCALE);
			// its hips (the legs' pivot, 12 pixels under its neck) where it sits
			pose.translate(0.0F, -12.0F / 16.0F, 0.0F);
			online.mistylauncher.client.compat.Versions.renderModel(minime, pose,
				buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityTranslucent(skin.texture())), light, overlay);
			pose.popPose();
		}
	}
	//?} else {
	/*@Override
	public void render(final AbstractClientPlayer player, final float limbSwing, final float limbSwingAmount, final float partialTicks, final float ageInTicks,
		final float headYaw, final float headPitch, final float scale) {
		Cosmetic other = otherHat(player);
		if (!worn(player) && other == Cosmetic.NONE) {
			return;
		}
		PlayerModel<AbstractClientPlayer> model = this.getParentModel();
		com.mojang.blaze3d.platform.GlStateManager.pushMatrix();
		// crouching, the game's model is drawn a little lower (its layers are not)
		if (player.getPose() == net.minecraft.world.entity.Pose.SNEAKING) {
			com.mojang.blaze3d.platform.GlStateManager.translatef(0.0F, 0.2F, 0.0F);
		}
		if (other != Cosmetic.NONE) {
			draw(model.head, model.body, other, null, 0, ageInTicks, false, false, PlayerPreview.skin());
		} else {
			draw(model.head, model.body, Extras.outfit().hat(), Extras.wings(), Extras.minime(), ageInTicks, player.isFallFlying(), cape(player), PlayerPreview.skin());
		}
		com.mojang.blaze3d.platform.GlStateManager.popMatrix();
	}

	@Override
	public boolean colorsOnDamage() {
		return false;
	}

	// 1.14: the cosmetics on this head and body drawn straight with GL (also by the player preview of the menus)
	public static void draw(final ModelPart head, final ModelPart body, final Cosmetic hat, final String tint, final int side, final float ageInTicks,
		final boolean flying, final boolean cape, final PlayerSkin skin) {
		bake();
		float unit = 0.0625F;
		net.minecraft.client.renderer.texture.TextureManager textures = net.minecraft.client.Minecraft.getInstance().getTextureManager();
		com.mojang.blaze3d.platform.GlStateManager.enableBlend();
		com.mojang.blaze3d.platform.GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
		if (hat == Cosmetic.BUNNY) {
			com.mojang.blaze3d.platform.GlStateManager.pushMatrix();
			head.translateTo(unit);
			Extras.quiver(ears, ageInTicks);
			textures.bind(Extras.BUNNY_TEXTURE);
			ears.root().render(unit);
			com.mojang.blaze3d.platform.GlStateManager.popMatrix();
		}
		if (Extras.sharedHat(hat) != null) {
			com.mojang.blaze3d.platform.GlStateManager.pushMatrix();
			head.translateTo(unit);
			textures.bind(Extras.hatTexture(hat));
			hat(hat).root().render(unit);
			com.mojang.blaze3d.platform.GlStateManager.popMatrix();
		}
		if (tint != null) {
			com.mojang.blaze3d.platform.GlStateManager.pushMatrix();
			body.translateTo(unit);
			// against the back, or a little further when a cape hangs there
			com.mojang.blaze3d.platform.GlStateManager.translatef(0.0F, 0.0F, (cape ? 1.5F : 0.4F) / 16.0F);
			Extras.flap(wings, ageInTicks, flying);
			textures.bind(Extras.wingsTexture(tint));
			wings.root().render(unit);
			com.mojang.blaze3d.platform.GlStateManager.popMatrix();
		}
		if (side != 0) {
			// your skin, or the one of the player chosen in the wardrobe
			PlayerSkin minimeSkin = MinimeSkin.skin(MistyClient.config().minimeSkin, skin);
			PlayerModel<LivingEntity> minime = posedMinime(minimeSkin, side, ageInTicks);
			com.mojang.blaze3d.platform.GlStateManager.pushMatrix();
			body.translateTo(unit);
			com.mojang.blaze3d.platform.GlStateManager.translatef(side * Extras.MINIME_X / 16.0F, Extras.MINIME_Y / 16.0F, Extras.MINIME_Z / 16.0F);
			com.mojang.blaze3d.platform.GlStateManager.scalef(Extras.MINIME_SCALE, Extras.MINIME_SCALE, Extras.MINIME_SCALE);
			// its hips (the legs' pivot, 12 pixels under its neck) where it sits
			com.mojang.blaze3d.platform.GlStateManager.translatef(0.0F, -12.0F / 16.0F, 0.0F);
			textures.bind(minimeSkin.texture());
			for (ModelPart part : new ModelPart[] {minime.head, minime.body, minime.rightArm, minime.leftArm, minime.rightLeg, minime.leftLeg, minime.hat,
				minime.jacket, minime.rightSleeve, minime.leftSleeve, minime.rightPants, minime.leftPants}) {
				part.render(unit);
			}
			com.mojang.blaze3d.platform.GlStateManager.popMatrix();
		}
	}
	*///?}
}
