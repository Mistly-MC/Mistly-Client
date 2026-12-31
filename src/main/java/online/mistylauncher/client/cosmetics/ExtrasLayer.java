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

//? if >=1.21.2 {
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;

/**
 * The cosmetics made from a shape (see {@link Extras}): the bunny ears, the Christmas hat or the
 * witch hat on the head, the mist wings on the back (behind the cape when one is worn), the Minime on a shoulder.
 * Each is drawn where its part of the player is, so it follows every move of it.
 */
public final class ExtrasLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	/**
	 * The moving parts of one player's cosmetics: the hats (made the first time they are worn), the
	 * wings and the Minime (the game's player model, wide or slim arms like the skin).
	 *
	 * <p>From 1.21.9 the game draws the parts given to it later in the frame, as they are then: parts
	 * shared by all the players would all take the pose of the last one posed (every pair of wings
	 * beating together, every Minime sitting the same way). Each player has its own from 1.21.9.
	 */
	private static final class Pieces {
		final java.util.Map<Cosmetic, Shapes.Baked> hats = new java.util.EnumMap<>(Cosmetic.class);
		/** The wings worn, by their shape (mist, demon or angel wings). */
		final java.util.Map<Shapes.Shape, Shapes.Baked> wings = new java.util.HashMap<>();
		@org.jspecify.annotations.Nullable ModelPart wide;
		@org.jspecify.annotations.Nullable ModelPart slim;
		long usedAt;

		/** The wings told by {@code tint}: the mist wings, or the demon wings. */
		Shapes.Baked wings(final String tint) {
			return this.wings.computeIfAbsent(Extras.wingsShape(tint), Shapes::bake);
		}
	}

	/** The shared pieces (before 1.21.9, the parts are drawn at once: the next player can pose them again). */
	private final Pieces shared = new Pieces();
	/** The light of what glows (the halo): the brightest of the block and the sky. */
	private static final int FULL_BRIGHT = 0xF000F0;
	//? if >=1.21.9 {
	/** Each player's pieces, by entity id; forgotten a few seconds after the player was last drawn. */
	private final java.util.Map<Integer, Pieces> players = new java.util.HashMap<>();
	private long prunedAt;
	private static final long FORGET_MS = 5000L;
	//?}

	public ExtrasLayer(final RenderLayerParent<AvatarRenderState, PlayerModel> parent, final ModelPart wide, final ModelPart slim) {
		super(parent);
		this.shared.wide = wide;
		this.shared.slim = slim;
	}

	/** The pieces this player's cosmetics are posed and drawn with. */
	private Pieces pieces(final AvatarRenderState state) {
		//? if >=1.21.9 {
		long now = net.minecraft.util.Util.getMillis();
		if (now - this.prunedAt > FORGET_MS) {
			this.prunedAt = now;
			this.players.values().removeIf(pieces -> now - pieces.usedAt > FORGET_MS);
		}
		Pieces pieces = this.players.computeIfAbsent(state.id, id -> new Pieces());
		pieces.usedAt = now;
		return pieces;
		//?} else {
		/*return this.shared;
		*///?}
	}

	/** The Minime's model of these pieces, with slim or wide arms. */
	private static ModelPart minime(final Pieces pieces, final boolean slimArms) {
		if (slimArms) {
			if (pieces.slim == null) {
				pieces.slim = net.minecraft.client.Minecraft.getInstance().getEntityModels().bakeLayer(net.minecraft.client.model.geom.ModelLayers.PLAYER_SLIM);
			}
			return pieces.slim;
		}
		if (pieces.wide == null) {
			pieces.wide = net.minecraft.client.Minecraft.getInstance().getEntityModels().bakeLayer(net.minecraft.client.model.geom.ModelLayers.PLAYER);
		}
		return pieces.wide;
	}

	//? if >=1.21.9 {
	@Override
	public void submit(final PoseStack pose, final net.minecraft.client.renderer.SubmitNodeCollector out, final int light, final AvatarRenderState state,
		final float yRot, final float xRot) {
	//?} else {
	/*@Override
	public void render(final PoseStack pose, final net.minecraft.client.renderer.MultiBufferSource out, final int light, final AvatarRenderState state,
		final float yRot, final float xRot) {
	*///?}
		if (state.isInvisible) {
			return;
		}
		HatHolder worn = (HatHolder)state;
		PlayerModel player = this.getParentModel();
		Pieces pieces = null;
		int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);
		Cosmetic hat = worn.misty$hat();
		Shapes.Shape shape = Extras.hatShape(hat);
		if (shape != null) {
			pieces = this.pieces(state);
			Shapes.Baked baked = pieces.hats.computeIfAbsent(hat, h -> Shapes.bake(shape));
			pose.pushPose();
			player.head.translateAndRotate(pose);
			if (hat == Cosmetic.BUNNY) {
				Extras.quiver(baked, state.ageInTicks);
			}
			if (hat == Cosmetic.HALO) {
				Extras.hover(baked, state.ageInTicks);
			}
			if (hat == Cosmetic.DARK_SHADES) {
				pose.scale(Extras.SHADES_SCALE, Extras.SHADES_SCALE, Extras.SHADES_SCALE);
			}
			// the halo glows: as bright in the dark as in the sun
			draw(pose, out, baked.root(), Extras.hatTexture(hat), hat == Cosmetic.HALO ? FULL_BRIGHT : light, overlay);
			pose.popPose();
		}
		String tint = worn.misty$wings();
		if (tint != null) {
			if (pieces == null) {
				pieces = this.pieces(state);
			}
			Shapes.Baked wings = pieces.wings(tint);
			pose.pushPose();
			player.body.translateAndRotate(pose);
			// against the back, or a little further when a cape hangs there
			pose.translate(0.0F, 0.0F, (state.showCape && Cosmetics.hasCape(state.skin) ? 1.5F : 0.4F) / 16.0F);
			Extras.flap(wings, state.ageInTicks, state.isFallFlying);
			draw(pose, out, wings.root(), Extras.wingsTexture(tint), light, overlay);
			pose.popPose();
		}
		int side = worn.misty$minime();
		if (side != 0) {
			// a mini you: your skin (or the one of the player chosen in the wardrobe), wide or slim arms like it
			// (the model type's name is the same in every version)
			PlayerSkin minimeSkin = MinimeSkin.skin(((HatHolder)state).misty$minimeSkin(), state.skin);
			boolean slimArms = "SLIM".equals(minimeSkin.model().name());
			if (pieces == null) {
				pieces = this.pieces(state);
			}
			ModelPart minime = minime(pieces, slimArms);
			pose.pushPose();
			player.body.translateAndRotate(pose);
			pose.translate(side * Extras.MINIME_X / 16.0F, Extras.MINIME_Y / 16.0F, Extras.MINIME_Z / 16.0F);
			pose.scale(Extras.MINIME_SCALE, Extras.MINIME_SCALE, Extras.MINIME_SCALE);
			// its hips (the legs' pivot, 12 pixels under its neck) where it sits
			pose.translate(0.0F, -12.0F / 16.0F, 0.0F);
			Extras.sit(minime.getChild("head"), minime.getChild("right_arm"), minime.getChild("left_arm"), minime.getChild("right_leg"),
				minime.getChild("left_leg"), state.ageInTicks, side);
			//? if >=1.21.9 {
			Identifier skin = minimeSkin.body().texturePath();
			//?} else {
			/*Identifier skin = minimeSkin.texture();
			*///?}
			draw(pose, out, minime, skin, light, overlay);
			pose.popPose();
		}
	}

	//? if >=1.21.9 {
	private static void draw(final PoseStack pose, final net.minecraft.client.renderer.SubmitNodeCollector out, final ModelPart part, final Identifier texture,
		final int light, final int overlay) {
		out.submitModelPart(part, pose, RenderTypes.entityTranslucent(texture), light, overlay, null);
	}
	//?} else {
	/*private static void draw(final PoseStack pose, final net.minecraft.client.renderer.MultiBufferSource out, final ModelPart part, final Identifier texture,
		final int light, final int overlay) {
		part.render(pose, out.getBuffer(RenderTypes.entityTranslucent(texture)), light, overlay);
	}
	*///?}
}
//?} else {
/*import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerSkin;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.net.MistyPlayers;
import online.mistylauncher.client.ui.PlayerPreview;

// The cosmetics only Mistly Client has, on yourself, before 1.21.2 (no player render state): the
// layer looks at the player itself; the menus' player preview draws them too (draw)
public final class ExtrasLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
	private static final java.util.Map<Cosmetic, Shapes.Baked> HATS = new java.util.EnumMap<>(Cosmetic.class);
	private static final java.util.Map<Shapes.Shape, Shapes.Baked> WINGS = new java.util.HashMap<>();
	private static PlayerModel<LivingEntity> wide;
	private static PlayerModel<LivingEntity> slim;

	public ExtrasLayer(final RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
		super(parent);
	}

	@Override
	public void render(final PoseStack pose, final MultiBufferSource buffers, final int light, final AbstractClientPlayer player, final float limbSwing,
		final float limbSwingAmount, final float partialTicks, final float ageInTicks, final float headYaw, final float headPitch) {
		if (!MistyClient.config().cosmetics || player.isInvisible() || !MistyPlayers.isMisty(player.getUUID())) {
			return;
		}
		// yours, and the other Mistly players' (the Misty network says what they wear)
		PlayerModel<AbstractClientPlayer> model = this.getParentModel();
		java.util.UUID id = player.getUUID();
		PlayerSkin skin = MistyPlayers.isSelf(id) ? PlayerPreview.skin() : PlayerPreview.skin(player.getGameProfile());
		boolean cape = player.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.CAPE) && Cosmetics.hasCape(Cosmetics.dress(id, skin));
		draw(pose, buffers, model.head, model.body, MistyPlayers.outfit(id).hat(), MistyPlayers.wings(id), MistyPlayers.minime(id), ageInTicks, player.isFallFlying(), cape, light,
			LivingEntityRenderer.getOverlayCoords(player, 0.0F), MinimeSkin.skin(MistyPlayers.minimeSkin(id), skin));
	}

	// the cosmetics on this head and body (also drawn by the player preview of the menus)
	public static void draw(final PoseStack pose, final MultiBufferSource buffers, final ModelPart head, final ModelPart body, final Cosmetic hat,
		final String tint, final int side, final float ageInTicks, final boolean flying, final boolean cape, final int light, final int overlay) {
		draw(pose, buffers, head, body, hat, tint, side, ageInTicks, flying, cape, light, overlay, MinimeSkin.skin(MistyClient.config().minimeSkin, PlayerPreview.skin()));
	}

	// the same, the Minime in this skin (the player's it sits on)
	public static void draw(final PoseStack pose, final MultiBufferSource buffers, final ModelPart head, final ModelPart body, final Cosmetic hat,
		final String tint, final int side, final float ageInTicks, final boolean flying, final boolean cape, final int light, final int overlay, final PlayerSkin skin) {
		Shapes.Shape shape = Extras.hatShape(hat);
		if (shape != null) {
			Shapes.Baked baked = HATS.computeIfAbsent(hat, h -> Shapes.bake(shape));
			pose.pushPose();
			head.translateAndRotate(pose);
			if (hat == Cosmetic.BUNNY) {
				Extras.quiver(baked, ageInTicks);
			}
			if (hat == Cosmetic.HALO) {
				Extras.hover(baked, ageInTicks);
			}
			if (hat == Cosmetic.DARK_SHADES) {
				pose.scale(Extras.SHADES_SCALE, Extras.SHADES_SCALE, Extras.SHADES_SCALE);
			}
			// the halo glows: as bright in the dark as in the sun
			baked.root().render(pose, buffers.getBuffer(RenderType.entityTranslucent(Extras.hatTexture(hat))), hat == Cosmetic.HALO ? 0xF000F0 : light, overlay);
			pose.popPose();
		}
		if (tint != null) {
			pose.pushPose();
			body.translateAndRotate(pose);
			// against the back, or a little further when a cape hangs there
			pose.translate(0.0F, 0.0F, (cape ? 1.5F : 0.4F) / 16.0F);
			Shapes.Baked worn = WINGS.computeIfAbsent(Extras.wingsShape(tint), Shapes::bake);
			Extras.flap(worn, ageInTicks, flying);
			worn.root().render(pose, buffers.getBuffer(RenderType.entityTranslucent(Extras.wingsTexture(tint))), light, overlay);
			pose.popPose();
		}
		if (side != 0) {
			// a mini them: their skin, wide or slim arms like it
			PlayerModel<LivingEntity> minime = minime(skin.model() == PlayerSkin.Model.SLIM);
			pose.pushPose();
			body.translateAndRotate(pose);
			pose.translate(side * Extras.MINIME_X / 16.0F, Extras.MINIME_Y / 16.0F, Extras.MINIME_Z / 16.0F);
			pose.scale(Extras.MINIME_SCALE, Extras.MINIME_SCALE, Extras.MINIME_SCALE);
			// its hips (the legs' pivot, 12 pixels under its neck) where it sits
			pose.translate(0.0F, -12.0F / 16.0F, 0.0F);
			Extras.sit(minime.head, minime.rightArm, minime.leftArm, minime.rightLeg, minime.leftLeg, ageInTicks, side);
			// the layers of the skin (hat, jacket, sleeves, trousers) follow their parts
			minime.hat.copyFrom(minime.head);
			minime.jacket.copyFrom(minime.body);
			minime.rightSleeve.copyFrom(minime.rightArm);
			minime.leftSleeve.copyFrom(minime.leftArm);
			minime.rightPants.copyFrom(minime.rightLeg);
			minime.leftPants.copyFrom(minime.leftLeg);
			online.mistylauncher.client.compat.Versions.renderModel(minime, pose, buffers.getBuffer(RenderType.entityTranslucent(skin.texture())), light, overlay);
			pose.popPose();
		}
	}

	private static PlayerModel<LivingEntity> minime(final boolean slimArms) {
		if (slimArms) {
			if (slim == null) {
				slim = new PlayerModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(net.minecraft.client.model.geom.ModelLayers.PLAYER_SLIM), true);
				slim.young = false;
			}
			return slim;
		}
		if (wide == null) {
			wide = new PlayerModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(net.minecraft.client.model.geom.ModelLayers.PLAYER), false);
			wide.young = false;
		}
		return wide;
	}
}
*///?}
