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

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraftforge.client.GuiIngameForge;
import online.mistylauncher.legacy.features.Clicks;
import online.mistylauncher.legacy.features.Combat;
import online.mistylauncher.legacy.features.CubeCraft;
import online.mistylauncher.legacy.features.Fullbright;
import online.mistylauncher.legacy.features.Media;
import online.mistylauncher.legacy.features.Sidebar;
import online.mistylauncher.legacy.features.Visuals;
import online.mistylauncher.legacy.features.Zoom;
import online.mistylauncher.legacy.hud.Hud;
import online.mistylauncher.legacy.hud.HudEditor;
import online.mistylauncher.legacy.hud.modules.SaturationModule;
import online.mistylauncher.legacy.menu.MistyBackground;
import online.mistylauncher.legacy.net.Badge;
import online.mistylauncher.legacy.net.MistyNetwork;
import online.mistylauncher.legacy.ui.ConversationsScreen;
import online.mistylauncher.legacy.ui.GridScreen;
import online.mistylauncher.legacy.ui.MistyScreen;

/**
 * What the mod does at the game's moments: called by the mixins (the {@code mixin} package), each
 * one said where it hooks in.
 */
public final class Events {
	private Events() {
	}

	// ── the HUD ──

	/** Before the game's HUD: its sidebar taken away when hidden or shown by the Leaderboard module. */
	public static void hudBefore() {
		Sidebar.takeAway(Minecraft.getMinecraft(), Config.get().hideScoreboard || Hud.replacesScoreboard());
	}

	/** After: the Mistly HUD (not with F3 nor while the editor is open), the sidebar given back. */
	public static void hudAfter() {
		Minecraft minecraft = Minecraft.getMinecraft();
		if (!minecraft.gameSettings.showDebugInfo && !(minecraft.currentScreen instanceof HudEditor)) {
			ScaledResolution resolution = new ScaledResolution(minecraft);
			online.mistylauncher.legacy.features.Marks.render(minecraft);
			Hud.drawAll(resolution.getScaledWidth(), resolution.getScaledHeight(), false);
		}
		Sidebar.giveBack(minecraft);
	}

	/** The hunger bar was just drawn: its top is where the next row starts, 10 lower. */
	public static void food(final int width, final int height) {
		Minecraft minecraft = Minecraft.getMinecraft();
		if (minecraft.thePlayer != null) {
			SaturationModule.overlay(minecraft.thePlayer, height - GuiIngameForge.right_height + 10, width / 2 + 91);
		}
	}

	// ── names and chat ──

	/** The name above a Mistly player's head, with the cloud; your own in third person. True: drawn. */
	public static boolean nameTag(final Entity entity, final RenderManager manager, final double x, final double y, final double z) {
		if (!(entity instanceof AbstractClientPlayer)) {
			return false;
		}
		AbstractClientPlayer player = (AbstractClientPlayer)entity;
		return Badge.ownNameTag(player, manager, x, y, z) || Badge.nameTag(player, manager, x, y, z);
	}

	/** A chat line (not the line over the hotbar): kills and game ends read in it, the cloud before it. */
	public static IChatComponent chat(final IChatComponent message) {
		if (message == null) {
			return null;
		}
		Combat.chat(message.getUnformattedText());
		online.mistylauncher.legacy.features.AutoGGServers.chat(message.getUnformattedText());
		CubeCraft.chat(message.getFormattedText());
		return Badge.chat(message);
	}

	// ── screens ──

	/**
	 * The game's menus outside a world (options, worlds, servers…), and those that hide the world
	 * (the resource packs), as in the Fabric versions: over
	 * the clouds of the Mistly menu instead of the dirt. True: drawn. With the Mistly menu turned off,
	 * the game's own background stays.
	 */
	public static boolean background(final GuiScreen screen) {
		if (!Config.get().customMenu || screen instanceof MistyScreen) {
			return false;
		}
		MistyBackground.draw();
		return true;
	}

	/** The game's buttons write their text in the Mistly colours (white under the mouse), not yellow. */
	public static int buttonText(final GuiButton button, final boolean hovered, final int color) {
		if (button.packedFGColour != 0 || !button.enabled) {
			return color;
		}
		return hovered ? 0xFFFFFF : 0xFAFAFA;
	}

	/** A button was drawn: the mouse is a hand over it. */
	public static void pointer(final GuiButton button, final boolean hovered) {
		if (hovered && button.enabled && button.visible) {
			online.mistylauncher.legacy.compat.Pointer.ask(online.mistylauncher.legacy.compat.Pointer.HAND);
		}
	}

	// ── the game ──

	/** Once the game's tick is done. */
	public static void tick() {
		Minecraft minecraft = Minecraft.getMinecraft();
		online.mistylauncher.legacy.ui.KeyBinds.moveOld();
		online.mistylauncher.legacy.ui.KeyBinds.follow();
		Zoom.tick(minecraft);
		Fullbright.tick(minecraft);
		online.mistylauncher.legacy.features.Emotes.tick(minecraft);
		online.mistylauncher.legacy.features.Marks.tick(minecraft);
		Combat.tick(minecraft);
		online.mistylauncher.legacy.features.OldAnimations.tick(minecraft);
		online.mistylauncher.legacy.hud.modules.SprintModule.tick(minecraft);
		online.mistylauncher.legacy.hud.modules.ArmorAlertModule.tick(minecraft);
		CubeCraft.tick(minecraft);
		online.mistylauncher.legacy.features.AutoGGServers.tick(minecraft);
		Media.tick(minecraft);
		Visuals.tick(minecraft);
		MistyNetwork.tick(minecraft);
		online.mistylauncher.legacy.achievements.Fair.tick();
		online.mistylauncher.legacy.features.OfficialCapes.tick();
		if (minecraft.currentScreen == null && Keys.EDITOR.isPressed()) {
			minecraft.displayGuiScreen(Config.get().sideMenu ? new GridScreen(null) : new HudEditor(null));
		}
		// the Mistly conversations, on the last friend who wrote
		if (minecraft.currentScreen == null && Keys.REPLY.isPressed()) {
			online.mistylauncher.legacy.net.Chat.Last last = MistyNetwork.lastFriendMessage();
			ConversationsScreen.open(last == null ? null : last.uuid);
		}
		if (minecraft.currentScreen == null && Keys.FULLBRIGHT.isPressed() && minecraft.thePlayer != null) {
			Config config = Config.get();
			config.fullbright = !config.fullbright;
			Config.save();
			minecraft.ingameGUI.setRecordPlaying(new ChatComponentTranslation(config.fullbright ? "misty.fullbright.on" : "misty.fullbright.off").getFormattedText(), false);
		}
	}

	/** A mouse button pressed in game (0 left, 1 right…), for the CPS. */
	public static void mouseButton(final int button, final boolean pressed) {
		if (pressed && button >= 0 && Minecraft.getMinecraft().currentScreen == null) {
			Clicks.pressed(button);
		}
	}

	/** The wheel in game: true when the zoom takes it (the hotbar then stays as it is). */
	public static boolean wheel(final int dwheel) {
		return Minecraft.getMinecraft().currentScreen == null && Zoom.scroll(dwheel);
	}

	/** The local player hits something: reach, combo, kill sound, hit particles. */
	public static void attack(final EntityPlayer player, final Entity target) {
		Minecraft minecraft = Minecraft.getMinecraft();
		if (player == minecraft.thePlayer && target != null) {
			Combat.attacked(minecraft, target);
		}
	}
}
