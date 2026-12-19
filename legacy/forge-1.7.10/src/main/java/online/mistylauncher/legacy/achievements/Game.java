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
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.WorldType;
import online.mistylauncher.legacy.compat.GlStateManager;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import cpw.mods.fml.common.Loader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * What the achievements need of the game, in its 1.7.10 names: the rest of the package is the same
 * in every Forge version.
 */
public final class Game {
	public static final String VERSION = "1.7.10";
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
		EntityClientPlayerMP player = mc().thePlayer;
		return player != null && player.capabilities.isCreativeMode;
	}

	public static boolean flyingWithoutRight() {
		EntityClientPlayerMP player = mc().thePlayer;
		return player != null && player.capabilities.isFlying && !player.capabilities.allowFlying;
	}

	public static boolean peaceful() {
		return mc().theWorld.difficultySetting == EnumDifficulty.PEACEFUL;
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
		ServerData server = mc().func_147104_D();
		return server == null ? null : server.serverIP;
	}

	public static File configDir() {
		return new File(mc().mcDataDir, "config");
	}

	/** The account playing (uuid with dashes), null when unknown. */
	public static String account() {
		UUID id = mc().getSession().func_148256_e().getId();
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

	/** Its icon's item, a book where this version does not have it. */
	public static void drawIcon(final Catalog.Entry entry, final int x, final int y) {
		String name = entry.oldIcon != null ? entry.oldIcon : entry.icon;
		int meta = 0;
		int colon = name.indexOf(':');
		if (colon >= 0) {
			meta = Integer.parseInt(name.substring(colon + 1));
			name = name.substring(0, colon);
		}
		Object found = Item.itemRegistry.getObject("minecraft:" + name);
		Item item = found instanceof Item ? (Item)found : null;
		ItemStack stack = item == null ? new ItemStack(Items.book) : new ItemStack(item, 1, meta);
		RenderHelper.enableGUIStandardItemLighting();
		online.mistylauncher.legacy.ui.Ui.ITEMS.renderItemAndEffectIntoGUI(mc().fontRenderer, mc().getTextureManager(), stack, x, y);
		RenderHelper.disableStandardItemLighting();
		GlStateManager.enableBlend();
	}

	/** Draws over the items ({@code true}) and back. */
	public static void front(final boolean on) {
		if (on) {
			GlStateManager.pushMatrix();
			GlStateManager.translate(0.0F, 0.0F, 300.0F);
		} else {
			GlStateManager.popMatrix();
		}
	}

	public static int screenWidth() {
		return new ScaledResolution(mc(), mc().displayWidth, mc().displayHeight).getScaledWidth();
	}

	public static int screenHeight() {
		return new ScaledResolution(mc(), mc().displayWidth, mc().displayHeight).getScaledHeight();
	}
}
