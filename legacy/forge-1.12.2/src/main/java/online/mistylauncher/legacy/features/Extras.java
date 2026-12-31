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

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.util.ResourceLocation;
import online.mistylauncher.client.draw.Model;
import online.mistylauncher.client.wear.DarkShades;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.ui.SelfSkin;

/**
 * The cosmetics only Mistly Client has for now, made for the Misty site: bunny ears, the mist
 * wings and the Minime, moving as there. The launcher and the Misty network do not know them yet,
 * so they are kept in Mistly's own settings and seen by every Mistly player
 * (the Mistly network carries them). Their shapes are the site's Blockbench models, in the game's model space.
 */
public final class Extras {
	public static final String BUNNY = "bunny";
	public static final String CHRISTMAS_HAT = "christmas_hat";
	public static final String WITCH_HAT = "witch_hat";
	public static final String WINGS = "mist_wings";
	public static final String DEMON_HORNS = "demon_horns";
	public static final String DEMON_WINGS = "demon_wings";
	public static final String HALO = "halo";
	/** Black sunglasses in one piece, close to the face. */
	public static final String DARK_SHADES = "dark_shades";
	public static final String ANGEL_WINGS = "angel_wings";
	/** The wings worn are told as their colour: these for the demon and the angel wings (they have no other). */
	public static final String DEMON = "demon";
	public static final String ANGEL = "angel";
	public static final String MINIME = "minime";

	/** Where a cosmetic is worn, in the wardrobe. */
	public static final String BACK = "back";
	public static final String HAT = "hat";
	public static final String WINGS_SLOT = "wings";
	public static final String PET = "pet";

	/** The colours of the mist wings, as on the Misty site: Mistly's first. */
	public static final String[] TINTS = {"misty", "crimson", "amethyst", "jade", "gold", "shadow", "snow"};
	/** The main colour of each (its membrane's), for the wardrobe. */
	public static final int[] SWATCHES = {0xFF5B8CF0, 0xFFA01A37, 0xFF8A3FD0, 0xFF1F9E66, 0xFFD0951F, 0xFF34344A, 0xFFD6DEEC};

	private static final ResourceLocation BUNNY_TEXTURE = new ResourceLocation("misty", "textures/entity/bunny_ears.png");
	private static final ResourceLocation CHRISTMAS_HAT_TEXTURE = new ResourceLocation("misty", "textures/entity/christmas_hat.png");
	private static final ResourceLocation WITCH_HAT_TEXTURE = new ResourceLocation("misty", "textures/entity/witch_hat.png");
	private static final ResourceLocation DEMON_HORNS_TEXTURE = new ResourceLocation("misty", "textures/entity/demon_horns.png");
	private static final ResourceLocation DEMON_WINGS_TEXTURE = new ResourceLocation("misty", "textures/entity/demon_wings.png");
	private static final ResourceLocation HALO_TEXTURE = new ResourceLocation("misty", "textures/entity/halo.png");
	private static final ResourceLocation DARK_SHADES_TEXTURE = new ResourceLocation("misty", "textures/entity/dark_shades.png");
	private static final ResourceLocation ANGEL_WINGS_TEXTURE = new ResourceLocation("misty", "textures/entity/angel_wings.png");

	/** Where the Minime sits, from the body's pivot (the neck), in pixels: its hips over the shoulder, a little outwards and back. */
	private static final float MINIME_X = 7.0F;
	private static final float MINIME_Y = -0.4F;
	private static final float MINIME_Z = 0.6F;
	private static final float MINIME_SCALE = 0.38F;

	private static ModelPlayer wide;
	private static ModelPlayer slim;

	private Extras() {
	}

	// ── what you wear ──

	/** What you wear on the head: the bunny ears, else the launcher's hat. */
	public static String hat() {
		return Allowed.filter(Config.get().bunny ? BUNNY : Outfit.hat());
	}

	/** A hat made from a shape (the Christmas hat, the witch hat, the demon horns, the halo), seen on every Mistly player. */
	public static boolean shapedHat(final String hat) {
		return CHRISTMAS_HAT.equals(hat) || WITCH_HAT.equals(hat) || DEMON_HORNS.equals(hat) || HALO.equals(hat) || DARK_SHADES.equals(hat);
	}

	/**
	 * A hat made from a shape on this head (called with the player model's transform applied):
	 * yours, and the other Mistly players' ones. Nothing for the other hats.
	 */
	public static void drawHat(final ModelRenderer head, final String hat) {
		if (!shapedHat(hat)) {
			return;
		}
		boolean halo = HALO.equals(hat);
		Shape shape = hatShape(hat).baked();
		float unit = 0.0625F;
		GlStateManager.pushMatrix();
		head.postRender(unit);
		Minecraft.getMinecraft().getTextureManager().bindTexture(hatTexture(hat));
		if (halo) {
			// the halo floats slowly up and down, and glows: as bright in the dark as in the sun
			shape.part("halo").rotationPointY = shape.rest("halo")[2] + (float)Math.sin(System.currentTimeMillis() / 1000.0 * 1.6) * 0.6F;
			float lightX = net.minecraft.client.renderer.OpenGlHelper.lastBrightnessX;
			float lightY = net.minecraft.client.renderer.OpenGlHelper.lastBrightnessY;
			net.minecraft.client.renderer.OpenGlHelper.setLightmapTextureCoords(net.minecraft.client.renderer.OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
			shape.root.render(unit);
			net.minecraft.client.renderer.OpenGlHelper.setLightmapTextureCoords(net.minecraft.client.renderer.OpenGlHelper.lightmapTexUnit, lightX, lightY);
		} else {
			shape.root.render(DARK_SHADES.equals(hat) ? unit * DarkShades.SCALE : unit);
		}
		GlStateManager.popMatrix();
	}

	/** What you wear in {@code slot}. */
	public static String worn(final String slot) {
		Config config = Config.get();
		if (WINGS_SLOT.equals(slot)) {
			return !config.wings ? Outfit.NONE : wingsWorn(config);
		}
		if (PET.equals(slot)) {
			return config.minime ? MINIME : Outfit.NONE;
		}
		return HAT.equals(slot) ? hat() : Outfit.back();
	}

	/** Puts on a cosmetic from the wardrobe ({@code NONE}: takes off what is worn in {@code slot}). */
	public static void equip(final String slot, final String chosen) {
		Config config = Config.get();
		if (WINGS_SLOT.equals(slot)) {
			config.wings = WINGS.equals(chosen) || DEMON_WINGS.equals(chosen) || ANGEL_WINGS.equals(chosen);
			if (config.wings) {
				config.wingsId = chosen;
			}
		} else if (PET.equals(slot)) {
			config.minime = MINIME.equals(chosen);
		} else if (HAT.equals(slot)) {
			// the bunny ears are kept here: the launcher's hat is taken off (it does not know them)
			config.bunny = BUNNY.equals(chosen);
			Outfit.equip(true, config.bunny ? Outfit.NONE : chosen);
		} else {
			Outfit.equip(false, chosen);
		}
		Config.save();
	}

	/** A colour of the wings, Mistly's when it is not one of them. */
	public static String tint(final String tint) {
		for (String known : TINTS) {
			if (known.equals(tint)) {
				return known;
			}
		}
		return TINTS[0];
	}

	/** The wings chosen (the mist wings when the setting names no other). */
	private static String wingsWorn(final Config config) {
		return DEMON_WINGS.equals(config.wingsId) || ANGEL_WINGS.equals(config.wingsId) ? config.wingsId : WINGS;
	}

	/**
	 * The colour of your wings ({@link #DEMON}, {@link #ANGEL}: the demon or angel wings), null: you
	 * wear none (or the cosmetics are turned off).
	 */
	public static String wings() {
		Config config = Config.get();
		if (!config.cape || !config.wings) {
			return null;
		}
		String worn = wingsWorn(config);
		if (!Allowed.has(worn)) {
			return null;
		}
		return WINGS.equals(worn) ? tint(config.wingsTint) : ANGEL_WINGS.equals(worn) ? ANGEL : DEMON;
	}

	/** These wings take a colour (the mist wings), not the demon nor the angel wings. */
	public static boolean tinted(final String tint) {
		return !DEMON.equals(tint) && !ANGEL.equals(tint);
	}

	/** The id of the wings told by {@code tint}, as the Misty site takes it. */
	public static String wingsId(final String tint) {
		return DEMON.equals(tint) ? DEMON_WINGS : ANGEL.equals(tint) ? ANGEL_WINGS : WINGS;
	}

	/** The wings a player wears from their id and colour ({@link #DEMON}, {@link #ANGEL} for those of one colour), null: none. */
	public static String wingsOf(final String id, final String tint) {
		if (DEMON_WINGS.equals(id)) {
			return DEMON;
		}
		if (ANGEL_WINGS.equals(id)) {
			return ANGEL;
		}
		return WINGS.equals(id) ? tint(tint) : null;
	}

	/** The shoulder your Minime sits on: 1 the left, -1 the right, 0 none. */
	public static int minime() {
		Config config = Config.get();
		return config.cape && config.minime && Allowed.has(MINIME) ? (config.minimeRight ? -1 : 1) : 0;
	}

	/** What one player wears that is drawn here: yours, or another Mistly player's as the site tells it. */
	public static final class Look {
		static final Look NOTHING = new Look(Outfit.NONE, null, 0, "", null, false);

		final String hat;
		/** The wings' colour, null: none. */
		final String wings;
		/** The Minime's shoulder: 1 the left, -1 the right, 0 none. */
		final int minime;
		/** The player whose skin the Minime wears ("": the wearer's own). */
		final String minimeSkin;
		/** The wearer's own skin (null: yours) and its arms. */
		final ResourceLocation skin;
		final boolean slim;

		Look(final String hat, final String wings, final int minime, final String minimeSkin, final ResourceLocation skin, final boolean slim) {
			this.hat = hat;
			this.wings = wings;
			this.minime = minime;
			this.minimeSkin = minimeSkin;
			this.skin = skin;
			this.slim = slim;
		}

		/** What you wear (the menus' preview too). */
		public static Look self() {
			return Config.get().cape ? new Look(hat(), wings(), minime(), Config.get().minimeSkin, null, false) : NOTHING;
		}

		/** What another player wears: nothing unless a Mistly player (and the cosmetics are shown). */
		public static Look of(final AbstractClientPlayer player) {
			if (!Config.get().cape) {
				return NOTHING;
			}
			java.util.UUID id = player.getUniqueID();
			if (!online.mistylauncher.legacy.net.MistyPlayers.isMisty(id)) {
				return NOTHING;
			}
			return new Look(online.mistylauncher.legacy.net.MistyPlayers.hat(id), online.mistylauncher.legacy.net.MistyPlayers.wings(id),
				online.mistylauncher.legacy.net.MistyPlayers.minime(id), online.mistylauncher.legacy.net.MistyPlayers.minimeSkin(id),
				player.getLocationSkin(), "slim".equals(player.getSkinType()));
		}

		/** The same, the wings folded away. */
		public Look withoutWings() {
			return new Look(this.hat, null, this.minime, this.minimeSkin, this.skin, this.slim);
		}

		boolean empty() {
			return !BUNNY.equals(this.hat) && !shapedHat(this.hat) && this.wings == null && this.minime == 0;
		}
	}

	// ── drawing them ──

	/**
	 * Draws a part with its back faces hidden: the game draws players with both, and the flat
	 * membranes of the wings would show their back through their front (dark stripes). The
	 * previews draw mirrored: the front faces then turn the other way.
	 */
	private static void oneSided(final ModelRenderer part, final float unit) {
		boolean cull = org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_CULL_FACE);
		java.nio.FloatBuffer m = org.lwjgl.BufferUtils.createFloatBuffer(16);
		org.lwjgl.opengl.GL11.glGetFloat(org.lwjgl.opengl.GL11.GL_MODELVIEW_MATRIX, m);
		float det = m.get(0) * (m.get(5) * m.get(10) - m.get(9) * m.get(6)) - m.get(4) * (m.get(1) * m.get(10) - m.get(9) * m.get(2))
			+ m.get(8) * (m.get(1) * m.get(6) - m.get(5) * m.get(2));
		org.lwjgl.opengl.GL11.glFrontFace(det < 0.0F ? org.lwjgl.opengl.GL11.GL_CW : org.lwjgl.opengl.GL11.GL_CCW);
		org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_CULL_FACE);
		part.render(unit);
		if (!cull) {
			org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_CULL_FACE);
		}
		org.lwjgl.opengl.GL11.glFrontFace(org.lwjgl.opengl.GL11.GL_CCW);
	}

	/**
	 * Your cosmetics on this head and body: called with the player model's transform applied (as
	 * its layers are drawn), also by the menus' player preview.
	 */
	public static void draw(final ModelRenderer head, final ModelRenderer body, final float ageInTicks, final boolean flying, final boolean cape) {
		draw(head, body, ageInTicks, flying, cape, Look.self());
	}

	/** {@code look}'s cosmetics on this head and body (yours, or another Mistly player's). */
	public static void draw(final ModelRenderer head, final ModelRenderer body, final float ageInTicks, final boolean flying, final boolean cape,
		final Look look) {
		float unit = 0.0625F;
		String tint = look.wings;
		int side = look.minime;
		boolean bunny = BUNNY.equals(look.hat);
		String shaped = shapedHat(look.hat) ? look.hat : null;
		if (!bunny && shaped == null && tint == null && side == 0) {
			return;
		}
		Minecraft minecraft = Minecraft.getMinecraft();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		if (bunny) {
			Shape ears = EARS_SHAPE.baked();
			GlStateManager.pushMatrix();
			head.postRender(unit);
			// the ears quiver
			float t = ageInTicks / 20.0F;
			ears.part("ear_left").rotateAngleZ = ears.rest("ear_left")[6] + (float)Math.sin(t * 2.2F) * 0.05F;
			ears.part("ear_right").rotateAngleZ = ears.rest("ear_right")[6] + (float)Math.sin(t * 2.2F + 1.3F) * 0.05F;
			minecraft.getTextureManager().bindTexture(BUNNY_TEXTURE);
			ears.root.render(unit);
			GlStateManager.popMatrix();
		}
		if (shaped != null) {
			drawHat(head, shaped);
		}
		if (tint != null) {
			Shape wings = wingsShape(tint).baked();
			GlStateManager.pushMatrix();
			body.postRender(unit);
			// against the back, or a little further when a cape hangs there
			GlStateManager.translate(0.0F, 0.0F, (cape ? 1.5F : 0.4F) / 16.0F);
			// they beat slowly (faster and wider while flying), folding back; the lower lobe a little late
			float t = ageInTicks / 20.0F;
			float speed = flying ? 6.0F : 2.2F;
			float amplitude = flying ? 0.8F : 0.35F;
			for (String wing : new String[] {"wing_left", "wing_right"}) {
				float rest = wings.rest(wing)[5];
				wings.part(wing).rotateAngleY = rest + Math.signum(rest) * amplitude * (0.5F + 0.5F * (float)Math.sin(t * speed));
				float tip = wings.rest(wing + "_tip")[6];
				wings.part(wing + "_tip").rotateAngleZ = tip + Math.signum(tip) * amplitude * 0.4F * (0.5F + 0.5F * (float)Math.sin(t * speed - 0.7F));
			}
			minecraft.getTextureManager().bindTexture(wingsTexture(tint));
			oneSided(wings.root, unit);
			GlStateManager.popMatrix();
		}
		if (side != 0) {
			// a mini you: your skin (or the player's chosen in the wardrobe), wide or slim arms like it
			String skinName = look.minimeSkin;
			ResourceLocation otherSkin = MinimeSkin.texture(skinName);
			ModelPlayer minime = minime(otherSkin != null ? MinimeSkin.slim(skinName) : look.skin != null ? look.slim : SelfSkin.slim());
			sit(minime, ageInTicks, side);
			GlStateManager.pushMatrix();
			body.postRender(unit);
			GlStateManager.translate(side * MINIME_X / 16.0F, MINIME_Y / 16.0F, MINIME_Z / 16.0F);
			GlStateManager.scale(MINIME_SCALE, MINIME_SCALE, MINIME_SCALE);
			// its hips (the legs' pivot, 12 pixels under its neck) where it sits
			GlStateManager.translate(0.0F, -12.0F / 16.0F, 0.0F);
			minecraft.getTextureManager().bindTexture(otherSkin != null ? otherSkin : look.skin != null ? look.skin : SelfSkin.texture());
			minime.bipedHead.render(unit);
			minime.bipedBody.render(unit);
			minime.bipedRightArm.render(unit);
			minime.bipedLeftArm.render(unit);
			minime.bipedRightLeg.render(unit);
			minime.bipedLeftLeg.render(unit);
			minime.bipedHeadwear.render(unit);
			minime.bipedBodyWear.render(unit);
			minime.bipedRightArmwear.render(unit);
			minime.bipedLeftArmwear.render(unit);
			minime.bipedRightLegwear.render(unit);
			minime.bipedLeftLegwear.render(unit);
			GlStateManager.popMatrix();
		}
		GlStateManager.disableBlend();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
	}

	private static ModelPlayer minime(final boolean slimArms) {
		if (slimArms) {
			if (slim == null) {
				slim = new ModelPlayer(0.0F, true);
			}
			return slim;
		}
		if (wide == null) {
			wide = new ModelPlayer(0.0F, false);
		}
		return wide;
	}

	/**
	 * The Minime astride the shoulder: its legs apart hanging in front, its arms resting on them
	 * and swaying a little, its head looking outwards, away from yours. {@code side}: 1 the left, -1 the right.
	 */
	private static void sit(final ModelPlayer model, final float ageInTicks, final int side) {
		float t = ageInTicks / 20.0F;
		model.bipedBody.rotateAngleX = 0.0F;
		model.bipedBody.rotateAngleY = 0.0F;
		model.bipedBody.rotateAngleZ = 0.0F;
		model.bipedRightLeg.rotateAngleX = -1.25F;
		model.bipedLeftLeg.rotateAngleX = -1.25F;
		model.bipedRightLeg.rotateAngleY = 0.0F;
		model.bipedLeftLeg.rotateAngleY = 0.0F;
		model.bipedRightLeg.rotateAngleZ = 0.38F;
		model.bipedLeftLeg.rotateAngleZ = -0.38F;
		float sway = (float)Math.sin(t * 2.0F) * 0.06F;
		model.bipedRightArm.rotateAngleX = -0.75F + sway;
		model.bipedLeftArm.rotateAngleX = -0.75F + sway;
		model.bipedRightArm.rotateAngleY = 0.0F;
		model.bipedLeftArm.rotateAngleY = 0.0F;
		model.bipedRightArm.rotateAngleZ = 0.12F;
		model.bipedLeftArm.rotateAngleZ = -0.12F;
		model.bipedHead.rotateAngleX = 0.0F;
		model.bipedHead.rotateAngleY = -((float)Math.sin(t * 0.8F) * 0.2F + side * 0.2F);
		model.bipedHead.rotateAngleZ = side * 0.05F;
		// the layers of the skin follow their parts
		copy(model.bipedHead, model.bipedHeadwear);
		copy(model.bipedBody, model.bipedBodyWear);
		copy(model.bipedRightArm, model.bipedRightArmwear);
		copy(model.bipedLeftArm, model.bipedLeftArmwear);
		copy(model.bipedRightLeg, model.bipedRightLegwear);
		copy(model.bipedLeftLeg, model.bipedLeftLegwear);
	}

	private static void copy(final ModelRenderer from, final ModelRenderer to) {
		to.rotateAngleX = from.rotateAngleX;
		to.rotateAngleY = from.rotateAngleY;
		to.rotateAngleZ = from.rotateAngleZ;
		to.rotationPointX = from.rotationPointX;
		to.rotationPointY = from.rotationPointY;
		to.rotationPointZ = from.rotationPointZ;
	}

	/** Drawn after the player's model, on every Mistly player. */
	public static final class Layer implements LayerRenderer<AbstractClientPlayer> {
		private final RenderPlayer renderer;

		public Layer(final RenderPlayer renderer) {
			this.renderer = renderer;
		}

		@Override
		public void doRenderLayer(final AbstractClientPlayer player, final float limbSwing, final float limbSwingAmount,
			final float partialTicks, final float ageInTicks, final float netHeadYaw, final float headPitch, final float scale) {
			if (player.isInvisible()) {
				return;
			}
			// every Mistly player's cosmetics (yours, the others' as the site tells them)
			boolean self = player == Minecraft.getMinecraft().player;
			Look look = self ? Look.self() : Look.of(player);
			if (look.empty()) {
				return;
			}
			GlStateManager.pushMatrix();
			if (player.isSneaking()) {
				GlStateManager.translate(0.0F, 0.2F, 0.0F);
			}
			ModelPlayer model = this.renderer.getMainModel();
			// the wings stand off the back when a cape hangs there
			draw(model.bipedHead, model.bipedBody, ageInTicks, player.isElytraFlying(), Cape.mistlyCape(player) || player.getLocationCape() != null, look);
			GlStateManager.popMatrix();
		}

		@Override
		public boolean shouldCombineTextures() {
			return false;
		}
	}

	private static Shape hatShape(final String hat) {
		return BUNNY.equals(hat) ? EARS_SHAPE : CHRISTMAS_HAT.equals(hat) ? CHRISTMAS_SHAPE : DEMON_HORNS.equals(hat) ? HORNS_SHAPE : HALO.equals(hat) ? HALO_SHAPE
			: DARK_SHADES.equals(hat) ? SHADES_SHAPE : WITCH_SHAPE;
	}

	private static ResourceLocation hatTexture(final String hat) {
		return BUNNY.equals(hat) ? BUNNY_TEXTURE : CHRISTMAS_HAT.equals(hat) ? CHRISTMAS_HAT_TEXTURE : DEMON_HORNS.equals(hat) ? DEMON_HORNS_TEXTURE
			: HALO.equals(hat) ? HALO_TEXTURE : DARK_SHADES.equals(hat) ? DARK_SHADES_TEXTURE : WITCH_HAT_TEXTURE;
	}

	private static Shape wingsShape(final String tint) {
		return DEMON.equals(tint) ? DEMON_WINGS_SHAPE : ANGEL.equals(tint) ? ANGEL_WINGS_SHAPE : WINGS_SHAPE;
	}

	private static ResourceLocation wingsTexture(final String tint) {
		return DEMON.equals(tint) ? DEMON_WINGS_TEXTURE : ANGEL.equals(tint) ? ANGEL_WINGS_TEXTURE : new ResourceLocation("misty", "textures/entity/wings/" + tint + ".png");
	}

	/** A hat (not Cloudly), and wings of this colour, for the pictures of the wardrobe. */
	static Model hatModel(final String hat) {
		return hatShape(hat).model(hatTexture(hat));
	}

	static Model wingsModel(final String tint) {
		return wingsShape(tint).model(wingsTexture(tint));
	}

	// ── their shapes: the site's Blockbench models, y down, the neck at 0, the front towards -z ──

	/**
	 * A model: its parts ({parent (-1: none), pivot x, y, z, rotation x, y, z}, named or not) and
	 * cubes ({part, texture u, v, mirrored, corner x, y, z, size x, y, z}); made into the game's
	 * model parts the first time it is drawn.
	 */
	private static final class Shape {
		private final int textureWidth;
		private final int textureHeight;
		private final String[] names;
		private final float[][] parts;
		private final float[][] boxes;
		private ModelRenderer root;
		private ModelRenderer[] made;

		Shape(final int textureWidth, final int textureHeight, final String[] names, final float[][] parts, final float[][] boxes) {
			this.textureWidth = textureWidth;
			this.textureHeight = textureHeight;
			this.names = names;
			this.parts = parts;
			this.boxes = boxes;
		}

		Shape baked() {
			if (this.root != null) {
				return this;
			}
			ModelBase model = new ModelBase() {
			};
			model.textureWidth = this.textureWidth;
			model.textureHeight = this.textureHeight;
			this.root = new ModelRenderer(model);
			this.made = new ModelRenderer[this.parts.length];
			for (int i = 0; i < this.parts.length; i++) {
				float[] p = this.parts[i];
				ModelRenderer part = new ModelRenderer(model);
				part.setRotationPoint(p[1], p[2], p[3]);
				part.rotateAngleX = p[4];
				part.rotateAngleY = p[5];
				part.rotateAngleZ = p[6];
				for (float[] b : this.boxes) {
					if ((int)b[0] == i) {
						part.setTextureOffset((int)b[1], (int)b[2]);
						part.mirror = b[3] != 0.0F;
						// a size with a half (the demon horns): the whole size, grown on every side
						float grow = (b[7] - (int)b[7]) / 2.0F;
						part.addBox(b[4] + grow, b[5] + grow, b[6] + grow, (int)b[7], (int)b[8], (int)b[9], grow);
					}
				}
				(p[0] < 0.0F ? this.root : this.made[(int)p[0]]).addChild(part);
				this.made[i] = part;
			}
			return this;
		}

		/** The same shape at rest, for a picture of it. */
		Model model(final ResourceLocation texture) {
			Model model = new Model(CosmeticPictures.file(texture), this.textureWidth, this.textureHeight);
			for (float[] b : this.boxes) {
				List<float[]> parts = new ArrayList<float[]>();
				for (int i = (int)b[0]; i >= 0; i = (int)this.parts[i][0]) {
					float[] p = this.parts[i];
					parts.add(new float[] {p[1], p[2], p[3], p[4], p[5], p[6]});
				}
				model.box((int)b[1], (int)b[2], b[3] != 0.0F, b[4], b[5], b[6], b[7], b[8], b[9], parts.toArray(new float[0][]));
			}
			return model;
		}

		private int index(final String name) {
			for (int i = 0; i < this.names.length; i++) {
				if (this.names[i].equals(name)) {
					return i;
				}
			}
			throw new IllegalArgumentException(name);
		}

		ModelRenderer part(final String name) {
			return this.made[this.index(name)];
		}

		/** The part as made: {parent, x, y, z, rotation x, y, z}. */
		float[] rest(final String name) {
			return this.parts[this.index(name)];
		}
	}

	/** Mist wings (mist_wings.bbmodel): on the body, the neck at 0. */
	private static final Shape WINGS_SHAPE = new Shape(128, 128, new String[] {"wing_left", "wing_left_tip", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "wing_right", "wing_right_tip", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "", ""}, new float[][] {
		{-1F, -1.5F, 2F, 2.2F, 0F, 0.17453F, 0F},
		{0F, -7.5F, -2.5F, 0F, 0F, 0F, 0.05236F},
		{1F, 0F, 0F, 0F, 0F, 0F, 0F},
		{1F, 0F, -0.3F, 1.2F, 0F, 0F, -0.13963F},
		{1F, -6.93188F, 0.67421F, 1.2F, 0F, 0F, -0.27925F},
		{0F, 0F, 0F, 0F, 0F, 0F, 0F},
		{0F, 0F, 0F, 1.1F, 0F, 0F, 0.61087F},
		{0F, -3.27661F, -2.29431F, 1.3F, 0F, 0F, 0.7854F},
		{0F, -3.27661F, -2.29431F, 1.3F, 0F, 0F, 1.309F},
		{0F, -4.31188F, -6.15801F, 1.3F, 0F, 0F, 1.13446F},
		{0F, -3.27661F, -2.29431F, 1.3F, 0F, 0F, 0.69813F},
		{0F, -7.10683F, -5.50824F, 1.3F, 0F, 0F, 0.5236F},
		{0F, -3.27661F, -2.29431F, 1.3F, 0F, 0F, 0.13963F},
		{0F, -9.21822F, -3.12934F, 1.3F, 0F, 0F, -0.03491F},
		{0F, -3.27661F, -2.29431F, 1.3F, 0F, 0F, -0.38397F},
		{0F, -9.7669F, 0.32794F, 1.3F, 0F, 0F, -0.55851F},
		{0F, -3.27661F, -2.29431F, 1.3F, 0F, 0F, -0.83776F},
		{0F, -7.96052F, 2.90771F, 1.3F, 0F, 0F, -0.97738F},
		{0F, -3.27661F, -2.29431F, 1.3F, 0F, 0F, -1.309F},
		{0F, -4.82952F, 3.50125F, 1.3F, 0F, 0F, -1.41372F},
		{0F, -3.27661F, -2.29431F, 1.2F, 0F, 0F, 0.11917F},
		{-1F, 1.5F, 2F, 2.2F, 0F, -0.17453F, 0F},
		{21F, 7.5F, -2.5F, 0F, 0F, 0F, -0.05236F},
		{22F, 0F, 0F, 0F, 0F, 0F, 0F},
		{22F, 0F, -0.3F, 1.2F, 0F, 0F, 0.13963F},
		{22F, 6.93188F, 0.67421F, 1.2F, 0F, 0F, 0.27925F},
		{21F, 0F, 0F, 0F, 0F, 0F, 0F},
		{21F, 0F, 0F, 1.1F, 0F, 0F, -0.61087F},
		{21F, 3.27661F, -2.29431F, 1.3F, 0F, 0F, -0.7854F},
		{21F, 3.27661F, -2.29431F, 1.3F, 0F, 0F, -1.309F},
		{21F, 4.31188F, -6.15801F, 1.3F, 0F, 0F, -1.13446F},
		{21F, 3.27661F, -2.29431F, 1.3F, 0F, 0F, -0.69813F},
		{21F, 7.10683F, -5.50824F, 1.3F, 0F, 0F, -0.5236F},
		{21F, 3.27661F, -2.29431F, 1.3F, 0F, 0F, -0.13963F},
		{21F, 9.21822F, -3.12934F, 1.3F, 0F, 0F, 0.03491F},
		{21F, 3.27661F, -2.29431F, 1.3F, 0F, 0F, 0.38397F},
		{21F, 9.7669F, 0.32794F, 1.3F, 0F, 0F, 0.55851F},
		{21F, 3.27661F, -2.29431F, 1.3F, 0F, 0F, 0.83776F},
		{21F, 7.96052F, 2.90771F, 1.3F, 0F, 0F, 0.97738F},
		{21F, 3.27661F, -2.29431F, 1.3F, 0F, 0F, 1.309F},
		{21F, 4.82952F, 3.50125F, 1.3F, 0F, 0F, 1.41372F},
		{21F, 3.27661F, -2.29431F, 1.2F, 0F, 0F, -0.11917F}}, new float[][] {
		{2F, 20F, 0F, 0F, -8F, -0.5F, 0.05F, 8F, 10F, 0F},
		{3F, 40F, 45F, 0F, -7F, -0.5F, -0.5F, 7F, 1F, 1F},
		{4F, 57F, 45F, 0F, -2F, -0.5F, -0.5F, 2F, 1F, 1F},
		{5F, 0F, 0F, 0F, -8.5F, -3F, 0F, 9F, 10F, 0F},
		{6F, 0F, 40F, 0F, -4F, -1F, -1F, 4F, 2F, 2F},
		{7F, 13F, 40F, 0F, -1F, -1F, -1F, 2F, 2F, 2F},
		{8F, 22F, 40F, 0F, -4F, -0.5F, -0.5F, 4F, 1F, 1F},
		{9F, 33F, 40F, 0F, -2F, -0.5F, -0.5F, 2F, 1F, 1F},
		{10F, 40F, 40F, 0F, -5F, -0.5F, -0.5F, 5F, 1F, 1F},
		{11F, 53F, 40F, 0F, -2F, -0.5F, -0.5F, 2F, 1F, 1F},
		{12F, 60F, 40F, 0F, -6F, -0.5F, -0.5F, 6F, 1F, 1F},
		{13F, 75F, 40F, 0F, -2F, -0.5F, -0.5F, 2F, 1F, 1F},
		{14F, 82F, 40F, 0F, -7F, -0.5F, -0.5F, 7F, 1F, 1F},
		{15F, 99F, 40F, 0F, -2F, -0.5F, -0.5F, 2F, 1F, 1F},
		{16F, 106F, 40F, 0F, -7F, -0.5F, -0.5F, 7F, 1F, 1F},
		{17F, 0F, 45F, 0F, -2F, -0.5F, -0.5F, 2F, 1F, 1F},
		{18F, 7F, 45F, 0F, -6F, -0.5F, -0.5F, 6F, 1F, 1F},
		{19F, 22F, 45F, 0F, -2F, -0.5F, -0.5F, 2F, 1F, 1F},
		{20F, 29F, 45F, 0F, -4F, -0.5F, -0.5F, 4F, 1F, 1F},
		{23F, 20F, 0F, 1F, 0F, -0.5F, 0.05F, 8F, 10F, 0F},
		{24F, 40F, 45F, 1F, 0F, -0.5F, -0.5F, 7F, 1F, 1F},
		{25F, 57F, 45F, 1F, 0F, -0.5F, -0.5F, 2F, 1F, 1F},
		{26F, 0F, 0F, 1F, -0.5F, -3F, 0F, 9F, 10F, 0F},
		{27F, 0F, 40F, 1F, 0F, -1F, -1F, 4F, 2F, 2F},
		{28F, 13F, 40F, 1F, -1F, -1F, -1F, 2F, 2F, 2F},
		{29F, 22F, 40F, 1F, 0F, -0.5F, -0.5F, 4F, 1F, 1F},
		{30F, 33F, 40F, 1F, 0F, -0.5F, -0.5F, 2F, 1F, 1F},
		{31F, 40F, 40F, 1F, 0F, -0.5F, -0.5F, 5F, 1F, 1F},
		{32F, 53F, 40F, 1F, 0F, -0.5F, -0.5F, 2F, 1F, 1F},
		{33F, 60F, 40F, 1F, 0F, -0.5F, -0.5F, 6F, 1F, 1F},
		{34F, 75F, 40F, 1F, 0F, -0.5F, -0.5F, 2F, 1F, 1F},
		{35F, 82F, 40F, 1F, 0F, -0.5F, -0.5F, 7F, 1F, 1F},
		{36F, 99F, 40F, 1F, 0F, -0.5F, -0.5F, 2F, 1F, 1F},
		{37F, 106F, 40F, 1F, 0F, -0.5F, -0.5F, 7F, 1F, 1F},
		{38F, 0F, 45F, 1F, 0F, -0.5F, -0.5F, 2F, 1F, 1F},
		{39F, 7F, 45F, 1F, 0F, -0.5F, -0.5F, 6F, 1F, 1F},
		{40F, 22F, 45F, 1F, 0F, -0.5F, -0.5F, 2F, 1F, 1F},
		{41F, 29F, 45F, 1F, 0F, -0.5F, -0.5F, 4F, 1F, 1F}});

/** Christmas hat (christmas_hat.bbmodel): on the head, the neck at 0. */
	private static final Shape CHRISTMAS_SHAPE = new Shape(64, 32, new String[] {"christmas_hat", "brim", "body", "top", "tip", "pompom"}, new float[][] {
		{-1F, 0F, 0F, 0F, 0F, 0F, 0F},
		{0F, 0F, -6F, 0F, 0F, 0F, 0F},
		{0F, 0F, -6F, 0F, -0.08727F, 0F, -0.17453F},
		{0F, 0F, -6F, 0F, -0.34907F, 0F, -0.2618F},
		{0F, 0F, -6F, 0F, 0.2618F, 0F, 0F},
		{0F, 0F, -6F, 0F, 0F, -0.17453F, 0F}}, new float[][] {
		{1F, 0F, 0F, 0F, -5F, -3F, -5F, 10F, 3F, 10F},
		{2F, 0F, 19F, 0F, -4.04742F, -5.77254F, -4.67227F, 9F, 4F, 9F},
		{3F, 36F, 23F, 0F, -3.1589F, -7.78139F, -3.69072F, 6F, 3F, 6F},
		{4F, 56F, 6F, 0F, -5.5F, -4.44769F, 3.99311F, 2F, 5F, 2F},
		{5F, 52F, 0F, 0F, -4.85425F, -1.5F, 3.88095F, 3F, 3F, 3F}});

	/** Witch hat (witch_hat.bbmodel): on the head, the neck at 0. */
	private static final Shape WITCH_SHAPE = new Shape(64, 64, new String[] {"witch_hat", "brim", "cone_base", "cone_mid", "tip", "buckle"}, new float[][] {
		{-1F, 0F, 0F, 0F, 0F, 0F, 0F},
		{0F, 0F, -7F, 0F, 0F, -0.08727F, 0.08727F},
		{0F, 0F, -7F, 0F, -0.08727F, 0F, 0.17453F},
		{0F, 0F, -7F, 0F, -0.2618F, 0F, -0.2618F},
		{0F, 0F, -7F, 0F, -0.43633F, 0F, -1.22173F},
		{0F, 0F, -7F, 0F, -0.08727F, 0F, 0F}}, new float[][] {
		{1F, 0F, 0F, 0F, -6.00198F, -2.04359F, -6.00182F, 12F, 2F, 12F},
		{2F, 0F, 14F, 0F, -3.30241F, -6.17767F, -3.20565F, 6F, 5F, 6F},
		{3F, 24F, 14F, 0F, -0.2862F, -8.15947F, -3.27221F, 5F, 4F, 5F},
		{4F, 44F, 14F, 0F, 5.54459F, -6.32418F, -1.66775F, 3F, 4F, 3F},
		{5F, 0F, 25F, 0F, -1.5F, -4.18925F, -3.61742F, 4F, 3F, 1F}});

	/** Bunny ears (bunny_ears.bbmodel): on the head, the neck at 0. */
	private static final Shape EARS_SHAPE = new Shape(64, 64, new String[] {"bunny_ears", "ear_left", "", "", "", "ear_right", "", "", ""}, new float[][] {
		{-1F, 0F, -8F, 0F, 0F, 0F, 0F},
		{0F, 2.6F, 0F, 0.5F, 0.13963F, 0F, 0.24435F},
		{1F, 0F, 0F, 0F, 0F, 0F, 0F},
		{1F, 0F, -7F, 0F, 0.24435F, 0F, 0F},
		{1F, 0F, 0F, 0F, 0F, 0F, 0F},
		{0F, -2.6F, 0F, 0.5F, 0.13963F, 0F, -0.24435F},
		{5F, 0F, 0F, 0F, 0F, 0F, 0F},
		{5F, 0F, -7F, 0F, 0.24435F, 0F, 0F},
		{5F, 0F, 0F, 0F, 0F, 0F, 0F}}, new float[][] {
		{2F, 0F, 0F, 0F, -2F, -7F, -0.5F, 4F, 7F, 1F},
		{3F, 0F, 9F, 0F, -2F, -6F, -0.5F, 4F, 6F, 1F},
		{4F, 32F, 0F, 0F, -2.5F, -0.5F, -1F, 5F, 1F, 2F},
		{6F, 16F, 0F, 0F, -2F, -7F, -0.5F, 4F, 7F, 1F},
		{7F, 16F, 9F, 0F, -2F, -6F, -0.5F, 4F, 6F, 1F},
		{8F, 32F, 4F, 0F, -2.5F, -0.5F, -1F, 5F, 1F, 2F}});

	/**
	 * Demon wings: on the body, the neck at 0, the part names of the mist wings (they beat the same
	 * way; their tip, at the wrist, holds nothing: the wing is one piece, no gap can open in it).
	 * One membrane a side, its scalloped edge drawn in the texture, and the bones in 3D over it:
	 * the arm rising to the wrist, a claw there leaning outwards, and three fingers hanging from
	 * it, longer towards the outside, each ending in a claw.
	 */
	private static final Shape DEMON_WINGS_SHAPE = new Shape(64, 64, new String[] {"wing_left", "wing_left_tip", "", "", "", "", "", "", "", "wing_right", "wing_right_tip", "", "", "", "", "", "", ""}, new float[][] {
		{-1F, -1F, 1F, 2.4F, 0F, 0.3F, 0.05F},
		{0F, -11F, -4.5F, 0F, 0F, 0F, 0F},
		{0F, 0F, 1.5F, 0F, 0F, 0F, 0.4996F},
		{0F, 0F, 1.5F, 0F, 0F, 0F, 0F},
		{0F, -11F, -4.5F, 0F, 0F, 0F, 0F},
		{0F, -11F, -4.5F, 0F, 0F, 0F, -0.919F},
		{0F, -11F, -4.5F, 0F, 0F, 0F, -1.367F},
		{0F, -11F, -4.5F, 0F, 0F, 0F, -1.865F},
		{0F, -11F, -4.5F, 0F, 0F, 0F, -0.7F},
		{-1F, 1F, 1F, 2.4F, 0F, -0.3F, -0.05F},
		{9F, 11F, -4.5F, 0F, 0F, 0F, 0F},
		{9F, 0F, 1.5F, 0F, 0F, 0F, -0.4996F},
		{9F, 0F, 1.5F, 0F, 0F, 0F, 0F},
		{9F, 11F, -4.5F, 0F, 0F, 0F, 0F},
		{9F, 11F, -4.5F, 0F, 0F, 0F, 0.919F},
		{9F, 11F, -4.5F, 0F, 0F, 0F, 1.367F},
		{9F, 11F, -4.5F, 0F, 0F, 0F, 1.865F},
		{9F, 11F, -4.5F, 0F, 0F, 0F, 0.7F}}, new float[][] {
		{0F, 0F, 0F, 0F, -20F, -7F, 0F, 20F, 20F, 0F},
		{2F, 0F, 41F, 0F, -12F, -1F, -1F, 12F, 2F, 2F},
		{3F, 32F, 41F, 0F, -1.5F, -1.5F, -1.5F, 3F, 3F, 3F},
		{4F, 46F, 41F, 0F, -1F, -1F, -1F, 2F, 2F, 2F},
		{8F, 56F, 41F, 0F, -0.5F, -3F, -0.5F, 1F, 2F, 1F},
		{5F, 0F, 47F, 0F, -14F, -0.5F, -0.5F, 14F, 1F, 1F},
		{5F, 56F, 45F, 0F, -15F, -0.5F, -0.5F, 1F, 1F, 1F},
		{6F, 0F, 50F, 0F, -15F, -0.5F, -0.5F, 15F, 1F, 1F},
		{6F, 56F, 45F, 0F, -16F, -0.5F, -0.5F, 1F, 1F, 1F},
		{7F, 0F, 53F, 0F, -17F, -0.5F, -0.5F, 17F, 1F, 1F},
		{7F, 56F, 45F, 0F, -18F, -0.5F, -0.5F, 1F, 1F, 1F},
		{9F, 0F, 0F, 1F, 0F, -7F, 0F, 20F, 20F, 0F},
		{11F, 0F, 41F, 1F, 0F, -1F, -1F, 12F, 2F, 2F},
		{12F, 32F, 41F, 1F, -1.5F, -1.5F, -1.5F, 3F, 3F, 3F},
		{13F, 46F, 41F, 1F, -1F, -1F, -1F, 2F, 2F, 2F},
		{17F, 56F, 41F, 1F, -0.5F, -3F, -0.5F, 1F, 2F, 1F},
		{14F, 0F, 47F, 1F, 0F, -0.5F, -0.5F, 14F, 1F, 1F},
		{14F, 56F, 45F, 1F, 14F, -0.5F, -0.5F, 1F, 1F, 1F},
		{15F, 0F, 50F, 1F, 0F, -0.5F, -0.5F, 15F, 1F, 1F},
		{15F, 56F, 45F, 1F, 15F, -0.5F, -0.5F, 1F, 1F, 1F},
		{16F, 0F, 53F, 1F, 0F, -0.5F, -0.5F, 17F, 1F, 1F},
		{16F, 56F, 45F, 1F, 17F, -0.5F, -0.5F, 1F, 1F, 1F}});

	/** Demon horns: on the head, the neck at 0; four segments a side, outwards and then back. */
	/**
	 * Angel wings: the frame of the demon wings (they beat the same way), a panel of feathers a side
	 * drawn in the texture, rising high over the shoulder, and over it the feathers in 3D, sweeping
	 * down and out, the longest outside, the arm along the top with its golden edge.
	 */
	private static final Shape ANGEL_WINGS_SHAPE = new Shape(64, 64, new String[] {"wing_left", "wing_left_tip", "", "", "", "", "", "", "", "", "wing_right", "wing_right_tip", "", "", "", "", "", "", "", ""}, new float[][] {
		{-1F, -1F, 1F, 2.4F, 0F, 0.3F, 0.05F},
		{0F, -10F, -6.5F, 0F, 0F, 0F, 0F},
		{0F, 0F, 1F, 0F, 0F, 0F, 0.6F},
		{0F, 0F, 1F, 0F, 0F, 0F, 0F},
		{0F, -10.8333F, -4.89474F, 0F, 0F, 0F, -1.1113F},
		{0F, -9.75F, -4.47368F, 0F, 0F, 0F, -1.1891F},
		{0F, -8.33333F, -3.77193F, 0F, 0F, 0F, -1.2634F},
		{0F, -6.66667F, -2.78947F, 0F, 0F, 0F, -1.3463F},
		{0F, -4.83333F, -1.52632F, 0F, 0F, 0F, -1.4564F},
		{0F, -2.83333F, 0.01754F, 0F, 0F, 0F, -1.6235F},
		{-1F, 1F, 1F, 2.4F, 0F, -0.3F, -0.05F},
		{10F, 10F, -6.5F, 0F, 0F, 0F, 0F},
		{10F, 0F, 1F, 0F, 0F, 0F, -0.6F},
		{10F, 0F, 1F, 0F, 0F, 0F, 0F},
		{10F, 10.8333F, -4.89474F, 0F, 0F, 0F, 1.1113F},
		{10F, 9.75F, -4.47368F, 0F, 0F, 0F, 1.1891F},
		{10F, 8.33333F, -3.77193F, 0F, 0F, 0F, 1.2634F},
		{10F, 6.66667F, -2.78947F, 0F, 0F, 0F, 1.3463F},
		{10F, 4.83333F, -1.52632F, 0F, 0F, 0F, 1.4564F},
		{10F, 2.83333F, 0.01754F, 0F, 0F, 0F, 1.6235F}}, new float[][] {
		{0F, 0F, 0F, 0F, -20F, -7F, 0F, 20F, 20F, 0F},
		{2F, 0F, 55F, 0F, -12F, -1F, -1F, 12F, 2F, 2F},
		{3F, 40F, 55F, 0F, -1.5F, -1.5F, -1.5F, 3F, 3F, 3F},
		{4F, 0F, 30F, 0F, -18F, -1F, -0.5F, 18F, 2F, 1F},
		{5F, 0F, 34F, 0F, -16F, -1F, -0.5F, 16F, 2F, 1F},
		{6F, 0F, 38F, 0F, -13F, -1F, -0.5F, 13F, 2F, 1F},
		{7F, 0F, 42F, 0F, -11F, -1F, -0.5F, 11F, 2F, 1F},
		{8F, 0F, 46F, 0F, -8F, -1F, -0.5F, 8F, 2F, 1F},
		{9F, 0F, 50F, 0F, -6F, -1F, -0.5F, 6F, 2F, 1F},
		{10F, 0F, 0F, 1F, 0F, -7F, 0F, 20F, 20F, 0F},
		{12F, 0F, 55F, 1F, 0F, -1F, -1F, 12F, 2F, 2F},
		{13F, 40F, 55F, 1F, -1.5F, -1.5F, -1.5F, 3F, 3F, 3F},
		{14F, 0F, 30F, 1F, 0F, -1F, -0.5F, 18F, 2F, 1F},
		{15F, 0F, 34F, 1F, 0F, -1F, -0.5F, 16F, 2F, 1F},
		{16F, 0F, 38F, 1F, 0F, -1F, -0.5F, 13F, 2F, 1F},
		{17F, 0F, 42F, 1F, 0F, -1F, -0.5F, 11F, 2F, 1F},
		{18F, 0F, 46F, 1F, 0F, -1F, -0.5F, 8F, 2F, 1F},
		{19F, 0F, 50F, 1F, 0F, -1F, -0.5F, 6F, 2F, 1F}});

	/** The halo: a ring of eight pieces floating over the head, leaning back a little. */
	private static final Shape HALO_SHAPE = new Shape(32, 32, new String[] {"halo", "", "", "", "", "", "", "", ""}, new float[][] {
		{-1F, 0F, -11F, 0F, -0.2F, 0F, 0F},
		{0F, 0F, 0F, 0F, 0F, 0F, 0F},
		{0F, 0F, 0F, 0F, 0F, 0.7854F, 0F},
		{0F, 0F, 0F, 0F, 0F, 1.5708F, 0F},
		{0F, 0F, 0F, 0F, 0F, 2.35619F, 0F},
		{0F, 0F, 0F, 0F, 0F, 3.14159F, 0F},
		{0F, 0F, 0F, 0F, 0F, 3.92699F, 0F},
		{0F, 0F, 0F, 0F, 0F, 4.71239F, 0F},
		{0F, 0F, 0F, 0F, 0F, 5.49779F, 0F}}, new float[][] {
		{1F, 0F, 0F, 0F, -2F, -0.5F, -5F, 4F, 1F, 1F},
		{2F, 0F, 0F, 0F, -2F, -0.5F, -5F, 4F, 1F, 1F},
		{3F, 0F, 0F, 0F, -2F, -0.5F, -5F, 4F, 1F, 1F},
		{4F, 0F, 0F, 0F, -2F, -0.5F, -5F, 4F, 1F, 1F},
		{5F, 0F, 0F, 0F, -2F, -0.5F, -5F, 4F, 1F, 1F},
		{6F, 0F, 0F, 0F, -2F, -0.5F, -5F, 4F, 1F, 1F},
		{7F, 0F, 0F, 0F, -2F, -0.5F, -5F, 4F, 1F, 1F},
		{8F, 0F, 0F, 0F, -2F, -0.5F, -5F, 4F, 1F, 1F}});

	private static final Shape SHADES_SHAPE = new Shape(64, 64, new String[] {"dark_shades"}, DarkShades.PARTS, DarkShades.BOXES);

	private static final Shape HORNS_SHAPE = new Shape(32, 32, new String[] {"demon_horns", "horn_left", "", "", "", "horn_right", "", "", ""}, new float[][] {
		{-1F, 0F, -8F, 0F, 0F, 0F, 0F},
		{0F, -2.5F, 0F, -1F, -0.25F, 0F, -0.35F},
		{1F, 0F, -2.5F, 0F, -0.4F, 0F, -0.3F},
		{2F, 0F, -2F, 0F, -0.5F, 0F, -0.15F},
		{3F, 0F, -2.5F, 0F, -0.6F, 0F, 0.1F},
		{0F, 2.5F, 0F, -1F, -0.25F, 0F, 0.35F},
		{5F, 0F, -2.5F, 0F, -0.4F, 0F, 0.3F},
		{6F, 0F, -2F, 0F, -0.5F, 0F, 0.15F},
		{7F, 0F, -2.5F, 0F, -0.6F, 0F, -0.1F}}, new float[][] {
		{1F, 0F, 0F, 0F, -1.25F, -2.5F, -1.25F, 2.5F, 2.5F, 2.5F},
		{2F, 0F, 6F, 0F, -1F, -2F, -1F, 2F, 2F, 2F},
		{3F, 0F, 11F, 0F, -0.75F, -2.5F, -0.75F, 1.5F, 2.5F, 1.5F},
		{4F, 0F, 15F, 0F, -0.5F, -2F, -0.5F, 1F, 2F, 1F},
		{5F, 0F, 0F, 1F, -1.25F, -2.5F, -1.25F, 2.5F, 2.5F, 2.5F},
		{6F, 0F, 6F, 1F, -1F, -2F, -1F, 2F, 2F, 2F},
		{7F, 0F, 11F, 1F, -0.75F, -2.5F, -0.75F, 1.5F, 2.5F, 1.5F},
		{8F, 0F, 15F, 1F, -0.5F, -2F, -0.5F, 1F, 2F, 1F}});
}
