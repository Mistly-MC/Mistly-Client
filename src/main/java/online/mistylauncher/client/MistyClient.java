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

import online.mistylauncher.client.compat.Platform;
import online.mistylauncher.client.compat.Versions;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import online.mistylauncher.client.config.LauncherLink;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.features.Zoom;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.hud.HudManager;
import online.mistylauncher.client.net.MistyNetwork;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Misty Client: the in-game side of the Misty launcher (custom menu, HUD, Misty badge in the
 * player list and the chat, Misty cosmetics).
 */
//? if fabric {
public final class MistyClient implements net.fabricmc.api.ClientModInitializer {
//?} else {
/*@net.minecraftforge.fml.common.Mod("mistlyclient")
public final class MistyClient {
	// Forge makes the mod while the game starts, where Fabric calls onInitializeClient
	public MistyClient() {
		if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
			Platform.forge(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
			this.onInitializeClient();
		}
	}

*///?}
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

	/** The fullbright switch key. */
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

	/** Version of the mod, as written in fabric.mod.json or mods.toml ("1.0.0+mc26.3" gives "1.0.0"). */
	public static String version() {
		String version = Platform.modVersion();
		return version == null ? "dev" : version.split("\\+")[0];
	}

	//? if fabric
	@Override
	public void onInitializeClient() {
		online.mistylauncher.client.compat.Painter.prepare();
		config = MistyConfig.load();
		config.look();
		HudManager.init(config);
		online.mistylauncher.client.config.Presets.starter();
		LauncherLink.refresh();

		// the keys of the controls screen, under "Misty Client" (key.category.misty.misty)
		//? if >=1.21.9 {
		KeyMapping.Category category = KeyMapping.Category.register(id("misty"));
		//?} else {
		/*String category = "key.category.misty.misty";
		*///?}
		editorKey = Platform.key(new KeyMapping("key.misty.editor", InputConstants.KEY_RSHIFT, category));
		// zoom: held (C, like OptiFine); fullbright: a switch, no key until the player picks one
		Zoom.bind(Platform.key(new KeyMapping("key.misty.zoom", InputConstants.KEY_C, category)));
		fullbrightKey = Platform.key(new KeyMapping("key.misty.fullbright", InputConstants.UNKNOWN.getValue(), category));
		// the others are on keys that almost nothing uses: before 1.21.9 a key is for one action only, and one shared with another mod is lost for it
		//? if >=1.17 {
		int emotes = InputConstants.KEY_HOME;
		int reply = InputConstants.KEY_INSERT;
		int waypoint = InputConstants.KEY_PAGEUP;
		int waypoints = InputConstants.KEY_PAGEDOWN;
		int yes = InputConstants.KEY_END;
		int no = InputConstants.KEY_DELETE;
		//?} else {
		/*int emotes = org.lwjgl.glfw.GLFW.GLFW_KEY_HOME;
		int reply = org.lwjgl.glfw.GLFW.GLFW_KEY_INSERT;
		int waypoint = org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_UP;
		int waypoints = org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_DOWN;
		int yes = org.lwjgl.glfw.GLFW.GLFW_KEY_END;
		int no = org.lwjgl.glfw.GLFW.GLFW_KEY_DELETE;
		*///?}
		// the emote wheel: held
		online.mistylauncher.client.features.Emotes.bind(Platform.key(new KeyMapping("key.misty.emotes", emotes, category)));
		// the answer to a piggyback ask
		online.mistylauncher.client.features.Piggyback.bind(Platform.key(new KeyMapping("key.misty.piggyback_yes", yes, category)),
			Platform.key(new KeyMapping("key.misty.piggyback_no", no, category)));
		// clips: F8 saves the last seconds, as in Medal
		//? if >=1.17 {
		int clipKey = InputConstants.KEY_F8;
		//?} else {
		/*int clipKey = org.lwjgl.glfw.GLFW.GLFW_KEY_F8;
		*///?}
		online.mistylauncher.client.features.Clips.bind(Platform.key(new KeyMapping("key.misty.clip", clipKey, category)));
		// the conversations, on the last message of a Mistly friend
		replyKey = Platform.key(new KeyMapping("key.misty.reply", reply, category));
		// a waypoint where one is, and the page that has them all
		online.mistylauncher.client.features.Marks.bind(Platform.key(new KeyMapping("key.misty.waypoint", waypoint, category)),
			Platform.key(new KeyMapping("key.misty.waypoints", waypoints, category)));

		Platform.onTick(MistyClient::tick);
		Platform.onStarted(online.mistylauncher.client.ui.KeyBinds::moveOld);
		Platform.onStarted(MistyNetwork::start);
		// the Discord status once the launcher is closed
		Platform.onStarted(minecraft -> online.mistylauncher.client.features.DiscordPresence.start(minecraft.getUser().getName(),
			Platform.minecraftVersion(), Platform.loader(), Platform.gameDir().toFile()));
		// gradlew runClient: every hook is applied right away, and the ones that found nothing are
		// logged (mixin.debug.countInjections), to check a Minecraft version quickly
		if (Boolean.getBoolean("misty.audit")) {
			Platform.onStarted(minecraft -> org.spongepowered.asm.mixin.MixinEnvironment.getCurrentEnvironment().audit());
		}
		Platform.onStopping(minecraft -> MistyNetwork.stop());
		Platform.onStopping(minecraft -> online.mistylauncher.client.features.Clips.stop());
		Platform.onStopping(minecraft -> online.mistylauncher.client.cosmetics.OfficialCapes.stop());
		Platform.onStarted(online.mistylauncher.client.cosmetics.OfficialCapes::start);
	}

	private static void tick(final Minecraft minecraft) {
		LauncherLink.tick();
		online.mistylauncher.client.menu.TitleGuard.tick();
		MistyNetwork.tick(minecraft);
		online.mistylauncher.client.world.HostedWorld.tick(minecraft);
		online.mistylauncher.client.cosmetics.OfficialCapes.tick(minecraft);
		online.mistylauncher.client.hud.Ping.tick(minecraft);
		online.mistylauncher.client.hud.Combo.tick(minecraft);
		online.mistylauncher.client.hud.modules.SprintModule.tick(minecraft);
		online.mistylauncher.client.hud.modules.ArmorAlertModule.tick(minecraft);
		online.mistylauncher.client.features.HitColor.tick(minecraft);
		online.mistylauncher.client.achievements.Fair.tick(minecraft);
		online.mistylauncher.client.features.KillSound.tick(minecraft);
		online.mistylauncher.client.features.AutoGG.tick(minecraft);
		online.mistylauncher.client.features.CubeCraftGame.tick(minecraft);
		//? if >=1.21.11
		online.mistylauncher.client.features.PillarsTimer.tick(minecraft);
		online.mistylauncher.client.features.ServerFlag.tick(minecraft);
		online.mistylauncher.client.features.GlintColor.tick(minecraft);
		Zoom.tick();
		online.mistylauncher.client.features.Emotes.tick(minecraft);
		online.mistylauncher.client.features.Marks.tick(minecraft);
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
		online.mistylauncher.client.hud.HudEditorScreen.tick(editorKey);
		// last: it may leave the world
		online.mistylauncher.client.world.Invitation.tick(minecraft);
	}
}
