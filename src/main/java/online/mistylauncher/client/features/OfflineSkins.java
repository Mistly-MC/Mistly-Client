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

package online.mistylauncher.client.features;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.world.entity.player.PlayerSkin;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.cosmetics.SkinsByName;
import online.mistylauncher.client.net.MistyPlayers;
import online.mistylauncher.client.ui.PlayerPreview;
import org.jspecify.annotations.Nullable;

/**
 * The skins on the servers that give none: an offline-mode ("cracked") server without a skin
 * plugin sends its players without their skin, everyone in the default one. Each such player gets
 * the skin of the Minecraft account of the same name, asked to Mojang ({@link SkinsByName}), as
 * the skin plugins of these servers do.
 *
 * <p>Only the players of such servers: an offline id (version 3, made from the name) and no skin.
 */
public final class OfflineSkins {
	private OfflineSkins() {
	}

	/** True for an offline player's id (version 3: made from "OfflinePlayer:" and the name). */
	public static boolean offline(final UUID id) {
		return id.version() == 3;
	}

	/** The skin of the account of the profile's name; null: the game's skin stays. */
	public static @Nullable PlayerSkin skin(final GameProfile profile) {
		if (!MistyClient.config().offlineSkins || SkinsByName.hasTextures(profile) || !offline(Versions.id(profile))) {
			return null;
		}
		// yourself: your account's skin (kept by SelfSkin), else, an offline account, the one of your name
		GameProfile found = MistyPlayers.isSelf(Versions.id(profile)) ? SelfSkin.profile() : null;
		if (found == null || !SkinsByName.hasTextures(found)) {
			found = SkinsByName.profile(Versions.name(profile));
		}
		return found != null && SkinsByName.hasTextures(found) ? PlayerPreview.skin(found) : null;
	}
}
