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
//? if >=1.19.4 {
import java.util.function.Predicate;
import net.minecraft.client.gui.navigation.ScreenDirection;
//?}
import online.mistylauncher.client.MistyClient;

/**
 * Server columns (option of the general settings, off by default): the multiplayer screen's
 * servers in a grid of up to three columns, filled row by row (left, middle, right). The "scanning
 * for games on your local network" header gets a row of its own across the whole grid. The list
 * places its entries itself since 1.21.9 ({@link #layout}); before, it draws them by index and the
 * mixin asks {@link #cells} where each index goes.
 */
public final class ServerGrid {
	public static final int MAX_COLUMNS = 3;
	/** narrower than this the entries' text gets too cramped: fewer columns instead */
	private static final int MIN_COLUMN_WIDTH = 200;
	public static final int GAP = 4;
	/** room kept at each side of the grid, for the scroll bar on the right */
	private static final int SIDE_MARGIN = 16;

	// before 1.21.9: the entries, the left of each and the game's row left after the last layout,
	// for the entries' own clicks (the buttons on their icon)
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

	/** Before 1.21.9: keeps where each entry was placed, and the game's row left, for {@link #clickX}. */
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

	//? if >=1.21.9 {
	/**
	 * Places the entries when {@code apply}, and returns the height they take either way.
	 */
	public static int layout(final ServerSelectionList list, final boolean apply) {
		List<ServerSelectionList.Entry> entries = list.children();
		int columns = columns(list.getWidth());
		int width = columnWidth(list.getWidth(), list.getRowWidth());
		int left = gridLeft(list.getX(), list.getWidth(), list.getRowWidth());
		int top = list.getY() + 2 - (int) list.scrollAmount();
		int[][] cells = cells(entries, columns);
		int y = top;
		int row = 0;
		int rowHeight = 0;
		for (int i = 0; i < cells.length; i++) {
			ServerSelectionList.Entry entry = entries.get(i);
			if (cells[i][0] != row) {
				y += rowHeight;
				row = cells[i][0];
				rowHeight = 0;
			}
			if (apply) {
				boolean whole = cells[i][1] < 0;
				entry.setX(whole ? left : left + cells[i][1] * (width + GAP));
				entry.setY(y);
				entry.setWidth(whole ? gridWidth(list.getWidth(), list.getRowWidth()) : width);
			}
			rowHeight = Math.max(rowHeight, entry.getHeight());
		}
		return y + rowHeight - top;
	}

	public static int gridRight(final ServerSelectionList list) {
		return gridLeft(list.getX(), list.getWidth(), list.getRowWidth()) + gridWidth(list.getWidth(), list.getRowWidth());
	}
	//?}

	//? if >=1.19.4 {
	/**
	 * The entry the arrow keys move to: up and down change the row, left and right the column.
	 * Null past the first or last row, like the game, so the focus can leave the list; the entry
	 * itself at the ends of a row.
	 */
	public static <E> E next(final List<E> entries, final int columns, final ScreenDirection direction, final Predicate<E> allowed, final E from) {
		int[][] cells = cells(entries, columns);
		int index = entries.indexOf(from);
		if (index < 0) {
			return null;
		}
		int[] start = cells[index];
		switch (direction) {
			case LEFT, RIGHT -> {
				int target = index + (direction == ScreenDirection.RIGHT ? 1 : -1);
				if (target < 0 || target >= entries.size()) {
					return from;
				}
				E candidate = entries.get(target);
				return cells[target][0] == start[0] && allowed.test(candidate) ? candidate : from;
			}
			default -> {
				int step = direction == ScreenDirection.DOWN ? 1 : -1;
				E best = null;
				int bestRow = -1;
				int bestDistance = Integer.MAX_VALUE;
				for (int i = index + step; i >= 0 && i < entries.size(); i += step) {
					int[] cell = cells[i];
					if (cell[0] == start[0] || !allowed.test(entries.get(i))) {
						continue;
					}
					if (bestRow != -1 && cell[0] != bestRow) {
						break;
					}
					bestRow = cell[0];
					int distance = Math.abs(Math.max(cell[1], 0) - Math.max(start[1], 0));
					if (distance < bestDistance) {
						best = entries.get(i);
						bestDistance = distance;
					}
				}
				return best;
			}
		}
	}
	//?}
}
