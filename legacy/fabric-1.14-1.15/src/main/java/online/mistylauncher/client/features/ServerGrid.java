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

import java.util.List;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import online.mistylauncher.client.MistyClient;

/**
 * Server columns (option of the general settings, off by default): the multiplayer screen's
 * servers in a grid of up to three columns, filled row by row (left, middle, right). The "scanning
 * for games on your local network" header gets a row of its own across the whole grid. The list draws
 * its entries by index: the mixin asks {@link #cells} where each index goes.
 */
public final class ServerGrid {
	public static final int MAX_COLUMNS = 3;
	/** narrower than this the entries' text gets too cramped: fewer columns instead */
	private static final int MIN_COLUMN_WIDTH = 200;
	public static final int GAP = 4;
	/** room kept at each side of the grid, for the scroll bar on the right */
	private static final int SIDE_MARGIN = 16;

	// the entries, the left of each and the game's row left after the last layout, for the
	// entries' own clicks (the buttons on their icon)
	private static List<?> lastEntries = List.of();
	private static int[] lastLefts = new int[0];
	private static int lastGameLeft;

	private ServerGrid() {
	}

	/** Whether the list is the server list and the option is on. */
	public static boolean on(final Object list) {
		return list instanceof ServerSelectionList && MistyClient.config().serverColumns;
	}

	public static int columns(final int listWidth) {
		int fit = (listWidth - 2 * SIDE_MARGIN + GAP) / (MIN_COLUMN_WIDTH + GAP);
		return Math.max(1, Math.min(MAX_COLUMNS, fit));
	}

	public static int columnWidth(final int listWidth, final int rowWidth) {
		int columns = columns(listWidth);
		return Math.min(rowWidth, (listWidth - 2 * SIDE_MARGIN - (columns - 1) * GAP) / columns);
	}

	public static int gridWidth(final int listWidth, final int rowWidth) {
		int columns = columns(listWidth);
		return columns * columnWidth(listWidth, rowWidth) + (columns - 1) * GAP;
	}

	public static int gridLeft(final int listX, final int listWidth, final int rowWidth) {
		return listX + (listWidth - gridWidth(listWidth, rowWidth)) / 2;
	}

	/**
	 * The row and column of each entry, filled row by row; the LAN header takes a whole row (its
	 * column is -1).
	 */
	public static int[][] cells(final List<?> entries, final int columns) {
		int[][] cells = new int[entries.size()][];
		int row = 0;
		int column = 0;
		for (int i = 0; i < cells.length; i++) {
			if (entries.get(i) instanceof ServerSelectionList.LANHeader) {
				if (column > 0) {
					row++;
				}
				cells[i] = new int[] { row++, -1 };
				column = 0;
				continue;
			}
			cells[i] = new int[] { row, column };
			if (++column == columns) {
				row++;
				column = 0;
			}
		}
		return cells;
	}

	/** How many rows the cells take. */
	public static int rows(final int[][] cells) {
		return cells.length == 0 ? 0 : cells[cells.length - 1][0] + 1;
	}

	/** Keeps where each entry was placed, and the game's row left, for {@link #clickX}. */
	public static void remember(final List<?> entries, final int[] lefts, final int gameLeft) {
		lastEntries = entries;
		lastLefts = lefts;
		lastGameLeft = gameLeft;
	}

	/**
	 * The mouse's x for a click on the entry: the entry finds its buttons from the game's row left
	 * (the same for every entry), so the click is moved by as much as its column is.
	 */
	public static double clickX(final Object entry, final double mouseX) {
		if (!MistyClient.config().serverColumns) {
			return mouseX;
		}
		int i = lastEntries.indexOf(entry);
		return i >= 0 && i < lastLefts.length ? mouseX - lastLefts[i] + lastGameLeft : mouseX;
	}
}
