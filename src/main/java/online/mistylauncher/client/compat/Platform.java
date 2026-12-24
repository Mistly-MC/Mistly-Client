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

package online.mistylauncher.client.compat;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * What the mod asks of its loader: Fabric for every version, Forge for the Forge 1.20.1 jar
 * (build.forge.gradle.kts). The rest of the mod only talks to this class.
 */
public final class Platform {
	/** A mod of the game, for the mod list. */
	public record Mod(String name, String version, String description) {
	}

	private Platform() {
	}

	/** "Fabric" or "Forge", for the Discord status. */
	public static String loader() {
		//? if fabric {
		return "Fabric";
		//?} else {
		/*return "Forge";
		*///?}
	}

	public static Path configDir() {
		//? if fabric {
		return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir();
		//?} else {
		/*return net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get();
		*///?}
	}

	public static Path gameDir() {
		//? if fabric {
		return net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir();
		//?} else {
		/*return net.minecraftforge.fml.loading.FMLPaths.GAMEDIR.get();
		*///?}
	}

	public static boolean isModLoaded(final String id) {
		//? if fabric {
		return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded(id);
		//?} else {
		/*return net.minecraftforge.fml.ModList.get() != null && net.minecraftforge.fml.ModList.get().isLoaded(id);
		*///?}
	}

	/** The version of Minecraft ("1.20.1"). */
	public static String minecraftVersion() {
		//? if fabric {
		return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("minecraft")
			.map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("");
		//?} else {
		/*return net.minecraftforge.fml.loading.FMLLoader.versionInfo().mcVersion();
		*///?}
	}

	/** The version of the mod as its jar says ("1.0.0+mc26.3"), null in a development run without it. */
	public static String modVersion() {
		//? if fabric {
		return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("misty-client")
			.map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse(null);
		//?} else {
		/*return net.minecraftforge.fml.ModList.get().getModContainerById("mistlyclient")
			.map(mod -> mod.getModInfo().getVersion().toString()).orElse(null);
		*///?}
	}

	/** The mods of the game, the ones inside other jars and Java left out. */
	public static List<Mod> mods() {
		List<Mod> mods = new ArrayList<>();
		//? if fabric {
		for (net.fabricmc.loader.api.ModContainer mod : net.fabricmc.loader.api.FabricLoader.getInstance().getAllMods()) {
			if (mod.getContainingMod().isPresent() || "java".equals(mod.getMetadata().getId())) {
				continue;
			}
			net.fabricmc.loader.api.metadata.ModMetadata meta = mod.getMetadata();
			mods.add(new Mod(meta.getName(), meta.getVersion().getFriendlyString(), meta.getDescription()));
		}
		//?} else {
		/*for (net.minecraftforge.forgespi.language.IModInfo mod : net.minecraftforge.fml.ModList.get().getMods()) {
			mods.add(new Mod(mod.getDisplayName(), mod.getVersion().toString(), mod.getDescription()));
		}
		*///?}
		return mods;
	}

	//? if forge {
	/*private static final List<KeyMapping> KEYS = new ArrayList<>();
	private static final List<Consumer<Minecraft>> TICKS = new ArrayList<>();
	private static final List<Consumer<Minecraft>> STARTED = new ArrayList<>();
	private static final List<Consumer<Minecraft>> STOPPING = new ArrayList<>();
	private static boolean started;
	*///?}

	/** A key of the controls screen, under the mod's category. */
	public static KeyMapping key(final KeyMapping key) {
		//? if fabric {
		return net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.registerKeyMapping(key);
		//?} else {
		/*KEYS.add(key);
		return key;
		*///?}
	}

	/** At the end of every client tick. */
	public static void onTick(final Consumer<Minecraft> action) {
		//? if fabric {
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(action::accept);
		//?} else {
		/*TICKS.add(action);
		*///?}
	}

	/** Once the game is started (on Forge: its first tick). */
	public static void onStarted(final Consumer<Minecraft> action) {
		//? if fabric {
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED.register(action::accept);
		//?} else {
		/*STARTED.add(action);
		*///?}
	}

	/** When the game is closing. */
	public static void onStopping(final Consumer<Minecraft> action) {
		//? if fabric {
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(action::accept);
		//?} else {
		/*STOPPING.add(action);
		*///?}
	}

	//? if forge {
	/*// Forge's events for what Fabric gives through its API or the mixins: the keys, the ticks, the
	// start and the end, and the HUD (Forge draws the game's HUD itself, not through Gui.render)
	public static void forge(final net.minecraftforge.eventbus.api.IEventBus modBus) {
		modBus.addListener((net.minecraftforge.client.event.RegisterKeyMappingsEvent event) -> KEYS.forEach(event::register));
		// the shulker preview's picture in the tooltip (a mixin elsewhere: Forge's cannot hook an interface)
		modBus.addListener((net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent event) ->
			event.register(online.mistylauncher.client.features.ShulkerPreview.Contents.class, online.mistylauncher.client.features.ShulkerPreview.Picture::new));
		net.minecraftforge.eventbus.api.IEventBus bus = net.minecraftforge.common.MinecraftForge.EVENT_BUS;
		bus.addListener((net.minecraftforge.event.TickEvent.ClientTickEvent event) -> {
			Minecraft minecraft = Minecraft.getInstance();
			if (event.phase == net.minecraftforge.event.TickEvent.Phase.START) {
				if (!started) {
					started = true;
					STARTED.forEach(action -> action.accept(minecraft));
				}
			} else {
				TICKS.forEach(action -> action.accept(minecraft));
			}
		});
		bus.addListener((net.minecraftforge.event.GameShuttingDownEvent event) -> STOPPING.forEach(action -> action.accept(Minecraft.getInstance())));
		// the Misty HUD just before the chat (so under it and the player list), with the custom
		// crosshair the game's crosshair left to draw (HudMixin)
		bus.addListener((net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre event) -> {
			if (event.getOverlay().id().equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.CHAT_PANEL.id())) {
				online.mistylauncher.client.features.Crosshair.renderPending(event.getGuiGraphics(), Minecraft.getInstance());
				online.mistylauncher.client.hud.HudManager.render(event.getGuiGraphics(), Minecraft.getInstance());
			} else if (event.getOverlay().id().equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.POTION_ICONS.id())
				&& online.mistylauncher.client.hud.HudManager.hidesGameEffects()) {
				// the Effects module replaces the game's effect icons at the top right
				event.setCanceled(true);
			} else if (event.getOverlay().id().equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.SCOREBOARD.id())
				&& (online.mistylauncher.client.MistyClient.config().hideScoreboard || online.mistylauncher.client.hud.HudManager.replacesScoreboard())) {
				// the leaderboard on the right hidden from the HUD category; the mod still reads it
				event.setCanceled(true);
			}
		});
		// the Saturation module, once the game drew the hunger bar (none on a mount)
		bus.addListener((net.minecraftforge.client.event.RenderGuiOverlayEvent.Post event) -> {
			if (event.getOverlay().id().equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.FOOD_LEVEL.id())) {
				Minecraft minecraft = Minecraft.getInstance();
				if (minecraft.getCameraEntity() instanceof net.minecraft.world.entity.player.Player player
					&& !(player.getVehicle() instanceof net.minecraft.world.entity.LivingEntity)) {
					int width = event.getWindow().getGuiScaledWidth();
					int height = event.getWindow().getGuiScaledHeight();
					online.mistylauncher.client.hud.modules.SaturationModule.overlay(event.getGuiGraphics(), player, height - 39, width / 2 + 91);
				}
			}
		});
	}
	*///?}
}
