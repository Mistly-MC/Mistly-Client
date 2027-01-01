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

package online.mistylauncher.legacy.ui;

import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import online.mistylauncher.client.view.EditorView;
import online.mistylauncher.client.view.Look;
import online.mistylauncher.client.view.Option;
import online.mistylauncher.client.view.Page;
import online.mistylauncher.client.view.View;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.features.AutoGGServers;
import online.mistylauncher.legacy.features.Combat;
import online.mistylauncher.legacy.features.KillSounds;
import online.mistylauncher.legacy.features.Marks;
import online.mistylauncher.legacy.features.Visuals;
import online.mistylauncher.legacy.features.Zoom;
import online.mistylauncher.legacy.hud.HudModule;

/**
 * The settings behind the gears of the grid ({@link Tiles}). A page is made when it opens; as on the
 * tiles, what it shows is read again each time.
 */
final class Pages {
	private static final String[] CHANNELS = { "red", "green", "blue" };

	private Pages() {
	}

	private static Config config() {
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

	private static Option palette(final String key, final IntSupplier chosen, final IntConsumer change) {
		return colors(key, Palette.COLORS, Palette.NAMES, null, chosen, change);
	}

	/** {@code custom}: the colour one makes, after the others; null: there is none. */
	private static Option colors(final String key, final int[] colors, final String[] names, final IntSupplier custom, final IntSupplier chosen, final IntConsumer change) {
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

	/** The view asks for its texts at each frame: this one is made again once a second. */
	private static Supplier<String> live(final Supplier<String> text) {
		return new Supplier<String>() {
			private String now;
			private long madeAt;

			@Override
			public String get() {
				long time = Minecraft.getSystemTime();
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
			String tip = setting.tip(module);
			page.add(Option.toggle(setting.name(module), () -> module.setting(setting.key), on -> module.state().setOption(setting.key, on)).tip(tip));
		}
		for (HudModule.Choice choice : module.choices()) {
			String[] names = new String[choice.names.length];
			for (int i = 0; i < names.length; i++) {
				names[i] = choice.said(module, i);
			}
			page.add(Option.choice(choice.name(module), names, () -> module.state().value(choice.key, choice.byDefault),
				to -> module.state().setValue(choice.key, to)).tip(choice.tip(module)));
		}
		HudModule.Tint tint = module.tint();
		if (tint != null) {
			page.add(palette("misty.option.color", () -> module.state().value(tint.key, tint.byDefault), color -> module.state().setValue(tint.key, color)));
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
			Option.button("pin", said(text("misty.waypoints.list")), null, quiet(() -> Minecraft.getMinecraft().displayGuiScreen(new WaypointsScreen(screen)))),
			toggle("misty.option.waypointBeam", () -> config().waypointBeam, on -> config().waypointBeam = on),
			toggle("misty.option.waypointShrink", () -> config().waypointShrink, on -> config().waypointShrink = on),
			toggle("misty.option.waypointDeath", () -> config().waypointDeath, on -> config().waypointDeath = on),
			Option.note(live(() -> (Marks.keyName() == null ? text("misty.waypoints.noKey") : text("misty.waypoints.withKey", Marks.keyName()))
				+ (Marks.openKeyName() == null ? "" : " " + text("misty.waypoints.withOpenKey", Marks.openKeyName())))));
	}

	// ── PvP ──

	/** What one has in front of the eyes: the fire and the sword are on the picture, {@code but} has its own switch. */
	static Page held(final String but) {
		Page page = new Page().held(() -> config().lowFire, null, () -> config().shortSword);
		if (!but.equals("lowFire")) {
			page.add(toggle("misty.option.lowFire", () -> config().lowFire, on -> config().lowFire = on));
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
			}, () -> now[0] == KillSounds.Kind.UNKNOWN ? View.ALERT : now[0] == KillSounds.Kind.DEFAULT ? View.MUTED : View.OK).tip(text("misty.killSound.input.tip")),
			Option.button("play", said(text("misty.killSound.test")), null, quiet(() -> KillSounds.play(config().killSoundChoice)))
				.and("link", said(text("misty.killSound.wiki")), null, quiet(KillSounds::openWiki))
				.and("folder", said(text("misty.killSound.folder")), null, quiet(KillSounds::openFolder)),
			Option.note(said(text("misty.killSound.hint", "config/mistly-sounds"))));
	}

	static Page autoGG() {
		String[] says = new String[1];
		Consumer<String> say = message -> says[0] = text("misty.autoGG.says", String.join(", ", AutoGGServers.messages(message)));
		say.accept(config().autoGGMessage);
		return new Page(
			Option.text(text("misty.autoGG.label"), "gg", config().autoGGMessage, 512, typed -> {
				config().autoGGMessage = typed;
				say.accept(typed);
			}, null, null).tip(text("misty.autoGG.input.tip")),
			Option.note(() -> says[0]),
			Option.note(said(text("misty.autoGG.servers"))));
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

	static Page motionBlur() {
		return new Page(Option.slider(text("misty.option.motionBlurStrength"), Visuals.BLUR_MIN, Visuals.BLUR_MAX, 1.0, Visuals::blurStrength,
			to -> config().motionBlurStrength = (int)Math.round(to), to -> Math.round(to) * 10 + " %"));
	}

	static Page particles() {
		return new Page(Option.slider(text("misty.option.particleMultiplier"), Combat.PARTICLES_MIN, Combat.PARTICLES_MAX, Combat.PARTICLES_STEP, Combat::particlePercent,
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

	static Page oldAnimations() {
		return new Page(
			toggle("misty.option.oldBlockhit", () -> config().oldBlockhit, on -> config().oldBlockhit = on),
			toggle("misty.option.oldItems", () -> config().oldItems, on -> config().oldItems = on),
			toggle("misty.option.oldBow", () -> config().oldBow, on -> config().oldBow = on),
			toggle("misty.option.oldRod", () -> config().oldRod, on -> config().oldRod = on));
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
