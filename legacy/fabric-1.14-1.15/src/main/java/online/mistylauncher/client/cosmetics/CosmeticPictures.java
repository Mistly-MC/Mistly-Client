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

import net.minecraft.resources.ResourceLocation;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.Pictures;
import online.mistylauncher.client.draw.Model;
import online.mistylauncher.client.draw.Picture;
import online.mistylauncher.client.draw.Pixels;
import online.mistylauncher.client.draw.Sprites;

/** What one can wear, on its own, turned a little: its pictures in the wardrobe. */
public final class CosmeticPictures {
	private CosmeticPictures() {
	}

	/** A cape: one picture, or all those of a cape that moves (see {@link Cosmetics#frame}). */
	public static Sprites.Sprite[] cape(final Sprites sprites, final float size, final Cosmetic cape, final boolean moves) {
		if (cape == Cosmetic.TEAM_CAPE || cape == Cosmetic.SHATTERED_CAPE) {
			String folder = cape == Cosmetic.TEAM_CAPE ? "team" : "shattered";
			Sprites.Sprite[] frames = new Sprites.Sprite[moves ? Cosmetics.TEAM_FRAMES : 1];
			for (int i = 0; i < frames.length; i++) {
				frames[i] = cape(sprites, size, folder + (i < 10 ? "/frame_0" : "/frame_") + i);
			}
			return frames;
		}
		return new Sprites.Sprite[] {cape(sprites, size, cape == Cosmetic.EARLY_CAPE ? "early" : "misty")};
	}

	private static Sprites.Sprite cape(final Sprites sprites, final float size, final String name) {
		return sprites.made("cape/" + name, size, cape(file(MistyClient.id("textures/cape/" + name + ".png"))));
	}

	/** One of the account's official capes, from its texture. */
	public static Sprites.Sprite official(final Sprites sprites, final float size, final String id, final Pixels texture) {
		return sprites.made(id, size, cape(() -> texture));
	}

	private static Picture.Painter cape(final Model.Texture texture) {
		return new Model(texture, 64, 32).box(0, 0, false, -5.0F, -8.0F, -0.5F, 10.0F, 16.0F, 1.0F).seen(-0.42F, 0.12F);
	}

	public static Sprites.Sprite hat(final Sprites sprites, final float size, final Cosmetic hat) {
		Shapes.Shape shape = hat == Cosmetic.BUNNY ? Shapes.BUNNY_EARS : Extras.sharedHat(hat);
		ResourceLocation texture = shape == null ? MistyClient.id("textures/entity/cloudly.png") : hat == Cosmetic.BUNNY ? Extras.BUNNY_TEXTURE : Extras.hatTexture(hat);
		return sprites.made(hat.id(), size, Shapes.model(shape == null ? Shapes.CLOUDLY : shape, file(texture)).seen(0.55F, 0.3F));
	}

	/** Wings, told by their colour ({@link Extras#wings}); they are on the back: seen from behind. */
	public static Sprites.Sprite wings(final Sprites sprites, final float size, final String tint) {
		return sprites.made("wings/" + tint, size, Shapes.model(Extras.wingsShape(tint), file(Extras.wingsTexture(tint))).seen((float)Math.PI, 0.12F));
	}

	private static Model.Texture file(final ResourceLocation file) {
		return () -> Pictures.read(file);
	}
}
