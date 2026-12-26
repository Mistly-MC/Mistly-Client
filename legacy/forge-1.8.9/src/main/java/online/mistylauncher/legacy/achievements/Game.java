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

package online.mistylauncher.legacy.achievements;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.WorldType;
import net.minecraftforge.fml.common.Loader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * What the achievements need of the game, in its 1.8.9 names: the rest of the package is the same
 * in every Forge version.
 */
public final class Game {
	public static final String VERSION = "1.8.9";
	/** This version has the advancements (else the achievements of 1.7 to 1.11). */
	public static final boolean ADVANCEMENTS = false;
	private static final Logger LOG = LogManager.getLogger("Mistly");

	private Game() {
	}

	private static Minecraft mc() {
		return Minecraft.getMinecraft();
	}

	public static boolean hasKey(final String key) {
		// no hasKey before 1.12: a key the game does not have comes back as it is
		return !I18n.format(key, "E").equals(key);
	}

	/** The text of a key (the inventory key in place of a %1$s, as the game's achievements have it). */
	public static String translate(final String key) {
		return I18n.format(key, GameSettings.getKeyDisplayString(mc().gameSettings.keyBindInventory.getKeyCode()));
	}

	public static String language() {
		return mc().gameSettings.language.toLowerCase(Locale.ROOT);
	}

	public static Object connection() {
		return mc().getNetHandler();
	}

	public static boolean inWorld() {
		return mc().thePlayer != null && mc().theWorld != null;
	}

	public static boolean creative() {
		EntityPlayerSP player = mc().thePlayer;
		return player != null && (player.capabilities.isCreativeMode || player.isSpectator());
	}

	public static boolean flyingWithoutRight() {
		EntityPlayerSP player = mc().thePlayer;
		return player != null && player.capabilities.isFlying && !player.capabilities.allowFlying;
	}

	public static boolean peaceful() {
		return mc().theWorld.getDifficulty() == EnumDifficulty.PEACEFUL;
	}

	public static boolean flat() {
		return mc().theWorld.getWorldInfo().getTerrainType() == WorldType.FLAT;
	}

	/** Allowed to use the game's cheat commands (an operator, or cheats on in a world of your own). */
	public static boolean gamemaster() {
		// the client does not know who is an operator before 1.9: in a world of your own, whether
		// cheats are on; on a server, any cheat command counts
		if (mc().getIntegratedServer() != null) {
			return mc().theWorld.getWorldInfo().areCommandsAllowed();
		}
		return true;
	}

	public static boolean modLoaded(final String id) {
		return Loader.isModLoaded(id);
	}

	public static boolean singleplayer() {
		return mc().getIntegratedServer() != null;
	}

	public static String worldFolder() {
		return mc().getIntegratedServer().getFolderName();
	}

	public static String worldName() {
		return mc().getIntegratedServer().getWorldName();
	}

	public static String serverAddress() {
		ServerData server = mc().getCurrentServerData();
		return server == null ? null : server.serverIP;
	}

	public static File configDir() {
		return new File(mc().mcDataDir, "config");
	}

	/** Opens a page of the web or a folder, with the player's own program. */
	public static void open(final String target) {
		String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
		try {
			new ProcessBuilder(os.contains("win") ? "explorer.exe" : os.contains("mac") ? "open" : "xdg-open", target).start();
		} catch (IOException e) {
			warn(target + " not opened", e);
		}
	}

	/** The account playing (uuid with dashes), null when unknown. */
	public static String account() {
		UUID id = mc().getSession().getProfile().getId();
		return id == null ? null : id.toString();
	}

	public static void warn(final String message, final Throwable e) {
		LOG.warn("Mistly: " + message, e);
	}

	public static void info(final String message) {
		LOG.info("Mistly: " + message);
	}

	/** A short notice: in the chat (no toasts before 1.12). */
	public static void notice(final String titleKey, final String textKey) {
		if (mc().ingameGUI != null) {
			mc().ingameGUI.getChatGUI().printChatMessage(new ChatComponentText(EnumChatFormatting.GOLD + I18n.format(titleKey) + EnumChatFormatting.GRAY + " · " + I18n.format(textKey)));
		}
	}
}
