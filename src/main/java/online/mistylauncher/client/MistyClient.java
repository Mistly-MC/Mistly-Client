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
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import online.mistylauncher.client.config.LauncherLink;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.features.Zoom;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.hud.HudEditorScreen;
import online.mistylauncher.client.hud.HudManager;
import online.mistylauncher.client.net.MistyNetwork;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Misty Client: the in-game side of the Misty launcher (custom menu, HUD, Misty badge in the
 * player list and the chat, Misty cosmetics).
 */
public final class MistyClient implements ClientModInitializer {
	public static final String ID = "misty";
	public static final Logger LOG = LoggerFactory.getLogger("Misty");

	private static MistyConfig config = new MistyConfig();
	private static KeyMapping editorKey;
	private static KeyMapping fullbrightKey;
	private static KeyMapping replyKey;

	public static MistyConfig config() {
		return config;
	}

	/** Puts other settings in use (a preset loaded): the HUD modules follow them, and they are saved. */
	public static void useConfig(final MistyConfig loaded) {
		config = loaded;
		HudManager.init(loaded);
		online.mistylauncher.client.features.MotionBlur.retry();
		loaded.save();
	}

	/** The fullbright switch key (shown in the settings). */
	public static KeyMapping fullbrightKey() {
		return fullbrightKey;
	}

	/** The key that answers the last message of a Mistly friend (named in its notification). */
	public static KeyMapping replyKey() {
		return replyKey;
	}

	public static Identifier id(final String path) {
		return Identifier.fromNamespaceAndPath(ID, path);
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
		config = MistyConfig.load();
		HudManager.init(config);
		online.mistylauncher.client.config.Presets.starter();
		LauncherLink.refresh();

		// the keys of the controls screen, under "Misty Client" (key.category.misty.misty)
		//? if >=1.21.9 {
		KeyMapping.Category category = KeyMapping.Category.register(id("misty"));
		//?} else {
		/*String category = "key.category.misty.misty";
		*///?}
		editorKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.misty.editor", InputConstants.KEY_RSHIFT, category));
		// zoom: held (C, like OptiFine); fullbright: a switch, no key until the player picks one
		Zoom.bind(KeyMappingHelper.registerKeyMapping(new KeyMapping("key.misty.zoom", InputConstants.KEY_C, category)));
		fullbrightKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.misty.fullbright", InputConstants.UNKNOWN.getValue(), category));
		// the emote wheel: held (B)
		online.mistylauncher.client.features.Emotes.bind(KeyMappingHelper.registerKeyMapping(new KeyMapping("key.misty.emotes", InputConstants.KEY_B, category)));
		// the answer to a piggyback ask: Y yes, N no
		//? if >=1.17 {
		int yes = InputConstants.KEY_Y;
		int no = InputConstants.KEY_N;
		//?} else {
		/*int yes = org.lwjgl.glfw.GLFW.GLFW_KEY_Y;
		int no = org.lwjgl.glfw.GLFW.GLFW_KEY_N;
		*///?}
		online.mistylauncher.client.features.Piggyback.bind(KeyMappingHelper.registerKeyMapping(new KeyMapping("key.misty.piggyback_yes", yes, category)),
			KeyMappingHelper.registerKeyMapping(new KeyMapping("key.misty.piggyback_no", no, category)));
		// clips: F8 saves the last seconds, as in Medal
		//? if >=1.17 {
		int clipKey = InputConstants.KEY_F8;
		//?} else {
		/*int clipKey = org.lwjgl.glfw.GLFW.GLFW_KEY_F8;
		*///?}
		online.mistylauncher.client.features.Clips.bind(KeyMappingHelper.registerKeyMapping(new KeyMapping("key.misty.clip", clipKey, category)));
		// R answers the last message of a Mistly friend
		//? if >=1.17 {
		int reply = InputConstants.KEY_R;
		//?} else {
		/*int reply = org.lwjgl.glfw.GLFW.GLFW_KEY_R;
		*///?}
		replyKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.misty.reply", reply, category));

		ClientTickEvents.END_CLIENT_TICK.register(MistyClient::tick);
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
		ClientLifecycleEvents.CLIENT_STOPPING.register(minecraft -> online.mistylauncher.client.features.Clips.stop());
		ClientLifecycleEvents.CLIENT_STOPPING.register(minecraft -> online.mistylauncher.client.cosmetics.OfficialCapes.stop());
		ClientLifecycleEvents.CLIENT_STARTED.register(online.mistylauncher.client.cosmetics.OfficialCapes::start);
	}

	private static void tick(final Minecraft minecraft) {
		LauncherLink.tick();
		online.mistylauncher.client.menu.TitleGuard.tick();
		MistyNetwork.tick(minecraft);
		online.mistylauncher.client.cosmetics.OfficialCapes.tick(minecraft);
		online.mistylauncher.client.hud.Ping.tick(minecraft);
		online.mistylauncher.client.hud.Combo.tick(minecraft);
		online.mistylauncher.client.achievements.Fair.tick(minecraft);
		online.mistylauncher.client.features.KillSound.tick(minecraft);
		online.mistylauncher.client.features.AutoGG.tick(minecraft);
		online.mistylauncher.client.features.CubeCraftGame.tick(minecraft);
		online.mistylauncher.client.features.ServerFlag.tick(minecraft);
		online.mistylauncher.client.features.GlintColor.tick(minecraft);
		Zoom.tick();
		online.mistylauncher.client.features.Emotes.tick(minecraft);
		online.mistylauncher.client.features.Music.tick();
		online.mistylauncher.client.features.Clips.tick(minecraft);
		// the conversations, open on the friend who wrote last
		while (replyKey.consumeClick()) {
			online.mistylauncher.client.net.FriendMessage last = MistyNetwork.lastFriendMessage();
			online.mistylauncher.client.ui.ConversationsScreen.open(last == null ? null : last.uuid());
		}
		while (fullbrightKey.consumeClick()) {
			config.fullbright = !config.fullbright;
			config.save();
			if (minecraft.player != null) {
				Versions.overlayMessage(Component.translatable(config.fullbright ? "misty.fullbright.on" : "misty.fullbright.off"));
			}
		}
		while (editorKey.consumeClick()) {
			if (Versions.screen() == null) {
				Versions.setScreen(new HudEditorScreen(null));
			}
		}
	}
}
