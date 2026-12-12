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

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.SkinManager;
import net.minecraft.util.ResourceLocation;

/**
 * Your own skin for the Mistly menus (title screen, wardrobe, settings). The game of 1.8.9 only
 * loads it in a world: here it is asked to Mojang once, in the background; until it comes (or
 * offline), the default skin of your account is shown.
 */
public final class SelfSkin {
	private static volatile ResourceLocation skin;
	private static volatile boolean slim;
	private static boolean started;

	private SelfSkin() {
	}

	private static GameProfile profile() {
		return Minecraft.getMinecraft().getSession().func_148256_e();
	}

	private static UUID id() {
		GameProfile profile = profile();
		return profile.getId() != null ? profile.getId() : UUID.nameUUIDFromBytes(("OfflinePlayer:" + profile.getName()).getBytes());
	}

	public static String name() {
		return Minecraft.getMinecraft().getSession().getUsername();
	}

	/** The skin's texture: yours, or your account's default one while it is not loaded. */
	public static ResourceLocation texture() {
		start();
		ResourceLocation loaded = skin;
		return loaded != null ? loaded : net.minecraft.client.entity.AbstractClientPlayer.locationStevePng;
	}

	/** Slim arms (the "Alex" model). */
	public static boolean slim() {
		// no slim arms before 1.8
		return false;
	}

	private static synchronized void start() {
		if (started) {
			return;
		}
		started = true;
		final Minecraft minecraft = Minecraft.getMinecraft();
		if (profile().getId() == null) {
			return;
		}
		Thread thread = new Thread(new Runnable() {
			@Override
			public void run() {
				try {
					GameProfile filled = minecraft.func_152347_ac().fillProfileProperties(profile(), false);
					Map<MinecraftProfileTexture.Type, MinecraftProfileTexture> textures = minecraft.func_152347_ac().getTextures(filled, false);
					final MinecraftProfileTexture texture = textures.get(MinecraftProfileTexture.Type.SKIN);
					if (texture == null) {
						return;
					}
					minecraft.func_152344_a(new Runnable() {
						@Override
						public void run() {
							minecraft.func_152342_ad().func_152789_a(texture, MinecraftProfileTexture.Type.SKIN, new SkinManager.SkinAvailableCallback() {
								@Override
								public void func_152121_a(final MinecraftProfileTexture.Type type, final ResourceLocation location) {
									skin = location;
								}
							});
						}
					});
				} catch (RuntimeException e) {
					// offline, or Mojang refused (429): the default skin stays
				}
			}
		}, "Mistly skin");
		thread.setDaemon(true);
		thread.start();
	}

	/** Your face (and its hat layer), {@code size} pixels wide. */
	public static void face(final int x, final int y, final int size) {
		ResourceLocation texture = texture();
		Ui.blit(texture, x, y, 8.0F, 8.0F, size, size, 8, 8, 64, 32, 0xFFFFFFFF);
		Ui.blit(texture, x, y, 40.0F, 8.0F, size, size, 8, 8, 64, 32, 0xFFFFFFFF);
	}
}
