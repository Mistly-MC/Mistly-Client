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

import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;
import online.mistylauncher.client.compat.Gui2D;
import online.mistylauncher.client.compat.Painter;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.features.AutoGG;
import online.mistylauncher.client.features.ClipAudio;
import online.mistylauncher.client.features.Clips;
import online.mistylauncher.client.features.Crosshair;
import online.mistylauncher.client.features.HitParticles;
import online.mistylauncher.client.features.KillSounds;
import online.mistylauncher.client.features.Marks;
import online.mistylauncher.client.features.MotionBlur;
import online.mistylauncher.client.features.Zoom;
import online.mistylauncher.client.hud.HudModule;
import online.mistylauncher.client.view.EditorView;
import online.mistylauncher.client.view.Look;
import online.mistylauncher.client.view.Option;
import online.mistylauncher.client.view.Page;
import online.mistylauncher.client.view.View;
import org.jspecify.annotations.Nullable;

/**
 * The settings behind the gears of the grid ({@link Tiles}). A page is made when it opens; as on the
 * tiles, what it shows is read again each time.
 */
final class Pages {
	private static final String[] CHANNELS = { "red", "green", "blue" };
	private static final int[] ZOOMS = { 1, 2, 4 };

	/** What is behind the crosshair, and how much it is magnified: kept from a time to the next. */
	private static int background;
	private static int zoomed;

	private Pages() {
	}

	private static MistyConfig config() {
		return Tiles.config();
	}

	private static String text(final String key, final Object... with) {
		return Tiles.text(key, with);
	}

	// ── the interface ──

	/** The size, the corners and the colour of the screens, and Mistly's keys; the switch of the page is the one of the animations. */
	static Page look(final GridScreen screen) {
		IntSupplier[] colors = new IntSupplier[Look.NAMES.length];
		String[] names = new String[colors.length];
		for (int i = 0; i < colors.length; i++) {
			int color = i;
			colors[i] = () -> Look.swatch(color);
			names[i] = text("misty.color." + Look.NAMES[i]);
		}
		Page page = new Page().tab(text("misty.look.interface"))
			.add(Option.choice(text("misty.look.menu"), new String[] { text("misty.look.menu.grid"), text("misty.look.menu.side") }, () -> config().sideMenu ? 1 : 0, to -> {
				if (config().sideMenu != (to == 1)) {
					config().sideMenu = to == 1;
					screen.turn();
				}
			}).tip(text("misty.look.menu.tip", Tiles.closeKey())))
			.add(Option.choice(text("misty.look.size"), new String[] { text("misty.look.size.small"), text("misty.look.size.normal"), text("misty.look.size.large") },
				() -> config().interfaceSize, to -> {
					config().interfaceSize = to;
					config().look();
				}))
			.add(Option.choice(text("misty.look.corners"), new String[] { text("misty.look.corners.round"), text("misty.look.corners.square") },
				() -> config().squareCorners ? 1 : 0, to -> {
					config().squareCorners = to == 1;
					config().look();
				}))
			.add(Option.colors(text("misty.look.color"), colors, names, () -> config().interfaceColor, to -> {
				config().interfaceColor = to;
				config().look();
			}));
		//? if >=1.20.5 {
		// seen through only over a game that is blurred
		page.add(Option.slider(text("misty.look.opacity"), 40.0, 100.0, 5.0, () -> config().panelOpacity, to -> {
			config().panelOpacity = (int)Math.round(to);
			config().look();
		}, to -> Math.round(to) + " %").tip(text("misty.look.opacity.tip")));
		//?}
		page.tab(text("misty.look.keys"));
		KeyBinds.fill(page);
		return page.closed(KeyBinds::stop);
	}

	// ── what several of them have ──

	/** {@code key}: its name; what it does is {@code key}.tip. */
	private static Option toggle(final String key, final BooleanSupplier on, final Consumer<Boolean> change) {
		return Option.toggle(text(key), on, change).tip(text(key + ".tip"));
	}

	private static Option number(final String key, final int min, final int max, final IntSupplier value, final IntConsumer change) {
		return Option.slider(text(key), min, max, 1.0, value::getAsInt, to -> change.accept((int)Math.round(to)), to -> Integer.toString((int)Math.round(to)));
	}

	/** An opacity, by five hundredths. */
	private static Option opacity(final String key, final DoubleSupplier value, final DoubleConsumer change) {
		return Option.slider(text(key), 0.0, 1.0, 0.05, value, change, to -> Math.round(to * 100.0) + " %").tip(text(key + ".tip"));
	}

	private static Option palette(final String key, final IntSupplier chosen, final IntConsumer change) {
		return colors(key, Palette.COLORS, Palette.NAMES, null, chosen, change);
	}

	/** {@code custom}: the colour one makes, after the others; null: there is none. */
	private static Option colors(final String key, final int[] colors, final String[] names, final @Nullable IntSupplier custom, final IntSupplier chosen, final IntConsumer change) {
		int count = colors.length + (custom == null ? 0 : 1);
		IntSupplier[] shown = new IntSupplier[count];
		String[] said = new String[count];
		for (int i = 0; i < colors.length; i++) {
			int color = colors[i];
			shown[i] = () -> color;
			said[i] = text("misty.color." + names[i]);
		}
		if (custom != null) {
			shown[count - 1] = custom;
			said[count - 1] = text("misty.color.custom");
		}
		return Option.colors(text(key), shown, said, chosen, change);
	}

	/** The red, the green and the blue of a colour one makes. */
	private static Option channel(final int i, final IntSupplier color, final IntConsumer change) {
		int shift = 16 - 8 * i;
		return number("misty.option." + CHANNELS[i], 0, 255, () -> color.getAsInt() >> shift & 0xFF, to -> change.accept(color.getAsInt() & ~(0xFF << shift) | to << shift));
	}

	private static Option choice(final String key, final String[] names, final IntSupplier chosen, final IntConsumer change) {
		return Option.choice(text(key), names, chosen, change);
	}

	/** The place of a value among those one can choose, the first one when it is none of them. */
	private static int index(final int[] values, final int value) {
		for (int i = 0; i < values.length; i++) {
			if (values[i] == value) {
				return i;
			}
		}
		return 0;
	}

	/** The view asks for its texts at each frame: this one is made again once a second. */
	private static Supplier<String> live(final Supplier<String> text) {
		return new Supplier<>() {
			private String now;
			private long madeAt;

			@Override
			public String get() {
				long time = Util.getMillis();
				if (this.now == null || time - this.madeAt > 1000L) {
					this.madeAt = time;
					this.now = text.get();
				}
				return this.now;
			}
		};
	}

	private static Supplier<String> said(final String text) {
		return () -> text;
	}

	/** For a button that has nothing to say after it did its work. */
	private static Supplier<String> quiet(final Runnable action) {
		return () -> {
			action.run();
			return null;
		};
	}

	// ── the HUD ──

	/** {@code size}: with how big it is, which the editor also changes. */
	static Page module(final HudModule module, final boolean size) {
		Page page = new Page();
		for (HudModule.Setting setting : module.settings()) {
			String tip = setting.tip(module).getString();
			page.add(Option.toggle(setting.name(module).getString(), () -> module.setting(setting.key()), on -> module.state().setOption(setting.key(), on)).tip(tip));
		}
		for (HudModule.Choice choice : module.choices()) {
			String[] names = new String[choice.names().size()];
			for (int i = 0; i < names.length; i++) {
				names[i] = choice.said(module, i).getString();
			}
			page.add(Option.choice(choice.name(module).getString(), names, () -> module.state().value(choice.key(), choice.byDefault()),
				to -> module.state().setValue(choice.key(), to)).tip(choice.tip(module).getString()));
		}
		HudModule.Tint tint = module.tint();
		if (tint != null) {
			page.add(palette("misty.option.color", () -> module.state().value(tint.key(), tint.byDefault()), color -> module.state().setValue(tint.key(), color)));
		}
		if (size) {
			page.add(Option.slider(text("misty.look.size"), EditorView.SMALLEST * 100.0, EditorView.BIGGEST * 100.0, 5.0, () -> module.state().scale * 100.0,
				to -> module.state().scale = (float)(to / 100.0), to -> Math.round(to) + " %"));
		}
		return page;
	}

	/** The waypoints: their list, and what is shown with them. */
	static Page waypoints(final GridScreen screen) {
		return new Page(
			Option.button("pin", said(text("misty.waypoints.list")), null, quiet(() -> Versions.setScreen(new WaypointsScreen(screen)))),
			toggle("misty.option.waypointBeam", () -> config().waypointBeam, on -> config().waypointBeam = on),
			toggle("misty.option.waypointShrink", () -> config().waypointShrink, on -> config().waypointShrink = on),
			toggle("misty.option.waypointDeath", () -> config().waypointDeath, on -> config().waypointDeath = on),
			Option.note(live(() -> (Marks.keyName() == null ? text("misty.waypoints.noKey") : text("misty.waypoints.withKey", Marks.keyName()))
				+ (Marks.openKeyName() == null ? "" : " " + text("misty.waypoints.withOpenKey", Marks.openKeyName())))));
	}

	// ── PvP ──

	/** What one has in front of the eyes: the fire, the shield and the sword are on the picture, {@code but} has its own switch. */
	static Page held(final String but) {
		Page page = new Page().held(() -> config().lowFire, () -> config().lowShield, () -> config().shortSword);
		if (!but.equals("lowFire")) {
			page.add(toggle("misty.option.lowFire", () -> config().lowFire, on -> config().lowFire = on));
		}
		if (!but.equals("lowShield")) {
			page.add(toggle("misty.option.lowShield", () -> config().lowShield, on -> config().lowShield = on));
		}
		if (!but.equals("shortSword")) {
			page.add(toggle("misty.option.shortSword", () -> config().shortSword, on -> config().shortSword = on));
		}
		return page;
	}

	static Page hitboxes() {
		return new Page(palette("misty.option.color", () -> config().hitboxColor, color -> config().hitboxColor = color));
	}

	static Page killSound() {
		Supplier<KillSounds.Kind> kind = () -> KillSounds.kind(config().killSoundChoice);
		KillSounds.Kind[] now = { kind.get() };
		// looked at again after a letter, and from time to time: a file may be put in the folder meanwhile
		Supplier<String> state = live(() -> {
			now[0] = kind.get();
			return now[0].name();
		});
		String[] says = new String[KillSounds.Kind.values().length];
		for (KillSounds.Kind one : KillSounds.Kind.values()) {
			says[one.ordinal()] = text("misty.killSound." + one.name().toLowerCase(Locale.ROOT));
		}
		return new Page(
			toggle("misty.option.killSoundPlayers", () -> config().killSoundPlayers, on -> config().killSoundPlayers = on),
			toggle("misty.option.killSoundMobs", () -> config().killSoundMobs, on -> config().killSoundMobs = on),
			Option.text(text("misty.killSound.label"), "entity.zombie.death", config().killSoundChoice, 128, typed -> {
				config().killSoundChoice = typed.trim();
				now[0] = kind.get();
			}, () -> {
				state.get();
				return says[now[0].ordinal()];
			}, () -> switch (now[0]) {
				case SOUND, FILE -> View.OK;
				case UNKNOWN -> View.ALERT;
				default -> View.MUTED;
			}).tip(text("misty.killSound.input.tip")),
			Option.button("play", said(text("misty.killSound.test")), null, quiet(() -> KillSounds.play(config().killSoundChoice)))
				.and("link", said(text("misty.killSound.wiki")), null, quiet(KillSounds::openWiki))
				.and("folder", said(text("misty.killSound.folder")), null, quiet(KillSounds::openFolder)),
			Option.note(said(text("misty.killSound.hint", "config/mistly-sounds"))));
	}

	static Page autoGG() {
		String[] says = new String[1];
		Consumer<String> say = message -> says[0] = text("misty.autoGG.says", String.join(", ", AutoGG.messages(message)));
		say.accept(config().autoGGMessage);
		return new Page(
			Option.text(text("misty.autoGG.label"), "gg", config().autoGGMessage, 512, typed -> {
				config().autoGGMessage = typed;
				say.accept(typed);
			}, null, null).tip(text("misty.autoGG.input.tip")),
			Option.note(() -> says[0]),
			Option.note(said(text("misty.autoGG.servers"))));
	}

	// ── the crosshair, as in Valorant ──

	static Page crosshair() {
		Page page = new Page().scene(() -> background, Pages::crosshair);
		page.tab(text("misty.crosshair.tab.general"));
		page.add(toggle("misty.crosshair.invert", () -> style().invert, on -> style().invert = on));
		String auto = text("misty.crosshair.scale.auto");
		page.add(Option.slider(text("misty.crosshair.scale"), 0.0, 4.0, 1.0, () -> style().scale, to -> style().scale = (int)Math.round(to), to -> to < 0.5 ? auto : "×" + Math.round(to))
			.tip(text("misty.crosshair.scale.tip")));
		// the colour does nothing while the colours behind it are inverted
		BooleanSupplier coloured = () -> !style().invert;
		page.add(colors("misty.option.color", Crosshair.COLORS, Crosshair.COLOR_NAMES, () -> style().custom, () -> style().color, color -> style().color = color)
			.tip(text("misty.crosshair.color.tip")).when(coloured));
		for (int i = 0; i < CHANNELS.length; i++) {
			page.add(channel(i, () -> style().custom, color -> {
				style().custom = color;
				style().color = Crosshair.CUSTOM;
			}).when(coloured));
		}
		BooleanSupplier outlined = () -> style().outlines;
		page.add(toggle("misty.crosshair.outlines", outlined, on -> style().outlines = on));
		page.add(size("misty.crosshair.outlineThickness", 1, 6, () -> style().outlineThickness, to -> style().outlineThickness = to).when(outlined));
		page.add(opacity("misty.crosshair.outlineOpacity", () -> style().outlineOpacity, to -> style().outlineOpacity = (float)to).when(outlined));
		page.tab(text("misty.crosshair.tab.inner"));
		lines(page, () -> style().inner, 20);
		page.tab(text("misty.crosshair.tab.outer"));
		lines(page, () -> style().outer, 40);
		page.tab(text("misty.crosshair.tab.dot"));
		BooleanSupplier dotted = () -> style().dot;
		page.add(toggle("misty.crosshair.dot", dotted, on -> style().dot = on));
		page.add(opacity("misty.crosshair.dotOpacity", () -> style().dotOpacity, to -> style().dotOpacity = (float)to).when(dotted));
		page.add(size("misty.crosshair.dotThickness", 1, 6, () -> style().dotThickness, to -> style().dotThickness = to).when(dotted));

		KeyboardHandler keyboard = Minecraft.getInstance().keyboardHandler;
		page.under(Option.button("copy", said(text("misty.crosshair.copy")), null, () -> {
			keyboard.setClipboard(style().code());
			return text("misty.crosshair.copied");
		}).and("import", said(text("misty.crosshair.paste")), text("misty.crosshair.paste.tip"), () -> {
			Crosshair.Style imported = Crosshair.Style.parse(keyboard.getClipboard());
			if (imported == null) {
				return text("misty.crosshair.invalid");
			}
			config().crosshairStyle = imported;
			return text("misty.crosshair.imported");
		}).and("reset", said(text("misty.crosshair.reset")), null, quiet(() -> config().crosshairStyle = Crosshair.Style.mistly())));
		page.under(choice("misty.crosshair.background", new String[] { text("misty.crosshair.background.scene"), text("misty.crosshair.background.dark"), text("misty.crosshair.background.light") },
			() -> background, to -> background = to));
		page.under(choice("misty.crosshair.zoom", new String[] { "×1", "×2", "×4" }, () -> zoomed, to -> zoomed = to));
		return page;
	}

	private static Crosshair.Style style() {
		return Crosshair.style();
	}

	private static Option size(final String key, final int min, final int max, final IntSupplier value, final IntConsumer change) {
		return number(key, min, max, value, change).tip(text(key + ".tip"));
	}

	private static void lines(final Page page, final Supplier<Crosshair.Lines> lines, final int farthest) {
		BooleanSupplier shown = () -> lines.get().show;
		page.add(toggle("misty.crosshair.lines", shown, on -> lines.get().show = on));
		page.add(opacity("misty.crosshair.opacity", () -> lines.get().opacity, to -> lines.get().opacity = (float)to).when(shown));
		page.add(size("misty.crosshair.length", 0, 20, () -> lines.get().length, to -> {
			lines.get().length = to;
			if (!lines.get().separate) {
				lines.get().verticalLength = to;
			}
		}).when(shown));
		page.add(size("misty.crosshair.thickness", 0, 10, () -> lines.get().thickness, to -> lines.get().thickness = to).when(shown));
		page.add(size("misty.crosshair.offset", 0, farthest, () -> lines.get().offset, to -> lines.get().offset = to).when(shown));
		page.add(toggle("misty.crosshair.movementError", () -> lines.get().movementError, on -> lines.get().movementError = on).when(shown));
		page.add(toggle("misty.crosshair.firingError", () -> lines.get().firingError, on -> lines.get().firingError = on).when(shown));
	}

	/** The crosshair at its size in game, or magnified, in the middle of the big picture. */
	private static void crosshair(final float left, final float top, final float right, final float bottom) {
		GuiGraphicsExtractor graphics = Painter.graphics();
		int scale = (int)Minecraft.getInstance().getWindow().getGuiScale();
		// the lines that spread do it every two seconds, as when one attacks
		float seconds = Util.getMillis() % 2000L / 1000.0F;
		float firing = seconds < 0.15F ? seconds / 0.15F : Math.max(0.0F, 1.0F - (seconds - 0.15F) / 0.6F);
		graphics.enableScissor(Math.round(left / scale), Math.round(top / scale), Math.round(right / scale), Math.round(bottom / scale));
		Gui2D.push(graphics);
		Gui2D.scale(graphics, 1.0F / scale, 1.0F / scale);
		int pixel = Crosshair.pixel(style(), Minecraft.getInstance().getWindow().getHeight(), scale) * ZOOMS[zoomed];
		Crosshair.draw(graphics, style(), Math.round((left + right) / 2.0F), Math.round((top + bottom) / 2.0F), pixel, 0.0F, firing);
		Gui2D.pop(graphics);
		graphics.disableScissor();
	}

	// ── what one sees ──

	static Page zoom() {
		return new Page(
			toggle("misty.option.zoomSmooth", () -> config().zoomSmooth, on -> config().zoomSmooth = on),
			toggle("misty.option.zoomScroll", () -> config().zoomScroll, on -> config().zoomScroll = on),
			toggle("misty.option.zoomReset", () -> config().zoomReset, on -> config().zoomReset = on),
			Option.slider(text("misty.option.zoomLevel"), Zoom.MIN, Zoom.MAX, 0.1, () -> config().zoomLevel, to -> config().zoomLevel = Math.round(to * 10.0) / 10.0F,
				to -> String.format(Locale.ROOT, "×%.1f", to)));
	}

	static Page clips() {
		int[] applied = clipSettings();
		String window = text("misty.clips.quality.window");
		String[] qualities = new String[Clips.QUALITIES.length];
		for (int i = 0; i < qualities.length; i++) {
			qualities[i] = Clips.QUALITIES[i] == 0 ? window : Clips.QUALITIES[i] + "p";
		}
		String[] rates = new String[Clips.FRAME_RATES.length];
		for (int i = 0; i < rates.length; i++) {
			rates[i] = Integer.toString(Clips.FRAME_RATES[i]);
		}
		ClipAudio.Mode[] modes = { ClipAudio.Mode.OFF, ClipAudio.Mode.GAME, ClipAudio.Mode.ALL };
		String[] sounds = new String[modes.length];
		for (int i = 0; i < modes.length; i++) {
			sounds[i] = text("misty.clips.sound." + modes[i].name().toLowerCase(Locale.ROOT));
		}
		KeyMapping key = Clips.key();
		return new Page(
			Option.slider(text("misty.clips.seconds"), Clips.MIN_SECONDS, Clips.MAX_SECONDS, Clips.STEP_SECONDS, () -> Clips.seconds(config()),
				to -> config().clipSeconds = (int)Math.round(to), to -> Math.round(to) + " s"),
			choice("misty.clips.quality", qualities, () -> index(Clips.QUALITIES, Clips.quality(config())), to -> config().clipQuality = Clips.QUALITIES[to]),
			choice("misty.clips.fps", rates, () -> index(Clips.FRAME_RATES, Clips.fps(config())), to -> config().clipFps = Clips.FRAME_RATES[to]),
			choice("misty.clips.sound", sounds, () -> switch (ClipAudio.Mode.of(config().clipAudio)) {
				case OFF -> 0;
				case GAME -> 1;
				case ALL -> 2;
			}, to -> config().clipAudio = modes[to].name().toLowerCase(Locale.ROOT)),
			Option.button("folder", said(text("misty.clips.folder")), null, quiet(Clips::openFolder)),
			Option.note(said(text("misty.clips.key", key != null ? Versions.keyName(key) : "F8"))),
			Option.note(live(() -> Clips.status().getString())))
			.closed(() -> {
				// the recording starts again with what was changed
				int[] now = clipSettings();
				if (!java.util.Arrays.equals(applied, now)) {
					System.arraycopy(now, 0, applied, 0, now.length);
					Clips.restart();
				}
			});
	}

	private static int[] clipSettings() {
		MistyConfig config = config();
		return new int[] { Clips.seconds(config), Clips.quality(config), Clips.fps(config), ClipAudio.Mode.of(config.clipAudio).ordinal() };
	}

	static Page motionBlur() {
		return new Page(Option.slider(text("misty.option.motionBlurStrength"), MotionBlur.MIN, MotionBlur.MAX, 1.0, () -> MotionBlur.strength(config()),
			to -> config().motionBlurStrength = (int)Math.round(to), to -> Math.round(to) * 10 + " %"));
	}

	static Page particles() {
		return new Page(Option.slider(text("misty.option.particleMultiplier"), HitParticles.MIN, HitParticles.MAX, HitParticles.STEP, () -> HitParticles.percent(config()),
			to -> config().particleMultiplier = (int)Math.round(to), to -> Math.round(to) + " %"));
	}

	/** From nothing to all of it, 5 % at a time. */
	private static Option percent(final String key, final IntSupplier value, final IntConsumer change) {
		return Option.slider(text(key), 0, 100, 5.0, value::getAsInt, to -> change.accept((int)Math.round(to)), to -> Math.round(to) + " %");
	}

	static Page hitColor() {
		int custom = Palette.COLORS.length;
		Page page = new Page(
			percent("misty.option.hitColorStrength", () -> config().hitColorStrength, to -> config().hitColorStrength = to),
			colors("misty.option.color", Palette.COLORS, Palette.NAMES, () -> config().hitColorCustom, () -> config().hitColorPick, color -> config().hitColorPick = color));
		for (int i = 0; i < CHANNELS.length; i++) {
			page.add(channel(i, () -> config().hitColorCustom, color -> {
				config().hitColorCustom = color;
				config().hitColorPick = custom;
			}));
		}
		return page;
	}

	static Page damageShake() {
		return new Page(percent("misty.option.damageShakeStrength", () -> config().damageShakeStrength, to -> config().damageShakeStrength = to));
	}

	static Page glint() {
		int custom = Palette.COLORS.length;
		Page page = new Page(colors("misty.option.color", Palette.COLORS, Palette.NAMES, () -> config().glintCustom, () -> config().glintColor, color -> config().glintColor = color));
		for (int i = 0; i < CHANNELS.length; i++) {
			page.add(channel(i, () -> config().glintCustom, color -> {
				config().glintCustom = color;
				config().glintColor = custom;
			}));
		}
		return page;
	}

	static Page chunks() {
		return new Page(
			palette("misty.option.chunkBorderColor", () -> config().chunkBorderColor, color -> config().chunkBorderColor = color),
			palette("misty.option.chunkGridColor", () -> config().chunkGridColor, color -> config().chunkGridColor = color));
	}

	// ── the network ──

	static Page network() {
		return new Page(
			toggle("misty.option.friendOnline", () -> config().friendOnline, on -> config().friendOnline = on),
			toggle("misty.option.friendMessages", () -> config().friendMessages, on -> config().friendMessages = on));
	}

	static Page nearby() {
		return new Page(toggle("misty.option.appearNearby", () -> config().appearNearby, on -> config().appearNearby = on));
	}
}
