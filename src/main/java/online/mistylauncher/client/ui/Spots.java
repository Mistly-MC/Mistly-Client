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

package online.mistylauncher.client.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import online.mistylauncher.client.compat.Painter;
import online.mistylauncher.client.view.Field;
import online.mistylauncher.client.view.Slide;
import online.mistylauncher.client.view.Spot;
import online.mistylauncher.client.view.View;
import org.jspecify.annotations.Nullable;

/** The game's widgets on the places of a view, on the screen that shows it: one sees the view, the game sees them. */
public final class Spots {
	/** A widget, and the place it is on. */
	private static final class Seat {
		final Spot spot;
		final AbstractWidget widget;
		final SpotWidget on;
		/** The keyboard was on it at the frame before. */
		boolean focused;

		<W extends AbstractWidget & SpotWidget> Seat(final Spot spot, final W widget) {
			this.spot = spot;
			this.widget = widget;
			this.on = widget;
		}
	}

	private final List<Seat> seats = new ArrayList<>();
	private float mouseX;
	private float mouseY;
	/** The keyboard chose last, not the mouse: what it is on is shown. */
	private boolean keyboard;

	/** Puts a widget on each place of the view (in place of the ones before). */
	public void put(final View view, final Consumer<AbstractWidget> add) {
		this.seats.clear();
		float unit = Painter.unit();
		for (Spot spot : view.spots) {
			Seat seat = seat(spot);
			if (seat != null) {
				move(seat, unit);
				this.seats.add(seat);
				add.accept(seat.widget);
			}
		}
	}

	/** Null for a place that only has an explanation: the view shows it. */
	private static @Nullable Seat seat(final Spot spot) {
		if (spot instanceof Slide slide) {
			return new Seat(spot, new SpotSlider(slide));
		} else if (spot instanceof Field field) {
			return new Seat(spot, new SpotField(field));
		}
		return spot.action == null ? null : new Seat(spot, new SpotButton(spot));
	}

	private static void move(final Seat seat, final float unit) {
		Spot spot = seat.spot;
		int left = Math.round(spot.x * unit);
		int top = Math.round(spot.y * unit);
		int past = seat.on.past();
		//? if >=1.19.3 {
		seat.widget.setX(left - past);
		seat.widget.setY(top);
		//?} else {
		/*seat.widget.x = left - past;
		seat.widget.y = top;
		*///?}
		seat.on.size(Math.round((spot.x + spot.w) * unit) - left + past * 2, Math.round((spot.y + spot.h) * unit) - top);
		seat.widget.visible = spot.shown;
		seat.widget.active = spot.enabled;
		seat.on.refresh();
	}

	/** After each frame of the view: the widgets go where it drew them. */
	public void follow() {
		//? if >=26.4 {
		/*boolean clicking = Minecraft.getInstance().getLastInputType().isMouse();
		*///?} else
		boolean clicking = Minecraft.getInstance().mouseHandler.isLeftPressed();
		float x = Painter.mouseX();
		float y = Painter.mouseY();
		if (Math.abs(x - this.mouseX) + Math.abs(y - this.mouseY) > 1.0F || clicking) {
			this.keyboard = false;
			this.mouseX = x;
			this.mouseY = y;
		}
		float unit = Painter.unit();
		for (int i = 0; i < this.seats.size(); i++) {
			Seat seat = this.seats.get(i);
			boolean focused = seat.widget.isFocused();
			// a quick click is over before its frame: it is the mouse that is there
			if (focused && !seat.focused && !clicking && !seat.spot.holds(x, y)) {
				this.keyboard = true;
			}
			seat.focused = focused;
		}
		for (int i = 0; i < this.seats.size(); i++) {
			Seat seat = this.seats.get(i);
			move(seat, unit);
			seat.spot.focused = this.keyboard && seat.focused;
		}
	}

	/** The view gave a text box another text: the widget has it now, before the next key. */
	public void sync() {
		for (Seat seat : this.seats) {
			seat.on.refresh();
		}
	}

	/** The mouse clicked on this place: whether it is for it. */
	static boolean takes(final Spot spot) {
		return spot.takes(Painter.mouseX(), Painter.mouseY(), View.clock());
	}

	/** The place the keyboard is on; null: none. */
	public @Nullable Spot focused() {
		for (Seat seat : this.seats) {
			if (seat.widget.isFocused()) {
				return seat.spot;
			}
		}
		return null;
	}

	/** One writes in a text box. */
	public boolean writing() {
		return this.focused() instanceof Field;
	}

	/** Puts the keyboard on this place; false: it is not one of the view now. */
	public boolean focus(final Screen screen, final @Nullable Spot spot) {
		for (Seat seat : this.seats) {
			if (seat.spot == spot) {
				screen.setFocused(seat.widget);
				//? if <1.19.4 {
				/*// nor the one before that it lost the keyboard
				for (Seat other : this.seats) {
					if (other != seat && other.widget.isFocused()) {
						if (other.widget instanceof SpotField box) {
							box.setFocus(false);
						} else {
							other.widget.changeFocus(true);
						}
					}
				}
				*///?}
				//? if <1.19.4 {
				/*// before, a screen did not tell the widget
				if (seat.widget instanceof SpotField box) {
					box.setFocus(true);
				} else if (!seat.widget.isFocused()) {
					seat.widget.changeFocus(true);
				}
				*///?}
				seat.focused = true;
				return true;
			}
		}
		return false;
	}
}
