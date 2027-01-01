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

package online.mistylauncher.legacy;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IReloadableResourceManager;
import online.mistylauncher.legacy.compat.Painter;
import online.mistylauncher.legacy.features.Splash;
import online.mistylauncher.legacy.hud.HudEditor;
import online.mistylauncher.legacy.net.Badge;
import online.mistylauncher.legacy.net.MistyNetwork;
import online.mistylauncher.legacy.ui.GridScreen;
import online.mistylauncher.legacy.ui.WardrobeScreen;

/**
 * Mistly Client for Forge 1.7.10: the Mistly menus, HUD, settings and cosmetics of the Fabric
 * versions. Client only: it joins any server, with or without the mod. It hooks into the game with
 * mixins (the {@code mixin} package, see {@link Events}); Forge loads it and its key bindings.
 */
@Mod(modid = MistlyClient.ID, name = "Mistly Client", useMetadata = true, acceptableRemoteVersions = "*", acceptedMinecraftVersions = "[1.7.10]")
public final class MistlyClient {
	public static final String ID = "mistlyclient";
	/** The version of the releases (the same as the Fabric versions'), written in mcmod.info by the build. */
	private static String version = "?";

	public static String version() {
		return version;
	}

	/** Before the game loads its resources (the swords' models are made during that load): the settings. */
	@Mod.EventHandler
	public void preInit(final FMLPreInitializationEvent event) {
		version = event.getModMetadata().version;
		Config.load();
		if (Config.get().customMenu) {
			online.mistylauncher.legacy.compat.WindowIcon.set();
		}
	}

	@Mod.EventHandler
	public void init(final FMLInitializationEvent event) {
		Minecraft minecraft = Minecraft.getMinecraft();
		Painter.prepare();
		Keys.register();
		// before 1.8, the keys have a bus of their own
		online.mistylauncher.legacy.features.Marks.Input input = new online.mistylauncher.legacy.features.Marks.Input();
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(input);
		cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(input);
		Badge.install(minecraft.fontRenderer);
		MistyNetwork.start(minecraft);
		// the Discord status once the launcher is closed
		online.mistylauncher.legacy.features.DiscordPresence.start(minecraft.getSession().getUsername(), "1.7.10", "Forge", minecraft.mcDataDir);
		Splash.configure();
		// their pictures come from the game's: made again with another resource pack
		((IReloadableResourceManager)minecraft.getResourceManager()).registerReloadListener(manager -> {
			GridScreen.reloaded();
			WardrobeScreen.reloaded();
			HudEditor.reloaded();
		});
		Presets.starter();
	}
}
