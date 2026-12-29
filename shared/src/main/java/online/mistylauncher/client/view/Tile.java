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

package online.mistylauncher.client.view;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** A module on the grid: what it looks like, its name, its switch, and its settings. */
public final class Tile {
	public final String id;
	public final String name;
	/** Its whole name, on its page: a tile has little room. */
	String title;
	/** Next to the switch of its page; null: the view's word. */
	String shown;
	/** What it does, in a sentence or two. */
	public final String tip;
	final Preview preview;
	final BooleanSupplier on;
	final Runnable flip;
	/** Makes the page of its settings when it opens; null: it has none. */
	private Supplier<Page> page;
	/** Or opens a screen of its own. */
	private Runnable screen;

	/** The tab it is under. */
	int tab;
	final Spot spot;
	/** Its line in the panel on the side: chooses it. */
	final Spot row;
	/** A module of the HUD: goes where it is moved, and puts it back as it was at first; null for the others. */
	Runnable move;
	Runnable reset;
	Spot gear;
	/** 0 to 1, follows its switch. */
	float lit;
	/** What the search looks in. */
	String words;
	/** Its name, cut to what there is room for on a tile. */
	String cut;
	float room;

	public Tile(final String id, final String name, final String tip, final Preview preview, final BooleanSupplier on, final Runnable flip) {
		this.id = id;
		this.name = name;
		this.title = name;
		this.tip = tip;
		this.preview = preview;
		this.on = on;
		this.flip = flip;
		this.lit = on.getAsBoolean() ? 1.0F : 0.0F;
		this.words = GridView.plain(name + ' ' + id);
		this.spot = new Spot(name, flip);
		this.row = new Spot(name, null);
		this.spot.on = on;
		this.spot.tip = tip;
		// long enough to go over the grid without one popping up on each tile
		this.spot.tipAfter = 0.8F;
	}

	/** Its whole name, when the one of its tile is a shorter one. */
	public Tile title(final String title) {
		this.title = title;
		this.spot.label = title;
		this.row.label = title;
		this.words = GridView.plain(title + ' ' + this.name + ' ' + this.id);
		return this;
	}

	/** What its switch does, next to it on its page. */
	public Tile shown(final String shown) {
		this.shown = shown;
		return this;
	}

	public Tile page(final Supplier<Page> page) {
		this.page = page;
		return this;
	}

	public Tile screen(final Runnable screen) {
		this.screen = screen;
		return this;
	}

	/** It is somewhere on the screen of the game. */
	public Tile placed(final Runnable move, final Runnable reset) {
		this.move = move;
		this.reset = reset;
		return this;
	}

	/** Its settings; an empty page when it has none. */
	Page make() {
		return this.page == null ? new Page() : this.page.get();
	}

	/** It opens a screen of its own. */
	boolean opens() {
		return this.screen != null;
	}

	/** Its button for the settings, on a tile that has some. */
	void gear(final GridView view, final String label) {
		if (this.page != null || this.screen != null) {
			this.gear = new Spot(label, this.screen != null ? this.screen : () -> view.open(this, this.page.get()));
		}
	}
}
