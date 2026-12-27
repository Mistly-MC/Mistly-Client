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

import java.awt.Graphics;
import java.awt.image.BufferedImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.util.ResourceLocation;

/**
 * The skins of today on 1.7.10: the whole 64 × 64 picture, its second layer (jacket, sleeves,
 * trousers), the left arm and leg drawn from their own part of the skin, and slim arms.
 *
 * <ul>
 * <li>The game keeps its own 64 × 32 copy of each skin, as it always did: the heads on the
 * ground and the other mods that draw a skin see no change. Mistly keeps the whole picture beside
 * it, made when the skin arrives ({@link #made}, then {@link Holder}), and turns it into a texture
 * of its own the first time a player wearing it is drawn ({@link #texture}).</li>
 * <li>An old 64 × 32 skin is completed as the game does since 1.8: its right arm and leg copied,
 * mirrored, to the left ones.</li>
 * <li>Slim arms: the last two columns of the right arm's front are empty.</li>
 * </ul>
 */
public final class ModernSkins {
	/** The whole picture of the skin the game's thread just read, until the texture takes it, and whether its arms are slim. */
	public static final ThreadLocal<BufferedImage> MADE = new ThreadLocal<BufferedImage>();
	public static final ThreadLocal<Boolean> MADE_SLIM = new ThreadLocal<Boolean>();

	private static Model wide;
	private static Model slim;

	private ModernSkins() {
	}

	/** What a downloaded skin texture of the game keeps (ThreadDownloadImageData). */
	public interface Holder {
		BufferedImage misty$whole();

		ResourceLocation misty$texture();

		void misty$texture(ResourceLocation texture);

		boolean misty$slim();
	}

	/** The game's thread read a skin: its whole picture, kept for its texture. */
	public static void made(final BufferedImage source) {
		boolean whole = source != null && source.getWidth() == 64 && (source.getHeight() == 32 || source.getHeight() == 64);
		MADE.set(whole ? whole(source) : null);
		// read before the base of the arms is made opaque
		MADE_SLIM.set(whole && source.getHeight() == 64 && slim(source));
	}

	/** The skin as a 64 × 64 picture, as the game makes it since 1.8. */
	static BufferedImage whole(final BufferedImage source) {
		boolean legacy = source.getHeight() == 32;
		BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
		Graphics graphics = image.getGraphics();
		graphics.drawImage(source, 0, 0, null);
		if (legacy) {
			// the left leg and arm: the right ones, mirrored, face by face
			copy(graphics, image, 4, 16, 16, 32, 4, 4);
			copy(graphics, image, 8, 16, 16, 32, 4, 4);
			copy(graphics, image, 0, 20, 24, 32, 4, 12);
			copy(graphics, image, 4, 20, 16, 32, 4, 12);
			copy(graphics, image, 8, 20, 8, 32, 4, 12);
			copy(graphics, image, 12, 20, 16, 32, 4, 12);
			copy(graphics, image, 44, 16, -8, 32, 4, 4);
			copy(graphics, image, 48, 16, -8, 32, 4, 4);
			copy(graphics, image, 40, 20, 0, 32, 4, 12);
			copy(graphics, image, 44, 20, -8, 32, 4, 12);
			copy(graphics, image, 48, 20, -16, 32, 4, 12);
			copy(graphics, image, 52, 20, -8, 32, 4, 12);
		}
		graphics.dispose();
		int[] pixels = image.getRGB(0, 0, 64, 64, null, 0, 64);
		opaque(pixels, 0, 0, 32, 16);
		if (legacy) {
			transparent(pixels, 32, 0, 64, 32);
		}
		opaque(pixels, 0, 16, 64, 32);
		opaque(pixels, 16, 48, 48, 64);
		image.setRGB(0, 0, 64, 64, pixels, 0, 64);
		return image;
	}

	/** Slim arms: the skin as it came has no pixel in the last two columns of the right arm's base. */
	private static boolean slim(final BufferedImage source) {
		for (int y = 20; y < 32; y++) {
			if ((source.getRGB(54, y) >>> 24) != 0 || (source.getRGB(55, y) >>> 24) != 0) {
				return false;
			}
		}
		return true;
	}

	/** One face moved by (dx, dy) and mirrored, as 1.8's ImageBufferDownload does. */
	private static void copy(final Graphics graphics, final BufferedImage image, final int x, final int y, final int dx, final int dy, final int width,
		final int height) {
		int x1 = x + dx;
		int y1 = y + dy;
		graphics.drawImage(image, x1, y1, x1 + width, y1 + height, x + width, y, x, y + height, null);
	}

	private static void opaque(final int[] pixels, final int x0, final int y0, final int x1, final int y1) {
		for (int x = x0; x < x1; x++) {
			for (int y = y0; y < y1; y++) {
				pixels[x + y * 64] |= 0xFF000000;
			}
		}
	}

	/** The hat of an old skin saved without any transparency: made transparent (it would hide the head). */
	private static void transparent(final int[] pixels, final int x0, final int y0, final int x1, final int y1) {
		for (int x = x0; x < x1; x++) {
			for (int y = y0; y < y1; y++) {
				if ((pixels[x + y * 64] >>> 24) < 128) {
					return;
				}
			}
		}
		for (int x = x0; x < x1; x++) {
			for (int y = y0; y < y1; y++) {
				pixels[x + y * 64] &= 0x00FFFFFF;
			}
		}
	}

	private static Holder holder(final ResourceLocation skin) {
		if (skin == null) {
			return null;
		}
		ITextureObject texture = Minecraft.getMinecraft().getTextureManager().getTexture(skin);
		return texture instanceof Holder && ((Holder)texture).misty$whole() != null ? (Holder)texture : null;
	}

	/** The whole 64 × 64 texture of a skin of the game, null when there is none (yet): the game's model then. */
	public static ResourceLocation texture(final ResourceLocation skin) {
		Holder holder = holder(skin);
		if (holder == null) {
			return null;
		}
		ResourceLocation made = holder.misty$texture();
		if (made == null) {
			made = new ResourceLocation("misty", "skins64/" + skin.getResourcePath());
			Minecraft.getMinecraft().getTextureManager().loadTexture(made, new DynamicTexture(holder.misty$whole()));
			holder.misty$texture(made);
		}
		return made;
	}

	/** Slim arms, for a skin whose whole texture there is. */
	public static boolean slim(final ResourceLocation skin) {
		Holder holder = holder(skin);
		return holder != null && holder.misty$slim();
	}

	/** The player model for the whole skins, wide or slim, made once. */
	public static Model model(final boolean slimArms) {
		if (slimArms) {
			if (slim == null) {
				slim = new Model(true);
			}
			return slim;
		}
		if (wide == null) {
			wide = new Model(false);
		}
		return wide;
	}

	/** The player model of 1.8: 64 × 64, with the second layer over each part. */
	public static final class Model extends ModelBiped {
		public final ModelRenderer jacket;
		public final ModelRenderer rightSleeve;
		public final ModelRenderer leftSleeve;
		public final ModelRenderer rightPants;
		public final ModelRenderer leftPants;

		Model(final boolean slimArms) {
			super(0.0F, 0.0F, 64, 64);
			// the cape keeps its 64 × 32 texture
			this.bipedCloak = new ModelRenderer(this, 0, 0).setTextureSize(64, 32);
			this.bipedCloak.addBox(-5.0F, 0.0F, -1.0F, 10, 16, 1, 0.0F);
			int arm = slimArms ? 3 : 4;
			float armY = slimArms ? 2.5F : 2.0F;
			this.bipedRightArm = new ModelRenderer(this, 40, 16);
			this.bipedRightArm.addBox(slimArms ? -2.0F : -3.0F, -2.0F, -2.0F, arm, 12, 4, 0.0F);
			this.bipedRightArm.setRotationPoint(-5.0F, armY, 0.0F);
			this.bipedLeftArm = new ModelRenderer(this, 32, 48);
			this.bipedLeftArm.addBox(-1.0F, -2.0F, -2.0F, arm, 12, 4, 0.0F);
			this.bipedLeftArm.setRotationPoint(5.0F, armY, 0.0F);
			this.bipedLeftLeg = new ModelRenderer(this, 16, 48);
			this.bipedLeftLeg.addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, 0.0F);
			this.bipedLeftLeg.setRotationPoint(1.9F, 12.0F, 0.0F);
			this.jacket = new ModelRenderer(this, 16, 32);
			this.jacket.addBox(-4.0F, 0.0F, -2.0F, 8, 12, 4, 0.25F);
			this.rightSleeve = new ModelRenderer(this, 40, 32);
			this.rightSleeve.addBox(slimArms ? -2.0F : -3.0F, -2.0F, -2.0F, arm, 12, 4, 0.25F);
			this.leftSleeve = new ModelRenderer(this, 48, 48);
			this.leftSleeve.addBox(-1.0F, -2.0F, -2.0F, arm, 12, 4, 0.25F);
			this.rightPants = new ModelRenderer(this, 0, 32);
			this.rightPants.addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, 0.25F);
			this.leftPants = new ModelRenderer(this, 0, 48);
			this.leftPants.addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, 0.25F);
		}

		@Override
		public void render(final net.minecraft.entity.Entity entity, final float limbSwing, final float limbSwingAmount, final float age, final float headYaw,
			final float headPitch, final float scale) {
			super.render(entity, limbSwing, limbSwingAmount, age, headYaw, headPitch, scale);
			if (!this.isChild) {
				this.renderLayers(scale);
			}
		}

		/** The second layer, where the parts under it are now (after the pose and the emote). */
		public void renderLayers(final float scale) {
			follow(this.jacket, this.bipedBody);
			follow(this.rightSleeve, this.bipedRightArm);
			follow(this.leftSleeve, this.bipedLeftArm);
			follow(this.rightPants, this.bipedRightLeg);
			follow(this.leftPants, this.bipedLeftLeg);
			this.jacket.render(scale);
			this.rightSleeve.render(scale);
			this.leftSleeve.render(scale);
			this.rightPants.render(scale);
			this.leftPants.render(scale);
		}

		/** The right sleeve alone, over the arm seen in first person. */
		public void renderRightSleeve(final float scale) {
			follow(this.rightSleeve, this.bipedRightArm);
			this.rightSleeve.render(scale);
		}

		static void follow(final ModelRenderer layer, final ModelRenderer part) {
			layer.rotationPointX = part.rotationPointX;
			layer.rotationPointY = part.rotationPointY;
			layer.rotationPointZ = part.rotationPointZ;
			layer.rotateAngleX = part.rotateAngleX;
			layer.rotateAngleY = part.rotateAngleY;
			layer.rotateAngleZ = part.rotateAngleZ;
			layer.showModel = part.showModel;
		}
	}
}
