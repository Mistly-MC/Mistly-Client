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
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Type;

/** A setting, on a line of a module's page. */
public abstract class Option {
	/** Between two lines. */
	static final float GAP = 12.0F;
	private static final float ROW = 76.0F;
	private static final float SIDE = 24.0F;
	private static final float ROUND = 20.0F;
	private static final int TRACK = 0xFF33333A;
	private static final Type NAME = View.medium(23.0F, -0.02F);
	private static final Type VALUE = View.bold(23.0F, -0.02F);
	private static final Type SMALL = View.medium(19.0F, -0.01F);
	private static final Type SMALL_ON = View.bold(19.0F, -0.01F);
	private static final Type CLASH = View.medium(16.0F, 0.0F);
	private static final Type NOTE = View.regular(19.0F, 0.0F);
	private static final Type BUTTON = View.bold(20.0F, -0.015F);
	private static final Type INPUT = View.medium(21.0F, 0.0F);

	/** Its places to click. */
	final List<Spot> spots = new ArrayList<>();
	private BooleanSupplier useful = () -> true;
	float x;
	float y;
	float w;
	/** On the panel on the side: a thin line under it instead of a card around it, and closer to the others. */
	boolean flat;
	/** Its name on the lines it needs, on that panel. */
	private List<String> lines;
	private float room;
	/** 1, or less while it does nothing. */
	private float strength = 1.0F;

	Option() {
	}

	/** Out of these times it does nothing (what it changes is off): it is greyed. */
	public Option when(final BooleanSupplier useful) {
		this.useful = useful;
		return this;
	}

	/** What it does, in a sentence. */
	public Option tip(final String tip) {
		for (Spot spot : this.spots) {
			if (spot.tip == null) {
				spot.tip = tip;
			}
		}
		return this;
	}

	/** From its sides to what is on it. */
	final float side() {
		return this.flat ? 0.0F : SIDE;
	}

	final float row() {
		return this.flat ? 68.0F : ROW;
	}

	/** What is behind it, this high. */
	final void back(final Canvas canvas, final float high, final int color) {
		if (this.flat) {
			canvas.rect(this.x, this.y + high - 1.0F, this.w, 1.0F, Panel.LINE);
		} else {
			canvas.round(this.x, this.y, this.w, high, ROUND, color);
		}
	}

	/** How high it is with this name on the lines it needs, {@code room} wide. */
	final float high(final Canvas canvas, final String name, final float room) {
		if (!this.flat) {
			return ROW;
		}
		if (this.lines == null || this.room != room) {
			this.room = room;
			this.lines = canvas.wrap(NAME, name, room);
		}
		return Math.max(68.0F, this.lines.size() * 28.0F + 24.0F);
	}

	/** The name {@link #high} was asked for, around this height. */
	final void name(final Canvas canvas, final String name, final float middle) {
		if (!this.flat) {
			canvas.text(NAME, name, this.x + SIDE, middle, View.TEXT);
			return;
		}
		float at = middle - (this.lines.size() - 1) * 14.0F;
		for (int i = 0; i < this.lines.size(); i++) {
			canvas.text(NAME, this.lines.get(i), this.x, at + i * 28.0F, View.TEXT);
		}
	}

	/** Puts it there; {@code names} is the room the names take on the lines of the page that slide. Returns its height. */
	float place(final Canvas canvas, final float x, final float y, final float w, final float names) {
		this.x = x;
		this.y = y;
		this.w = w;
		boolean now = this.useful.getAsBoolean();
		for (int i = 0; i < this.spots.size(); i++) {
			this.spots.get(i).enabled = now;
		}
		return this.lay(canvas, names);
	}

	void draw(final Canvas canvas, final float time, final float passed) {
		this.strength = Ease.mix(this.strength, this.useful.getAsBoolean() ? 1.0F : 0.35F, Ease.follow(passed, 16.0F));
		canvas.push();
		canvas.fade(this.strength);
		this.paint(canvas, time, passed);
		canvas.pop();
	}

	abstract float lay(Canvas canvas, float names);

	abstract void paint(Canvas canvas, float time, float passed);

	/** The width of its name, on a line that slides (0 on the others). */
	float name(final Canvas canvas) {
		return 0.0F;
	}

	/** A switch, 48 × 28, its left and its middle here; {@code lit}: 0 off, 1 on. */
	static void toggle(final Canvas canvas, final float x, final float centerY, final float lit) {
		canvas.round(x, centerY - 14.0F, 48.0F, 28.0F, 14.0F, Ease.blend(TRACK, View.WHITE, lit));
		canvas.push();
		canvas.move(20.0F * lit, 0.0F);
		canvas.disc(x + 14.0F, centerY, 10.0F, Ease.blend(0xFF8B8B95, View.INK, lit));
		canvas.pop();
	}

	/** On or off. */
	public static Option toggle(final String name, final BooleanSupplier on, final Consumer<Boolean> change) {
		Spot row = new Spot(name, () -> change.accept(!on.getAsBoolean()));
		row.on = on;
		Option option = new Option() {
			private float lit = on.getAsBoolean() ? 1.0F : 0.0F;

			@Override
			float lay(final Canvas canvas, final float names) {
				row.at(this.x, this.y, this.w, this.high(canvas, name, this.w - 72.0F));
				return row.h;
			}

			@Override
			void paint(final Canvas canvas, final float time, final float passed) {
				this.lit = Ease.mix(this.lit, on.getAsBoolean() ? 1.0F : 0.0F, Ease.follow(passed, 22.0F));
				float middle = this.y + row.h / 2.0F;
				this.back(canvas, row.h, Ease.blend(View.CARD, GridView.OVER, row.glow));
				this.name(canvas, name, middle);
				toggle(canvas, this.x + this.w - this.side() - 48.0F, middle, this.lit);
			}
		};
		option.spots.add(row);
		return option;
	}

	/** A number between two others, by steps; {@code say} writes it. */
	public static Option slider(final String name, final double min, final double max, final double step, final DoubleSupplier value, final DoubleConsumer change,
		final DoubleFunction<String> say) {
		Slide slide = new Slide(name) {
			private double written = Double.NaN;
			private String said;

			@Override
			public float part() {
				return (float)Math.max(0.0, Math.min(1.0, (value.getAsDouble() - min) / (max - min)));
			}

			@Override
			public void put(final float part) {
				double next = min + Math.round(part * (max - min) / step) * step;
				if (next != value.getAsDouble()) {
					change.accept(Math.max(min, Math.min(max, next)));
				}
			}

			@Override
			public void step(final int way) {
				change.accept(Math.max(min, Math.min(max, value.getAsDouble() + way * step)));
			}

			@Override
			public String said() {
				double now = value.getAsDouble();
				if (now != this.written) {
					this.written = now;
					this.said = say.apply(now);
				}
				return this.said;
			}
		};
		Spot row = new Spot(name, null);
		Option option = new Option() {
			private float knob = slide.part();
			private float room;
			private float trackX;
			private float trackW;
			/** Its track is under its name: both don't fit on a line. */
			private boolean low;

			@Override
			float name(final Canvas canvas) {
				return canvas.width(NAME, name);
			}

			@Override
			float lay(final Canvas canvas, final float names) {
				if (this.room == 0.0F) {
					this.room = Math.max(64.0F, Math.max(canvas.width(VALUE, say.apply(min)), canvas.width(VALUE, say.apply(max))));
				}
				this.low = this.flat && canvas.width(NAME, name) > names + 1.0F;
				this.trackX = this.low ? this.x + 13.0F : this.x + this.side() + names + 30.0F;
				this.trackW = this.low ? this.w - 26.0F : this.x + this.w - this.side() - this.room - 30.0F - this.trackX;
				float high = this.low ? 108.0F : this.row();
				// the knob goes from one end to the other: the mouse has it by its middle
				slide.at(this.trackX, this.y + (this.low ? 50.0F : 12.0F), this.trackW, high - (this.low ? 56.0F : 24.0F));
				row.at(this.x, this.y, this.w, high);
				return high;
			}

			@Override
			void paint(final Canvas canvas, final float time, final float passed) {
				this.knob = Ease.mix(this.knob, slide.part(), Ease.follow(passed, 30.0F));
				float middle = this.y + (this.low ? 34.0F : row.h / 2.0F);
				float at = this.trackW * this.knob;
				this.back(canvas, row.h, View.CARD);
				canvas.text(NAME, name, this.x + this.side(), middle, View.TEXT);
				canvas.ending(VALUE, slide.said(), this.x + this.w - this.side(), middle, View.TEXT);
				middle = slide.y + slide.h / 2.0F;
				canvas.round(this.trackX, middle - 5.0F, this.trackW, 10.0F, 5.0F, TRACK);
				canvas.round(this.trackX, middle - 5.0F, Math.max(10.0F, at), 10.0F, 5.0F, View.WHITE);
				canvas.push();
				canvas.move(at, 0.0F);
				canvas.disc(this.trackX, middle, 19.0F, View.CARD);
				canvas.disc(this.trackX, middle, 13.0F + slide.glow * 1.5F, View.WHITE);
				canvas.pop();
			}
		};
		option.spots.add(slide);
		option.spots.add(row);
		return option;
	}

	/** One among a few names. */
	public static Option choice(final String name, final String[] names, final IntSupplier chosen, final IntConsumer change) {
		Spot[] places = new Spot[names.length];
		Spot row = new Spot(name, null);
		Option option = new Option() {
			private final Panel.Pill pill = new Panel.Pill();

			@Override
			float lay(final Canvas canvas, final float labels) {
				float all = 8.0F;
				for (String one : names) {
					all += canvas.width(SMALL_ON, one) + 36.0F;
				}
				// under its name when both don't fit on a line
				boolean low = all + canvas.width(NAME, name) + this.side() * 2.0F + 20.0F > this.w;
				float left = low ? this.x + Math.max(0.0F, this.side() - 4.0F) : this.x + this.w - (this.flat ? 0.0F : 10.0F) - all;
				float top = this.y + (low ? 66.0F : (this.row() - 56.0F) / 2.0F);
				float at = left + 4.0F;
				for (int i = 0; i < names.length; i++) {
					float wide = canvas.width(SMALL_ON, names[i]) + 36.0F;
					places[i].at(at, top + 4.0F, wide, 48.0F);
					at += wide;
				}
				float high = low ? 132.0F : this.row();
				row.at(this.x, this.y, this.w, high);
				return high;
			}

			@Override
			void paint(final Canvas canvas, final float time, final float passed) {
				Spot on = places[Math.max(0, Math.min(names.length - 1, chosen.getAsInt()))];
				Spot first = places[0];
				Spot last = places[names.length - 1];
				this.back(canvas, row.h, View.CARD);
				canvas.text(NAME, name, this.x + this.side(), this.y + this.row() / 2.0F, View.TEXT);
				canvas.round(first.x - 4.0F, first.y - 4.0F, last.x + last.w - first.x + 8.0F, 56.0F, 16.0F, View.BUTTON);
				this.pill.draw(canvas, this.x, on, 13.0F, passed);
				for (int i = 0; i < names.length; i++) {
					Spot place = places[i];
					canvas.centered(place == on ? SMALL_ON : SMALL, names[i], place.x + place.w / 2.0F, place.y + 24.0F, place == on ? View.INK : Ease.blend(View.MUTED, View.TEXT, place.glow));
				}
			}
		};
		for (int i = 0; i < names.length; i++) {
			int one = i;
			places[i] = new Spot(name + " " + names[i], () -> change.accept(one));
			option.spots.add(places[i]);
		}
		option.spots.add(row);
		return option;
	}

	/** One among these colours; {@code names} say them. */
	public static Option colors(final String name, final IntSupplier[] colors, final String[] names, final IntSupplier chosen, final IntConsumer change) {
		Spot[] places = new Spot[colors.length];
		Option option = new Option() {
			private float high;

			@Override
			float lay(final Canvas canvas, final float labels) {
				float all = colors.length * 42.0F - 12.0F;
				boolean low = all + canvas.width(NAME, name) + this.side() * 2.0F + 24.0F > this.w;
				// from the ring around the chosen one
				float edge = Math.max(5.0F, this.side());
				float left = low ? this.x + edge : this.x + this.w - edge - all;
				float middle = this.y + (low ? 94.0F : this.row() / 2.0F);
				for (int i = 0; i < places.length; i++) {
					places[i].at(left + i * 42.0F - 6.0F, middle - 21.0F, 42.0F, 42.0F);
				}
				this.high = low ? 128.0F : this.row();
				return this.high;
			}

			@Override
			void paint(final Canvas canvas, final float time, final float passed) {
				this.back(canvas, this.high, View.CARD);
				canvas.text(NAME, name, this.x + this.side(), this.y + this.row() / 2.0F, View.TEXT);
				int on = chosen.getAsInt();
				for (int i = 0; i < places.length; i++) {
					Spot place = places[i];
					float centerX = place.x + 21.0F;
					float centerY = place.y + 21.0F;
					canvas.disc(centerX, centerY, 15.0F, 0xFF000000 | colors[i].getAsInt());
					if (i == on) {
						canvas.ring(centerX - 20.0F, centerY - 20.0F, 40.0F, 40.0F, 20.0F, 2.5F, View.WHITE);
					} else {
						canvas.ring(centerX - 15.0F, centerY - 15.0F, 30.0F, 30.0F, 15.0F, 2.0F, Ease.fade(View.WHITE, 0.14F + 0.5F * place.glow));
					}
				}
			}
		};
		for (int i = 0; i < places.length; i++) {
			int one = i;
			places[i] = new Spot(name + " " + names[i], () -> change.accept(one));
			places[i].tip = names[i];
			option.spots.add(places[i]);
		}
		return option;
	}

	/** Something to write, under its name; {@code state} says what the text is worth, in this colour. */
	public static Option text(final String name, final String hint, final String text, final int max, final Consumer<String> change, final Supplier<String> state, final IntSupplier color) {
		Field field = new Field(name, text, max, change);
		Option option = new Option() {
			@Override
			float lay(final Canvas canvas, final float labels) {
				float edge = this.flat ? 0.0F : 14.0F;
				field.at(this.x + edge, this.y + 62.0F, this.w - edge * 2.0F, 56.0F);
				return 132.0F;
			}

			@Override
			void paint(final Canvas canvas, final float time, final float passed) {
				this.back(canvas, 132.0F, View.CARD);
				canvas.text(NAME, name, this.x + this.side(), this.y + 35.0F, View.TEXT);
				if (state != null && canvas.width(NAME, name) + canvas.width(SMALL, state.get()) + SIDE * 3.0F < this.w) {
					canvas.ending(SMALL, state.get(), this.x + this.w - this.side(), this.y + 35.0F, color.getAsInt());
				}
				canvas.round(field.x, field.y, field.w, field.h, 14.0F, Ease.blend(View.BUTTON, View.BUTTON_OVER, field.writing ? 1.0F : field.glow));
				field.draw(canvas, INPUT, field.x + 18.0F, field.y + field.h / 2.0F, field.w - 36.0F, hint, time);
			}
		};
		option.spots.add(field);
		return option;
	}

	/** A key of the game that the player can change. */
	public interface Key {
		/** The one it is on now. */
		String said();

		/** What else is on the same one; null: nothing. */
		String clash();

		/** The next key pressed is for it. */
		boolean waits();

		/** It is not on its first one any more. */
		boolean moved();

		/** Waits for the next key pressed, or no longer does. */
		void ask();

		/** Puts it back on its first one. */
		void reset();
	}

	/** A key: a click, then the next one pressed takes its place. {@code reset} says what the arrow next to it does. */
	public static Option key(final String name, final Key key, final String press, final String tip, final String reset) {
		Spot place = new Spot(name, key::ask);
		place.tip = tip;
		Spot first = new Spot(name + ", " + reset, key::reset);
		first.tip = reset;
		Option option = new Option() {
			private float high;

			@Override
			float lay(final Canvas canvas, final float labels) {
				float wide = Math.max(this.flat ? 90.0F : 120.0F, canvas.width(SMALL_ON, this.text()) + (this.flat ? 28.0F : 40.0F));
				place.label = name + ", " + this.text();
				this.high = this.high(canvas, name, this.w - wide - 66.0F) + (this.flat && key.clash() != null ? 22.0F : 0.0F);
				place.at(this.x + this.w - this.side() / 2.0F - wide, this.y + (this.high - 52.0F) / 2.0F, wide, 52.0F);
				// off the page when there is nothing to put back: no place for it
				first.enabled = key.moved();
				first.at(place.x - 8.0F - 44.0F, place.y + 4.0F, 44.0F, first.enabled ? 44.0F : 0.0F);
				return this.high;
			}

			private String text() {
				return key.waits() ? press : key.said();
			}

			@Override
			void paint(final Canvas canvas, final float time, final float passed) {
				float middle = this.y + this.high / 2.0F;
				this.back(canvas, this.high, View.CARD);
				String clash = key.clash();
				this.name(canvas, name, clash == null ? middle : middle - 13.0F);
				if (clash != null) {
					canvas.text(CLASH, canvas.cut(CLASH, clash, first.x - this.x - this.side() - 12.0F), this.x + this.side(), this.flat ? this.y + this.high - 20.0F : middle + 15.0F, View.MUTED);
				}
				if (first.enabled) {
					canvas.round(first.x, place.y + 4.0F, 44.0F, 44.0F, 13.0F, Ease.fade(View.BUTTON_OVER, first.glow));
					canvas.icon("undo", first.x + 22.0F, middle, 21.0F, 2.0F, Ease.blend(View.MUTED, View.TEXT, first.glow));
				}
				boolean waits = key.waits();
				canvas.round(place.x, place.y, place.w, place.h, 14.0F, waits ? View.WHITE : Ease.blend(View.BUTTON, View.BUTTON_OVER, place.glow));
				canvas.centered(SMALL_ON, this.text(), place.x + place.w / 2.0F, middle, waits ? View.INK : View.TEXT);
			}
		};
		option.spots.add(place);
		option.spots.add(first);
		return option;
	}

	/** Buttons side by side: the first one by {@link #button}, the others by {@link Buttons#and}. */
	public static final class Buttons extends Option {
		private final List<String> icons = new ArrayList<>();
		private final List<Supplier<String>> names = new ArrayList<>();
		/** What the last one clicked answered, and until when. */
		private String answer;
		private int answers = -1;
		private float until;

		private Buttons() {
		}

		/** One more; {@code action} may answer a few words, shown on the button for a moment. */
		public Buttons and(final String icon, final Supplier<String> name, final String tip, final Supplier<String> action) {
			int one = this.names.size();
			Spot place = new Spot(name.get(), () -> {
				this.answer = action.get();
				this.answers = this.answer == null ? -1 : one;
				this.until = View.clock() + 2.5F;
			});
			place.tip = tip;
			this.spots.add(place);
			this.icons.add(icon);
			this.names.add(name);
			return this;
		}

		private String said(final int i) {
			return i == this.answers && View.clock() < this.until ? this.answer : this.names.get(i).get();
		}

		@Override
		float lay(final Canvas canvas, final float labels) {
			float left = this.x;
			float top = this.y;
			for (int i = 0; i < this.spots.size(); i++) {
				float wide = 20.0F + 22.0F + 12.0F + canvas.width(BUTTON, this.said(i)) + 22.0F;
				if (left > this.x && left + wide > this.x + this.w) {
					left = this.x;
					top += 56.0F + GAP;
				}
				this.spots.get(i).at(left, top, Math.min(wide, this.w), 56.0F);
				left += wide + GAP;
			}
			return top + 56.0F - this.y;
		}

		@Override
		void paint(final Canvas canvas, final float time, final float passed) {
			for (int i = 0; i < this.spots.size(); i++) {
				Spot place = this.spots.get(i);
				canvas.round(place.x, place.y, place.w, place.h, 16.0F, Ease.blend(View.BUTTON, View.BUTTON_OVER, place.glow));
				canvas.icon(i == this.answers && time < this.until ? "check" : this.icons.get(i), place.x + 31.0F, place.y + 28.0F, 22.0F, 2.0F, View.TEXT);
				canvas.text(BUTTON, this.said(i), place.x + 54.0F, place.y + 28.0F, View.TEXT);
			}
		}
	}

	public static Buttons button(final String icon, final Supplier<String> name, final String tip, final Supplier<String> action) {
		return new Buttons().and(icon, name, tip, action);
	}

	/** A few words, on as many lines as they need. */
	public static Option note(final Supplier<String> text) {
		return new Option() {
			private String wrapped;
			private float room;
			private List<String> lines;

			@Override
			float lay(final Canvas canvas, final float labels) {
				String now = text.get();
				if (!now.equals(this.wrapped) || this.room != this.w) {
					this.wrapped = now;
					this.room = this.w;
					this.lines = canvas.wrap(NOTE, now, this.w - 8.0F);
				}
				return this.lines.size() * 27.0F + 4.0F;
			}

			@Override
			void paint(final Canvas canvas, final float time, final float passed) {
				for (int i = 0; i < this.lines.size(); i++) {
					canvas.text(NOTE, this.lines.get(i), this.x + 4.0F, this.y + 16.0F + i * 27.0F, View.MUTED);
				}
			}
		};
	}
}
