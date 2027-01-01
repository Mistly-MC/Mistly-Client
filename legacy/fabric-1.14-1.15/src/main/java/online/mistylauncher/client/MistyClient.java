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

package online.mistylauncher.client;

import online.mistylauncher.client.compat.Versions;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import online.mistylauncher.client.config.LauncherLink;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.features.Zoom;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.hud.HudManager;
import online.mistylauncher.client.net.MistyNetwork;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

/**
 * Misty Client: the in-game side of the Misty launcher (custom menu, HUD, Misty badge in the
 * player list and the chat, Misty cosmetics).
 */
public final class MistyClient implements ClientModInitializer {
	public static final String ID = "misty";
	public static final Logger LOG = LogManager.getLogger("Misty");

	private static MistyConfig config = new MistyConfig();
	private static KeyMapping editorKey;
	private static KeyMapping fullbrightKey;
	private static KeyMapping replyKey;

	public static MistyConfig config() {
		return config;
	}

	/** Puts other settings in use (a preset loaded): the HUD modules follow them, and they are saved. */
	public static void useConfig(final MistyConfig loaded) {
		loaded.keep(config);
		config = loaded;
		HudManager.init(loaded);
		online.mistylauncher.client.features.MotionBlur.retry();
		loaded.save();
	}

	/** The key that opens the editor of the HUD ({@link online.mistylauncher.client.hud.HudEditorScreen}), and closes it. */
	public static KeyMapping editorKey() {
		return editorKey;
	}

	/** Opens the Mistly conversations, on the last friend who wrote. */
	public static KeyMapping replyKey() {
		return replyKey;
	}

	/** The fullbright switch key. */
	public static KeyMapping fullbrightKey() {
		return fullbrightKey;
	}

	public static ResourceLocation id(final String path) {
		return new ResourceLocation(ID, path);
	}

	/** Version of the mod, as written in fabric.mod.json ("1.0.0+mc26.3" gives "1.0.0"). */
	public static String version() {
		return FabricLoader.getInstance()
			.getModContainer("misty-client")
			.map(mod -> mod.getMetadata().getVersion().getFriendlyString().split("\\+")[0])
			.orElse("dev");
	}

	@Override
	public void onInitializeClient() {
		online.mistylauncher.client.compat.Painter.prepare();
		config = MistyConfig.load();
		config.look();
		HudManager.init(config);
		online.mistylauncher.client.config.Presets.starter();
		LauncherLink.refresh();

		// the keys of the controls screen, under "Misty Client" (key.category.misty.misty)
		String category = "key.category.misty.misty";
		editorKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.misty.editor", org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_SHIFT, category));
		// zoom: held (C, like OptiFine); fullbright: a switch, no key until the player picks one
		Zoom.bind(KeyBindingHelper.registerKeyBinding(new KeyMapping("key.misty.zoom", org.lwjgl.glfw.GLFW.GLFW_KEY_C, category)));
		fullbrightKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.misty.fullbright", InputConstants.UNKNOWN.getValue(), category));
		replyKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.misty.reply", org.lwjgl.glfw.GLFW.GLFW_KEY_INSERT, category));
		// a waypoint where one is, and the page that has them all
		online.mistylauncher.client.features.Marks.bind(KeyBindingHelper.registerKeyBinding(new KeyMapping("key.misty.waypoint", org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_UP, category)),
			KeyBindingHelper.registerKeyBinding(new KeyMapping("key.misty.waypoints", org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_DOWN, category)));
		// the emote wheel: held
		online.mistylauncher.client.features.Emotes.bind(KeyBindingHelper.registerKeyBinding(new KeyMapping("key.misty.emotes", org.lwjgl.glfw.GLFW.GLFW_KEY_HOME, category)));

		ClientTickEvents.END_CLIENT_TICK.register(MistyClient::tick);
		ClientLifecycleEvents.CLIENT_STARTED.register(online.mistylauncher.client.ui.KeyBinds::moveOld);
		ClientLifecycleEvents.CLIENT_STARTED.register(MistyNetwork::start);
		// the Discord status once the launcher is closed
		ClientLifecycleEvents.CLIENT_STARTED.register(minecraft -> online.mistylauncher.client.features.DiscordPresence.start(minecraft.getUser().getName(),
			net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("minecraft").map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse(""), "Fabric",
			net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().toFile()));
		// gradlew runClient: every hook is applied right away, and the ones that found nothing are
		// logged (mixin.debug.countInjections), to check a Minecraft version quickly
		if (Boolean.getBoolean("misty.audit")) {
			ClientLifecycleEvents.CLIENT_STARTED.register(minecraft -> org.spongepowered.asm.mixin.MixinEnvironment.getCurrentEnvironment().audit());
		}
		ClientLifecycleEvents.CLIENT_STOPPING.register(minecraft -> MistyNetwork.stop());
		ClientLifecycleEvents.CLIENT_STOPPING.register(minecraft -> online.mistylauncher.client.cosmetics.OfficialCapes.stop());
		ClientLifecycleEvents.CLIENT_STARTED.register(online.mistylauncher.client.cosmetics.OfficialCapes::start);
	}

	private static void tick(final Minecraft minecraft) {
		LauncherLink.tick();
		MistyNetwork.tick(minecraft);
		online.mistylauncher.client.hud.Ping.tick(minecraft);
		online.mistylauncher.client.hud.Combo.tick(minecraft);
		online.mistylauncher.client.hud.modules.SprintModule.tick(minecraft);
		online.mistylauncher.client.hud.modules.ArmorAlertModule.tick(minecraft);
		//? if >=1.15
		online.mistylauncher.client.features.HitColor.tick(minecraft);
		online.mistylauncher.client.achievements.Fair.tick(minecraft);
		online.mistylauncher.client.cosmetics.OfficialCapes.tick(minecraft);
		online.mistylauncher.client.features.KillSound.tick(minecraft);
		online.mistylauncher.client.features.AutoGG.tick(minecraft);
		online.mistylauncher.client.features.CubeCraftGame.tick(minecraft);
		online.mistylauncher.client.features.ServerFlag.tick(minecraft);
		online.mistylauncher.client.features.GlintColor.tick(minecraft);
		Zoom.tick();
		online.mistylauncher.client.features.Emotes.tick(minecraft);
		online.mistylauncher.client.features.Marks.tick(minecraft);
		online.mistylauncher.client.features.Music.tick();
		while (fullbrightKey.consumeClick()) {
			config.fullbright = !config.fullbright;
			config.save();
			if (minecraft.player != null) {
				Versions.overlayMessage(new net.minecraft.network.chat.TranslatableComponent(config.fullbright ? "misty.fullbright.on" : "misty.fullbright.off"));
			}
		}
		while (replyKey.consumeClick()) {
			online.mistylauncher.client.net.FriendMessage last = online.mistylauncher.client.net.MistyNetwork.lastFriendMessage();
			online.mistylauncher.client.ui.ConversationsScreen.open(last == null ? null : last.uuid());
		}
		online.mistylauncher.client.hud.HudEditorScreen.tick(editorKey);
	}
}
