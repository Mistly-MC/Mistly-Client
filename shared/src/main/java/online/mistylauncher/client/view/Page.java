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

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/** The settings of a module: its tile twice as big on the left, a line for each on the right. */
public final class Page {
	/** What the game draws over the big picture, at this place in pixels. */
	public interface Scene {
		void draw(float left, float top, float right, float bottom);
	}

	/** What is behind the scene ({@link #scene}). */
	public static final int GAME = 0;
	public static final int DARK = 1;
	public static final int LIGHT = 2;

	/** Its tabs, when it has several lists of settings. */
	final List<Spot> tabs = new ArrayList<>();
	final List<List<Option>> options = new ArrayList<>();
	/** Under the big picture. */
	final List<Option> under = new ArrayList<>();
	Scene scene;
	Held held;
	IntSupplier back;
	Runnable closed;
	/** The tab shown. */
	int at;
	final Panel.Pill pill = new Panel.Pill();

	public Page() {
		this.options.add(new ArrayList<>());
	}

	public Page(final Option... options) {
		this();
		for (Option option : options) {
			this.add(option);
		}
	}

	/** What is added next goes under this tab. */
	public Page tab(final String name) {
		if (!this.tabs.isEmpty()) {
			this.options.add(new ArrayList<>());
		}
		this.tabs.add(new Spot(name, null));
		return this;
	}

	public Page add(final Option option) {
		this.options.get(this.options.size() - 1).add(option);
		return this;
	}

	public Page under(final Option option) {
		this.under.add(option);
		return this;
	}

	/** In place of the module's preview: the game's own drawing, on {@link #GAME}, {@link #DARK} or {@link #LIGHT}. */
	public Page scene(final IntSupplier back, final Scene scene) {
		this.back = back;
		this.scene = scene;
		return this;
	}

	/** In place of the module's preview: the fire, the shield and the sword one has in front of the eyes; each says if it is low, or short (no {@code shield} before 1.9: null). */
	public Page held(final BooleanSupplier fire, final BooleanSupplier shield, final BooleanSupplier sword) {
		this.held = new Held(fire, shield, sword);
		return this;
	}

	/** Once it is closed, or the whole grid. */
	public Page closed(final Runnable closed) {
		this.closed = closed;
		return this;
	}

	List<Option> shown() {
		return this.options.get(this.at);
	}
}
