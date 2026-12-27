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
import org.jspecify.annotations.Nullable;

/**
 * Pillars of Fortune on CubeCraft (1.21.11 and later): every few seconds the server gives each
 * player an item. Over the health, centred: "New item in:", a bar of green segments that fills
 * up until the next one, and the seconds left.
 *
 * <ul>
 * <li>An item given: the items of the inventory add up to more than a tick before, with no
 * container open (a chest, a crafting table) and no item picked up from the ground around it (the
 * server says who picked an item up: {@link #pickedUp()}).</li>
 * <li>The time between two items is learnt (CubeCraft does not say it): the first gap is taken at
 * once, the next ones that agree with it (within 15 %) refine it, and two in a row that agree
 * with each other but not with it replace it (the server changed it). Nothing is shown before
 * the second item.</li>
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
	private static final int SEGMENTS = 30;
	private static final int GREEN = 0xFF55FF55;
	private static final int GREY = 0xFF4A4A4A;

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
	/** "New item in:" in the game's language, and the language it was read in. */
	private static String label = "";
	private static @Nullable String labelLanguage;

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
				if (interval == 0L) {
					interval = gap;
				} else if (agree(gap, interval)) {
					interval = (interval * 3L + gap) / 4L;
				} else if (lastGap != 0L && agree(gap, lastGap)) {
					// the server changed it
					interval = gap;
				}
				lastGap = gap;
			}
		}
		lastGift = time;
	}

	private static boolean agree(final long one, final long other) {
		return Math.abs(one - other) * 100L <= other * 15L;
	}

	/** With the HUD: the line over the health, while the next item is awaited. */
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
		// where the game puts the hearts (rows closer together when there are many) and the armour:
		// the line goes where the game writes over the hotbar, or above the hearts when they reach it
		float health = Math.max(player.getMaxHealth(), player.getHealth());
		int rows = (int)Math.ceil((health + Math.ceil(player.getAbsorptionAmount())) / 2.0F / 10.0F);
		int rowHeight = Math.max(10 - (rows - 2), 3);
		int top = height - 39 - (rows - 1) * rowHeight - (player.getArmorValue() > 0 ? 10 : 0);
		int y = Math.min(height - 72, top - 23);
		String language = minecraft.options.languageCode;
		if (!language.equals(labelLanguage)) {
			labelLanguage = language;
			label = net.minecraft.network.chat.Component.translatable("misty.pillars.next").getString();
		}
		int tenths = (int)Math.ceil((interval - Math.min(since, interval)) / 100_000_000.0);
		if (tenths != saidTenths) {
			saidTenths = tenths;
			said = tenths / 10 + "." + tenths % 10 + "s";
		}
		int labelWidth = minecraft.font.width(label);
		int barWidth = SEGMENTS * 2 - 1;
		int x = (width - (labelWidth + 4 + barWidth + 4 + minecraft.font.width(said))) / 2;
		graphics.text(minecraft.font, label, x, y, 0xFFE0E0E0, true);
		x += labelWidth + 4;
		int green = Math.round(SEGMENTS * done);
		for (int segment = 0; segment < SEGMENTS; segment++) {
			graphics.fill(x + segment * 2, y, x + segment * 2 + 1, y + 7, segment < green ? GREEN : GREY);
		}
		graphics.text(minecraft.font, said, x + barWidth + 4, y, 0xFFFFFFFF, true);
	}
}
