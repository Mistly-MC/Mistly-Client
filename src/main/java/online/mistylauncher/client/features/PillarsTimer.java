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

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.ui.Ui;
import org.jspecify.annotations.Nullable;

/**
 * Pillars of Fortune on CubeCraft (1.21.11 and later): every few seconds the server gives each
 * player an item. A thin bar over the health (and the armour) fills up until the next one, with
 * the seconds left beside it.
 *
 * <ul>
 * <li>An item given: the items of the inventory add up to more than a tick before, with no
 * container open (a chest, a crafting table) and no item picked up from the ground around it (the
 * server says who picked an item up: {@link #pickedUp()}).</li>
 * <li>The time between two items is learnt: it is taken once two gaps in a row agree, so it
 * follows the server if it changes. Nothing is shown before.</li>
 * <li>Gone when the next item is late (dead, spectating, game over) or out of Pillars of Fortune.</li>
 * </ul>
 */
public final class PillarsTimer {
	private static final String MODE = "pillars of fortune";
	/** Ticks around a pick-up when a gain is no gift. */
	private static final int PICKUP_TICKS = 10;
	/** Ticks a gain waits for a late pick-up before it counts as a gift. */
	private static final int CONFIRM_TICKS = 4;
	private static final long MIN_GAP = 1_500_000_000L;
	private static final long MAX_GAP = 90_000_000_000L;
	private static final int WIDTH = 81;

	private static @Nullable String game;
	private static int ticks;
	private static int lastCount = -1;
	private static int lastPickup = -1000;
	/** A gain waiting for its confirmation: its tick and time, -1: none. */
	private static int pendingTick = -1;
	private static long pendingTime;
	private static long lastGift;
	private static long lastGap;
	private static long interval;
	/** The seconds shown, in tenths, and their text (made again only when they change). */
	private static int saidTenths = -1;
	private static String said = "";

	private PillarsTimer() {
	}

	private static boolean playing(final Minecraft minecraft) {
		if (!MistyClient.config().pillarsTimer || minecraft.player == null) {
			return false;
		}
		String mode = CubeCraftGame.mode();
		return mode != null && mode.toLowerCase(Locale.ROOT).startsWith(MODE);
	}

	private static void forget() {
		game = null;
		lastCount = -1;
		pendingTick = -1;
		lastGift = 0L;
		lastGap = 0L;
		interval = 0L;
	}

	/** The server says an item on the ground was picked up by this entity. */
	public static void pickedUp(final int entityId) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player != null && entityId == minecraft.player.getId()) {
			lastPickup = ticks;
			// a gain just before it was the item picked up
			if (pendingTick >= 0 && ticks - pendingTick <= PICKUP_TICKS) {
				pendingTick = -1;
			}
		}
	}

	/** Each client tick: the items counted, a gift found, the time between two learnt. */
	public static void tick(final Minecraft minecraft) {
		ticks++;
		if (!playing(minecraft)) {
			if (game != null || interval != 0L) {
				forget();
			}
			return;
		}
		// a new game (another countdown) learns again
		String mode = CubeCraftGame.mode();
		if (!mode.equals(game)) {
			forget();
			game = mode;
		}
		LocalPlayer player = minecraft.player;
		Inventory inventory = player.getInventory();
		int count = 0;
		for (int slot = 0, size = inventory.getContainerSize(); slot < size; slot++) {
			count += inventory.getItem(slot).getCount();
		}
		boolean gained = lastCount >= 0 && count > lastCount;
		lastCount = count;
		if (gained && !(online.mistylauncher.client.compat.Versions.screen() instanceof AbstractContainerScreen<?>) && ticks - lastPickup > PICKUP_TICKS && !player.isSpectator()) {
			pendingTick = ticks;
			pendingTime = System.nanoTime();
		}
		if (pendingTick >= 0 && ticks - pendingTick >= CONFIRM_TICKS) {
			pendingTick = -1;
			gift(pendingTime);
		}
	}

	private static void gift(final long time) {
		if (lastGift != 0L) {
			long gap = time - lastGift;
			if (gap >= MIN_GAP && gap <= MAX_GAP) {
				// two gaps in a row that agree (within 15 %): the time between two items
				if (lastGap != 0L && Math.abs(gap - lastGap) * 100L <= lastGap * 15L) {
					interval = interval == 0L ? gap : (interval + gap) / 2L;
				}
				lastGap = gap;
			}
		}
		lastGift = time;
	}

	/** With the HUD: the bar over the health and the armour, while the next item is awaited. */
	public static void render(final GuiGraphicsExtractor graphics, final Minecraft minecraft) {
		if (!playing(minecraft) || interval == 0L || minecraft.gameMode == null || !minecraft.gameMode.canHurtPlayer()) {
			return;
		}
		long since = System.nanoTime() - lastGift;
		// late: the player died, spectates or the game is over
		if (since > interval + interval / 2L) {
			return;
		}
		float done = Math.min(1.0F, (float)since / interval);
		LocalPlayer player = minecraft.player;
		int width = minecraft.getWindow().getGuiScaledWidth();
		int height = minecraft.getWindow().getGuiScaledHeight();
		// where the game puts the hearts (rows closer together when there are many) and the armour
		float health = Math.max(player.getMaxHealth(), player.getHealth());
		int rows = (int)Math.ceil((health + Math.ceil(player.getAbsorptionAmount())) / 2.0F / 10.0F);
		int rowHeight = Math.max(10 - (rows - 2), 3);
		int top = height - 39 - (rows - 1) * rowHeight;
		if (player.getArmorValue() > 0) {
			top -= 10;
		}
		int left = width / 2 - 91;
		int y = top - 4;
		graphics.fill(left, y, left + WIDTH, y + 2, 0x90000000);
		graphics.fill(left, y, left + Math.round(WIDTH * done), y + 2, Ui.ACCENT);
		int tenths = (int)Math.ceil((interval - Math.min(since, interval)) / 100_000_000.0);
		if (tenths != saidTenths) {
			saidTenths = tenths;
			said = tenths / 10 + "." + tenths % 10 + "s";
		}
		graphics.text(minecraft.font, said, left + WIDTH + 3, y - 3, Ui.TEXT, true);
	}
}
