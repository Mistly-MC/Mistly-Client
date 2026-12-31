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
import online.mistylauncher.client.compat.PlayerSkin;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.net.MistyPlayers;
import org.jspecify.annotations.Nullable;

/**
 * Puts the Misty capes and elytra on the players who wear them (the hats are a layer: {@link CloudHatLayer}).
 *
 * <p>Since 1.21.9 a skin's textures are {@code ClientAsset.Texture}; before, plain texture ids.
 */
public final class Cosmetics {
	private static final net.minecraft.resources.ResourceLocation MISTY = MistyClient.id("textures/cape/misty.png");
	private static final net.minecraft.resources.ResourceLocation EARLY = MistyClient.id("textures/cape/early.png");
	private static final net.minecraft.resources.ResourceLocation[] TEAM = new net.minecraft.resources.ResourceLocation[Cosmetics.TEAM_FRAMES];
	private static final net.minecraft.resources.ResourceLocation[] SHATTERED = new net.minecraft.resources.ResourceLocation[Cosmetics.TEAM_FRAMES];

	/** The team and Shattered SMP capes are animated: this many frames, each shown this long. */
	static final int TEAM_FRAMES = 24;
	private static final long TEAM_FRAME_MS = 70L;

	static {
		for (int i = 0; i < TEAM.length; i++) {
			TEAM[i] = MistyClient.id(String.format("textures/cape/team/frame_%02d.png", i));
			SHATTERED[i] = MistyClient.id(String.format("textures/cape/shattered/frame_%02d.png", i));
		}
	}

	private Cosmetics() {
	}

	public static net.minecraft.resources.ResourceLocation texture() {
		return MISTY;
	}

	public static net.minecraft.resources.@Nullable ResourceLocation texture(final Cosmetic cosmetic) {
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
		return (int)(net.minecraft.Util.getMillis() / TEAM_FRAME_MS % TEAM_FRAMES);
	}

	/** The skin of a player, with their Misty cape or elytra on top. */
	public static PlayerSkin dress(final UUID player, final PlayerSkin skin) {
		if (!MistyClient.config().cosmetics) {
			return skin;
		}
		boolean self = MistyPlayers.isSelf(player);
		return wear(MistyPlayers.cosmetic(player), self ? OfficialCapes.onSelf(skin) : skin);
	}

	/** A skin with this cosmetic on the back. */
	public static PlayerSkin wear(final Cosmetic back, final PlayerSkin skin) {
		var texture = texture(back);
		if (texture == null) {
			return skin;
		}
		if (back == Cosmetic.ELYTRA) {
			return skin.elytraTexture() == texture ? skin : new PlayerSkin(skin.texture(), skin.textureUrl(), skin.capeTexture(), texture, skin.model(), skin.secure());
		}
		return skin.capeTexture() == texture ? skin : new PlayerSkin(skin.texture(), skin.textureUrl(), texture, texture, skin.model(), skin.secure());
	}

	/** Where the texture of the Misty cape (or of this cape) is, to draw it in a screen. */
	public static net.minecraft.resources.ResourceLocation texturePath() {
		return texturePath(Cosmetic.CAPE);
	}

	public static net.minecraft.resources.ResourceLocation texturePath(final Cosmetic cosmetic) {
		var texture = texture(cosmetic);
		if (texture == null) {
			texture = MISTY;
		}
		return texture;
	}

	/** Is there a cape in this skin? */
	public static boolean hasCape(final PlayerSkin skin) {
		return skin.capeTexture() != null;
	}
}
