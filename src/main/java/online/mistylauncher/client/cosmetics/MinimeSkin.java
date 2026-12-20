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

import com.mojang.authlib.GameProfile;
import net.minecraft.world.entity.player.PlayerSkin;
import online.mistylauncher.client.ui.PlayerPreview;
import org.jspecify.annotations.Nullable;

/**
 * The Minime in another player's skin, chosen by name in the wardrobe (empty: the skin of the
 * player it sits on). The name goes to Mojang through {@link SkinsByName} (only the name, never
 * the token).
 */
public final class MinimeSkin {
	private MinimeSkin() {
	}

	/** A Minecraft name as typed, or "" when it cannot be one. */
	public static String clean(final @Nullable String name) {
		return SkinsByName.clean(name);
	}

	/**
	 * The Minime's skin: the one of {@code name} once Mojang gave it, else {@code fallback} (the
	 * skin of the player it sits on).
	 */
	public static PlayerSkin skin(final @Nullable String name, final PlayerSkin fallback) {
		GameProfile profile = profile(name);
		return profile != null ? PlayerPreview.skin(profile) : fallback;
	}

	/** The profile (with the skin) of this name, null while it is asked or when it is not a player. */
	public static @Nullable GameProfile profile(final @Nullable String name) {
		return SkinsByName.profile(name);
	}
}
