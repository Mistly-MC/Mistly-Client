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

import java.util.UUID;
import net.minecraft.world.entity.player.PlayerSkin;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.net.MistyPlayers;
import org.jspecify.annotations.Nullable;

/**
 * Puts the Misty capes and elytra on the players who wear them (the hats are a layer: {@link CloudHatLayer}).
 *
 * <p>Since 1.21.9 a skin's textures are {@code ClientAsset.Texture}; before, plain texture ids.
 */
public final class Cosmetics {
	//? if >=1.21.9 {
	/** {@code assets/misty/textures/cape/misty.png}: cape and elytra on one 64 × 32 texture, like Mojang's. */
	private static final net.minecraft.core.ClientAsset.Texture MISTY = new net.minecraft.core.ClientAsset.ResourceTexture(MistyClient.id("cape/misty"));
	/** {@code assets/misty/textures/cape/early.png}: the early player cape and its elytra. */
	private static final net.minecraft.core.ClientAsset.Texture EARLY = new net.minecraft.core.ClientAsset.ResourceTexture(MistyClient.id("cape/early"));
	/**
	 * {@code assets/misty/textures/cape/team/frame_NN.png}: the frames of the Mistly team cape, at
	 * four times the size of the others (256 × 128) for its writing and flames.
	 */
	private static final net.minecraft.core.ClientAsset.Texture[] TEAM = new net.minecraft.core.ClientAsset.Texture[Cosmetics.TEAM_FRAMES];
	/** {@code assets/misty/textures/cape/shattered/frame_NN.png}: the Shattered SMP cape, animated like the team's, at eight times the size (512 × 256). */
	private static final net.minecraft.core.ClientAsset.Texture[] SHATTERED = new net.minecraft.core.ClientAsset.Texture[Cosmetics.TEAM_FRAMES];
	//?} else {
	/*private static final net.minecraft.resources.Identifier MISTY = MistyClient.id("textures/cape/misty.png");
	private static final net.minecraft.resources.Identifier EARLY = MistyClient.id("textures/cape/early.png");
	private static final net.minecraft.resources.Identifier[] TEAM = new net.minecraft.resources.Identifier[Cosmetics.TEAM_FRAMES];
	private static final net.minecraft.resources.Identifier[] SHATTERED = new net.minecraft.resources.Identifier[Cosmetics.TEAM_FRAMES];
	*///?}

	/** The team and Shattered SMP capes are animated: this many frames, each shown this long. */
	static final int TEAM_FRAMES = 24;
	private static final long TEAM_FRAME_MS = 70L;

	static {
		for (int i = 0; i < TEAM_FRAMES; i++) {
			String frame = "/frame_" + (i < 10 ? "0" : "") + i;
			//? if >=1.21.9 {
			TEAM[i] = new net.minecraft.core.ClientAsset.ResourceTexture(MistyClient.id("cape/team" + frame));
			SHATTERED[i] = new net.minecraft.core.ClientAsset.ResourceTexture(MistyClient.id("cape/shattered" + frame));
			//?} else {
			/*TEAM[i] = MistyClient.id("textures/cape/team" + frame + ".png");
			SHATTERED[i] = MistyClient.id("textures/cape/shattered" + frame + ".png");
			*///?}
		}
	}

	private Cosmetics() {
	}

	//? if >=1.21.9 {
	/** The Misty cape and elytra texture (shown in the menu and the wardrobe). */
	public static net.minecraft.core.ClientAsset.Texture texture() {
		return MISTY;
	}

	/** The texture of a cape or elytra cosmetic, null for the others. */
	public static net.minecraft.core.ClientAsset.@Nullable Texture texture(final Cosmetic cosmetic) {
	//?} else {
	/*public static net.minecraft.resources.Identifier texture() {
		return MISTY;
	}

	public static net.minecraft.resources.@Nullable Identifier texture(final Cosmetic cosmetic) {
	*///?}
		return switch (cosmetic) {
			case CAPE, ELYTRA -> MISTY;
			case EARLY_CAPE -> EARLY;
			// the frame of now: every player wearing it burns in step
			case TEAM_CAPE -> TEAM[frame()];
			case SHATTERED_CAPE -> SHATTERED[frame()];
			case NONE, CLOUDLY, BUNNY, CHRISTMAS_HAT, WITCH_HAT, DEMON_HORNS, HALO, DARK_SHADES, WINGS, DEMON_WINGS, ANGEL_WINGS, MINIME -> null;
		};
	}

	/** Which of its pictures an animated cape shows now. */
	public static int frame() {
		return (int)(net.minecraft.util.Util.getMillis() / TEAM_FRAME_MS % TEAM_FRAMES);
	}

	/** The skin of a player, with their Misty cape or elytra on top. */
	public static PlayerSkin dress(final UUID player, final PlayerSkin skin) {
		if (!MistyClient.config().cosmetics) {
			return skin;
		}
		boolean self = online.mistylauncher.client.net.MistyPlayers.isSelf(player);
		return wear(MistyPlayers.cosmetic(player), self ? OfficialCapes.onSelf(skin) : skin);
	}

	/** A skin with this cosmetic on the back. */
	public static PlayerSkin wear(final Cosmetic back, final PlayerSkin skin) {
		var texture = texture(back);
		if (texture == null) {
			return skin;
		}
		//? if >=1.21.9 {
		if (back == Cosmetic.ELYTRA) {
			return skin.elytra() == texture ? skin : new PlayerSkin(skin.body(), skin.cape(), texture, skin.model(), skin.secure());
		}
		return skin.cape() == texture ? skin : new PlayerSkin(skin.body(), texture, texture, skin.model(), skin.secure());
		//?} else {
		/*if (back == Cosmetic.ELYTRA) {
			return skin.elytraTexture() == texture ? skin : new PlayerSkin(skin.texture(), skin.textureUrl(), skin.capeTexture(), texture, skin.model(), skin.secure());
		}
		return skin.capeTexture() == texture ? skin : new PlayerSkin(skin.texture(), skin.textureUrl(), texture, texture, skin.model(), skin.secure());
		*///?}
	}

	/** A skin with another cape (and its elytra), or none. */
	//? if >=1.21.9 {
	public static PlayerSkin withCape(final PlayerSkin skin, final net.minecraft.core.ClientAsset.@Nullable Texture texture) {
		return new PlayerSkin(skin.body(), texture, texture, skin.model(), skin.secure());
	}

	/** The cape texture registered at {@code textures/<id>.png}. */
	public static net.minecraft.core.ClientAsset.Texture asset(final net.minecraft.resources.Identifier id) {
		return new net.minecraft.core.ClientAsset.ResourceTexture(id);
	}
	//?} else {
	/*public static PlayerSkin withCape(final PlayerSkin skin, final net.minecraft.resources.@Nullable Identifier texture) {
		return new PlayerSkin(skin.texture(), skin.textureUrl(), texture, texture, skin.model(), skin.secure());
	}

	public static net.minecraft.resources.Identifier asset(final net.minecraft.resources.Identifier id) {
		return MistyClient.id("textures/" + id.getPath() + ".png");
	}
	*///?}

	/** Where the texture of the Misty cape (or of this cape) is, to draw it in a screen. */
	public static net.minecraft.resources.Identifier texturePath() {
		return texturePath(Cosmetic.CAPE);
	}

	public static net.minecraft.resources.Identifier texturePath(final Cosmetic cosmetic) {
		var texture = texture(cosmetic);
		if (texture == null) {
			texture = MISTY;
		}
		//? if >=1.21.9 {
		return texture.texturePath();
		//?} else {
		/*return texture;
		*///?}
	}

	/** Is there a cape in this skin? */
	public static boolean hasCape(final PlayerSkin skin) {
		//? if >=1.21.9 {
		return skin.cape() != null;
		//?} else {
		/*return skin.capeTexture() != null;
		*///?}
	}
}
