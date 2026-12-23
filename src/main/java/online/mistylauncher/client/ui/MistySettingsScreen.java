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

import online.mistylauncher.client.compat.Gui2D;
import online.mistylauncher.client.compat.Versions;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.config.Presets;
import online.mistylauncher.client.cosmetics.Cosmetics;
import online.mistylauncher.client.features.ChunkViewer;
import online.mistylauncher.client.features.Hitboxes;
import online.mistylauncher.client.features.HitParticles;
import online.mistylauncher.client.features.MotionBlur;
import online.mistylauncher.client.features.Zoom;
import online.mistylauncher.client.hud.HudEditorScreen;
import online.mistylauncher.client.hud.HudManager;
import online.mistylauncher.client.hud.HudModule;
import online.mistylauncher.client.hud.modules.KillsModule;
import online.mistylauncher.client.menu.MistyBackground;
import org.jspecify.annotations.Nullable;

/**
 * Settings of Misty Client: the categories on the left, and for the chosen one an animated
 * preview that loops (what the setting does, shown rather than told) and its settings.
 */
public final class MistySettingsScreen extends MistyScreen {
	private static final int HEADER = 22;
	private static final int CATEGORY_ROW = 22;
	private static final int ROW = 20;
	private static final int GAP = 4;
	private static final int PAD = 10;
	/**
	 * The switches of the HUD category before its modules: HUD, hitboxes, motion blur, particles,
	 * the glint, the leaderboard, Network Bars, the chunk viewer, the dropped items, the shulker
	 * preview and the TNT countdown.
	 */
	private static final int HUD_SWITCHES = 12;
	/** The HUD category's grid: 2 columns, so the names fit; what does not fit scrolls. */
	private static final int HUD_COLUMNS = 3;
	/** The HUD preview above its grid: up to this high, a third of the room at most. */
	private static final int HUD_PREVIEW = 80;

	private enum Category {
		GENERAL("misty.settings.general", "options"),
		HUD("misty.settings.hud", "hud"),
		ZOOM("misty.settings.zoom", "zoom"),
		FULLBRIGHT("misty.settings.fullbright", "fullbright"),
		PVP("misty.settings.pvp", "pvp"),
		SERVER("misty.settings.server", "multiplayer"),
		COSMETICS("misty.settings.cosmetics", "network"),
		PRESETS("misty.settings.presets", "presets"),
		ACHIEVEMENTS("misty.settings.achievements", "achievements");

		final String key;
		final Identifier icon;

		Category(final String key, final String icon) {
			this.key = key;
			this.icon = MistyClient.id("textures/gui/icons/" + icon + ".png");
		}
	}

	/** Kept when the window is resized or the screen comes back. */
	private static Category category = debugCategory();

	/** Development: -Dmisty.debug.category=ZOOM opens the settings on that category. */
	private static Category debugCategory() {
		try {
			return Category.valueOf(System.getProperty("misty.debug.category", "GENERAL"));
		} catch (IllegalArgumentException e) {
			return Category.GENERAL;
		}
	}

	/** Where the preview of the chosen category is drawn. */
	private int previewX;
	private int previewY;
	private int previewW;
	private int previewH;
	/** Presets category: where its lines are (x, first y, width), for their names drawn under the buttons. */
	private int presetsX;
	private int presetsY;
	private int presetsW;
	private int presetsButtonW;
	/** HUD category: its grid scrolls when its rows do not all fit (kept while the screen comes back). */
	private static int hudScroll;
	private int hudMaxScroll;
	private int hudGridY;
	private int hudGridH;
	/** Achievements category: the advancements got in every version. */
	private final AchievementsPanel achievements = new AchievementsPanel();

	public MistySettingsScreen(final @Nullable Screen parent) {
		super(Component.translatable("misty.settings.title"), parent);
	}

	@Override
	protected float veil() {
		return 0.55F;
	}

	// ── the frame ──

	private int frameW() {
		return Math.min(this.width - 20, 600);
	}

	private int frameH() {
		return Math.min(this.height - 20, 340);
	}

	private int frameX() {
		return (this.width - this.frameW()) / 2;
	}

	private int frameY() {
		return (this.height - this.frameH()) / 2;
	}

	private int leftW() {
		return Math.max(96, Math.min(124, this.frameW() / 4));
	}

	private int rightX() {
		return this.frameX() + this.leftW();
	}

	private int rightW() {
		return this.frameW() - this.leftW();
	}

	@Override
	protected void init() {
		MistyConfig config = MistyClient.config();
		int fy = this.frameY();
		int fh = this.frameH();

		Category[] all = Category.values();
		// the categories share the column's height on small screens
		int categoryRow = Math.min(CATEGORY_ROW, (fh - HEADER - 8) / all.length);
		for (int i = 0; i < all.length; i++) {
			this.addRenderableWidget(new CategoryRow(this.frameX() + 1, fy + HEADER + 4 + i * categoryRow, this.leftW() - 2, categoryRow, all[i]));
		}

		int x = this.rightX() + PAD;
		int inner = this.rightW() - 2 * PAD;
		int footerY = fy + fh - PAD - 18;
		// HUD: the switches (HUD, hitboxes, the effects…) then the modules, in one grid of 3
		// columns under its preview
		List<HudModule> hudModules = HudManager.modules().stream().filter(HudModule::inHudCategory).toList();
		int hudItems = HUD_SWITCHES + hudModules.size();
		int space = footerY - 8 - (fy + HEADER + 26);
		int hudColumns = HUD_COLUMNS;
		int rows = switch (category) {
			case GENERAL -> 4;
			case HUD -> (hudItems + hudColumns - 1) / hudColumns;
			case ZOOM -> 4;
			case FULLBRIGHT -> 1;
			case PVP -> 4;
			case SERVER -> 1;
			case PRESETS -> Presets.COUNT;
			case COSMETICS -> 3;
			case ACHIEVEMENTS -> 0;
		};
		int hudRow = ROW;
		int hudGap = GAP;
		// the preview keeps its place above the grid; the rows that do not fit under it scroll
		// with the mouse wheel
		int hudPreview = Math.min(HUD_PREVIEW, space / 3);
		int hudRoom = hudPreview < 30 ? space : space - hudPreview - 8;
		int hudStep = hudRow + hudGap;
		int hudVisible = Math.max(1, (hudRoom + hudGap) / hudStep);
		this.hudMaxScroll = category == Category.HUD ? Math.max(0, rows - hudVisible) : 0;
		hudScroll = Mth.clamp(hudScroll, 0, this.hudMaxScroll);
		int optionsH = category == Category.HUD ? Math.min(rows, hudVisible) * hudStep : rows * (ROW + GAP);
		// the preview takes what the settings leave (30 to 130 high; none when even 30 is too much)
		this.previewX = x;
		this.previewY = fy + HEADER + 26;
		this.previewW = inner;
		int left = space - optionsH - 8;
		// the achievements take the whole room: no preview
		this.previewH = left < 30 || category == Category.ACHIEVEMENTS ? 0 : Math.min(left, 130);
		int y = this.previewH == 0 ? this.previewY : this.previewY + this.previewH + 8;

		switch (category) {
			case GENERAL -> {
				int half = (inner - GAP) / 2;
				this.option(x, y, half, "customMenu", () -> config.customMenu, value -> config.customMenu = value);
				// clips, like Medal: their length, quality and frames a second behind the gear
				this.option(x + half + GAP, y, inner - half - GAP, "clips", () -> config.clips, value -> {
					config.clips = value;
					online.mistylauncher.client.features.Clips.changed();
				}).gear(() -> Versions.setScreen(new ClipSettingsScreen(this)));
				this.option(x, y + ROW + GAP, half, "serverColumns", () -> config.serverColumns, value -> config.serverColumns = value);
				this.option(x + half + GAP, y + ROW + GAP, inner - half - GAP, "offlineSkins", () -> config.offlineSkins, value -> config.offlineSkins = value);
				this.option(x, y + 2 * (ROW + GAP), half, "shareServer", () -> config.shareServer, value -> config.shareServer = value);
				this.option(x + half + GAP, y + 2 * (ROW + GAP), inner - half - GAP, "nearbyList", () -> config.nearbyList, value -> config.nearbyList = value);
				this.option(x, y + 3 * (ROW + GAP), half, "appearNearby", () -> config.appearNearby, value -> config.appearNearby = value);
			}
			case HUD -> {
				int column = (inner - (hudColumns - 1) * GAP) / hudColumns;
				int[] at = new int[1];
				int firstWidget = this.children().size();
				// the place of the next switch of the grid: x, y, width (rows scrolled away sit outside)
				java.util.function.Supplier<int[]> next = () -> {
					int i = at[0]++;
					return new int[] { x + i % hudColumns * (column + GAP), y + (i / hudColumns - hudScroll) * hudStep, column, hudRow };
				};
				int[] p = next.get();
				this.option(p[0], p[1], p[2], p[3], "hud", () -> config.hud, value -> config.hud = value);
				// the game's own hitboxes (F3 + B), always on
				p = next.get();
				this.option(p[0], p[1], p[2], p[3], "hitboxes", Hitboxes::shown, Hitboxes::show)
					.gear(() -> Versions.setScreen(new EffectSettingsScreen(Component.translatable("misty.option.hitboxes"), (sx, sy, sw, sh) -> new Palette.Slider(sx, sy, sw, sh, "misty.option.hitboxColor", () -> config.hitboxColor, value -> config.hitboxColor = value), this)));
				// the effects: motion blur and particles have a gear (their slider), like the modules
				p = next.get();
				this.option(p[0], p[1], p[2], p[3], "motionBlur", () -> config.motionBlur, value -> {
					config.motionBlur = value;
					MotionBlur.retry();
				}).gear(() -> Versions.setScreen(new EffectSettingsScreen(Component.translatable("misty.option.motionBlur"), MotionBlurSlider::new, this)));
				p = next.get();
				this.option(p[0], p[1], p[2], p[3], "particles", () -> config.particles, value -> config.particles = value)
					.gear(() -> Versions.setScreen(new EffectSettingsScreen(Component.translatable("misty.option.particles"), ParticleSlider::new, this)));
				// the enchantment glint's colour: a palette colour or a custom one behind the gear
				p = next.get();
				this.option(p[0], p[1], p[2], p[3], "glintColor", () -> config.glint, value -> config.glint = value)
					.gear(() -> Versions.setScreen(new EffectSettingsScreen(Component.translatable("misty.option.glintColor"), GlintSliders.all(), this)));
				p = next.get();
				this.option(p[0], p[1], p[2], p[3], "hideScoreboard", () -> config.hideScoreboard, value -> config.hideScoreboard = value);
				p = next.get();
				this.option(p[0], p[1], p[2], p[3], "networkBars", () -> config.networkBars, value -> config.networkBars = value);
				// the world: the chunk viewer (its two colours behind the gear), the dropped items
				p = next.get();
				MistyToggle chunks = this.option(p[0], p[1], p[2], p[3], "chunkViewer", ChunkViewer::shown, ChunkViewer::show);
				// (the colours only where the game draws the borders with gizmos)
				if (ChunkViewer.colors()) {
					chunks.gear(() -> Versions.setScreen(new EffectSettingsScreen(Component.translatable("misty.option.chunkViewer"), List.of(
						(sx, sy, sw, sh) -> new Palette.Slider(sx, sy, sw, sh, "misty.option.chunkBorderColor", () -> config.chunkBorderColor, value -> config.chunkBorderColor = value),
						(sx, sy, sw, sh) -> new Palette.Slider(sx, sy, sw, sh, "misty.option.chunkGridColor", () -> config.chunkGridColor, value -> config.chunkGridColor = value)), this)));
				}
				// one or the other: turning one on turns the other off
				p = next.get();
				this.option(p[0], p[1], p[2], p[3], "itemPhysics", () -> config.itemPhysics, value -> {
					config.itemPhysics = value;
					if (value) {
						config.items2D = false;
					}
				});
				p = next.get();
				this.option(p[0], p[1], p[2], p[3], "items2D", () -> config.items2D, value -> {
					config.items2D = value;
					if (value) {
						config.itemPhysics = false;
					}
				});
				// what the game shows over things: the inside of a shulker box, the time a TNT has left
				p = next.get();
				this.option(p[0], p[1], p[2], p[3], "shulkerPreview", () -> config.shulkerPreview, value -> config.shulkerPreview = value);
				p = next.get();
				this.option(p[0], p[1], p[2], p[3], "tntCountdown", () -> config.tntCountdown, value -> config.tntCountdown = value);
				for (HudModule module : hudModules) {
					MistyConfig.Module state = module.state();
					p = next.get();
					MistyToggle toggle = new MistyToggle(p[0], p[1], p[2], p[3], module.name(), () -> state.enabled, value -> state.enabled = value);
					// a module with its own settings: the gear before the switch opens them
					if (module.hasGear()) {
						toggle.gear(() -> Versions.setScreen(new ModuleSettingsScreen(module, this)));
					}
					this.addRenderableWidget(toggle);
				}
				// the rows scrolled away are hidden (and cannot be clicked)
				this.hudGridY = y;
				this.hudGridH = Math.min(rows, hudVisible) * hudStep - hudGap;
				for (int i = firstWidget; i < this.children().size(); i++) {
					if (this.children().get(i) instanceof AbstractWidget widget && (widget.getY() < y || widget.getY() >= y + hudVisible * hudStep)) {
						widget.visible = false;
						widget.active = false;
					}
				}
			}
			case ZOOM -> {
				int half = (inner - GAP) / 2;
				this.option(x, y, half, "zoom", () -> config.zoom, value -> config.zoom = value);
				this.option(x + half + GAP, y, half, "zoomReset", () -> config.zoomReset, value -> config.zoomReset = value);
				this.option(x, y + ROW + GAP, half, "zoomSmooth", () -> config.zoomSmooth, value -> config.zoomSmooth = value);
				this.option(x + half + GAP, y + ROW + GAP, half, "zoomScroll", () -> config.zoomScroll, value -> config.zoomScroll = value);
				this.addRenderableWidget(new ZoomSlider(x, y + 2 * (ROW + GAP), inner, ROW));
			}
			case FULLBRIGHT -> this.option(x, y, inner, "fullbright", () -> config.fullbright, value -> config.fullbright = value);
			case PVP -> {
				int half = (inner - GAP) / 2;
				this.option(x, y, half, "lowFire", () -> config.lowFire, value -> config.lowFire = value);
				this.option(x + half + GAP, y, inner - half - GAP, "lowShield", () -> config.lowShield, value -> config.lowShield = value);
				this.option(x, y + ROW + GAP, half, "shortSword", () -> config.shortSword, value -> config.shortSword = value);
				// behind its gear: the ting for players (on at first) and for mobs, and its sound
				this.option(x + half + GAP, y + ROW + GAP, inner - half - GAP, "killSound", () -> config.killSound, value -> config.killSound = value)
					.gear(() -> Versions.setScreen(new KillSoundScreen(this)));
				this.option(x, y + 2 * (ROW + GAP), half, "crystalOptimizer", () -> config.crystalOptimizer, value -> config.crystalOptimizer = value);
				// behind its gear: the message said
				this.option(x + half + GAP, y + 2 * (ROW + GAP), inner - half - GAP, "autoGG", () -> config.autoGG, value -> config.autoGG = value)
					.gear(() -> Versions.setScreen(new AutoGGScreen(this)));
				// behind its gear: the crosshair's editor, like Valorant's
				this.option(x, y + 3 * (ROW + GAP), inner, "crosshair", () -> config.crosshair, value -> config.crosshair = value)
					.gear(() -> Versions.setScreen(new CrosshairScreen(this)));
			}
			// one line per server: its options open on a click
			case SERVER -> {
				HudModule kills = HudManager.modules().stream().filter(module -> module instanceof KillsModule).findFirst().orElseThrow();
				this.addRenderableWidget(new MistyButton(x, y, inner, ROW, Component.literal("CubeCraft"),
				() -> Versions.setScreen(new ServerSettingsScreen(Component.literal("CubeCraft"),
					List.of(
						new ServerSettingsScreen.Option("autoGG", () -> config.autoGG, value -> config.autoGG = value),
						new ServerSettingsScreen.Option("luckyKills", () -> kills.state().enabled, value -> kills.state().enabled = value)), this))));
			}
			// five slots, each with its name and date, "Load" and "Save"
			case PRESETS -> {
				this.presetsX = x;
				this.presetsY = y;
				this.presetsW = inner;
				int buttonW = Math.min(80, (inner - 2 * GAP) / 4);
				this.presetsButtonW = buttonW;
				for (int slot = 1; slot <= Presets.COUNT; slot++) {
					int n = slot;
					int rowY = y + (slot - 1) * (ROW + GAP);
					MistyButton load = new MistyButton(x + inner - 2 * buttonW - GAP - 2, rowY + 2, buttonW, ROW - 4, Component.translatable("misty.preset.load"), () -> {
						if (Presets.load(n)) {
							this.rebuildWidgets();
						}
					});
					load.active = Presets.savedAt(n) != null;
					this.addRenderableWidget(load);
					this.addRenderableWidget(new MistyButton(x + inner - buttonW - 2, rowY + 2, buttonW, ROW - 4, Component.translatable("misty.preset.save"), () -> {
						Presets.save(n);
						this.rebuildWidgets();
					}).primary());
				}
			}
			case ACHIEVEMENTS -> this.achievements.init(x, this.previewY, inner, footerY - 8 - this.previewY, () -> this.rebuildWidgets())
				.forEach(this::addRenderableWidget);
			case COSMETICS -> {
				int half = (inner - GAP) / 2;
				this.option(x, y, half, "cosmetics", () -> config.cosmetics, value -> config.cosmetics = value);
				// behind its gear: the notifications about your Mistly friends
				this.option(x + half + GAP, y, half, "network", () -> config.network, value -> config.network = value)
					.gear(() -> Versions.setScreen(new ServerSettingsScreen(Component.translatable("misty.option.network"), List.of(
						new ServerSettingsScreen.Option("friendOnline", () -> config.friendOnline, value -> config.friendOnline = value),
						new ServerSettingsScreen.Option("friendMessages", () -> config.friendMessages, value -> config.friendMessages = value)), this)));
				this.option(x, y + ROW + GAP, half, "nametagBadge", () -> config.nametagBadge, value -> config.nametagBadge = value);
				this.option(x + half + GAP, y + ROW + GAP, half, "ownNametag", () -> config.ownNametag, value -> config.ownNametag = value);
				this.addRenderableWidget(new MistyButton(x, y + 2 * (ROW + GAP), inner, ROW, Component.translatable("misty.wardrobe.open"),
					() -> Versions.setScreen(new WardrobeScreen(this))));
			}
		}

		// footer: arrange the HUD (from the HUD category), done
		int half = (inner - GAP) / 2;
		if (category == Category.HUD) {
			this.addRenderableWidget(new MistyButton(x, footerY, half, 18, Component.translatable("misty.settings.layout"), () -> {
				MistyClient.config().save();
				// back from the editor goes to where the settings were opened from, not into a loop
				Versions.setScreen(new HudEditorScreen(this.parent instanceof HudEditorScreen editor ? editor.parent() : this.parent));
			}));
		}
		this.addRenderableWidget(new MistyButton(x + half + GAP, footerY, inner - half - GAP, 18, CommonComponents.GUI_DONE, this::onClose).primary());
	}

	private MistyToggle option(final int x, final int y, final int width, final String key, final BooleanSupplier value, final Consumer<Boolean> change) {
		return this.option(x, y, width, ROW, key, value, change);
	}

	private MistyToggle option(final int x, final int y, final int width, final int height, final String key, final BooleanSupplier value, final Consumer<Boolean> change) {
		MistyToggle toggle = new MistyToggle(x, y, width, height, Component.translatable("misty.option." + key), value, change);
		online.mistylauncher.client.compat.Versions.tooltip(toggle, Component.translatable("misty.option." + key + ".tip"));
		return this.addRenderableWidget(toggle);
	}

	@Override
	public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollX, final double scrollY) {
		if (category == Category.ACHIEVEMENTS && scrollY != 0 && this.achievements.scrolled(mouseY, scrollY)) {
			return true;
		}
		// the HUD grid scrolls by a row
		if (category == Category.HUD && this.hudMaxScroll > 0 && scrollY != 0) {
			int scrolled = Mth.clamp(hudScroll - (int)Math.signum(scrollY), 0, this.hudMaxScroll);
			if (scrolled != hudScroll) {
				hudScroll = scrolled;
				this.rebuildWidgets();
			}
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	private void choose(final Category chosen) {
		category = chosen;
		this.rebuildWidgets();
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		int fx = this.frameX();
		int fy = this.frameY();
		int fw = this.frameW();
		int fh = this.frameH();
		Ui.card(graphics, fx, fy, fw, fh, 0xF00B1120, 0x33FFFFFF);
		graphics.fill(fx + 1, fy + 1, fx + fw - 1, fy + HEADER, 0xFF111A30);
		graphics.fill(fx + 1, fy + HEADER, fx + fw - 1, fy + HEADER + 1, Ui.LINE);
		graphics.fill(this.rightX(), fy + 1, this.rightX() + 1, fy + fh - 1, Ui.LINE);
		if (category == Category.PRESETS) {
			for (int slot = 1; slot <= Presets.COUNT; slot++) {
				Ui.card(graphics, this.presetsX, this.presetsY + (slot - 1) * (ROW + GAP), this.presetsW, ROW, Ui.GLASS, Ui.BORDER);
			}
		}
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		Font font = this.font;
		int fx = this.frameX();
		int fy = this.frameY();
		int textY = fy + (HEADER - 8) / 2;

		// header: Misty, the version, the category and what it is about
		Ui.logo(graphics, fx + 8, fy + 4, 14);
		graphics.text(font, Component.literal("MISTLY"), fx + 26, textY, Ui.TEXT, false);
		graphics.text(font, Component.literal(MistyClient.version()), fx + 26 + font.width("MISTLY") + 4, textY, Ui.DIM, false);
		int x = this.rightX() + PAD;
		graphics.text(font, Component.translatable(category.key), x, textY, Ui.TEXT, false);
		graphics.text(font, Component.translatable(category.key + ".text"), x, fy + HEADER + 9, Ui.MUTED, false);

		// the preview, animated
		this.preview(graphics, font);

		if (category == Category.ACHIEVEMENTS) {
			this.achievements.render(graphics, font, mouseX, mouseY);
		}

		// the HUD grid's scroll bar, when not all its rows fit
		if (category == Category.HUD && this.hudMaxScroll > 0) {
			int barX = this.rightX() + this.rightW() - PAD / 2 - 1;
			int rowsShown = this.hudGridH;
			int barH = Math.max(10, rowsShown / (this.hudMaxScroll + 1));
			int barY = this.hudGridY + (rowsShown - barH) * hudScroll / this.hudMaxScroll;
			graphics.fill(barX, this.hudGridY, barX + 2, this.hudGridY + rowsShown, Ui.alpha(Ui.ACCENT, 0.2F));
			graphics.fill(barX, barY, barX + 2, barY + barH, Ui.ACCENT);
		}

		// the presets' names and dates, before their buttons
		if (category == Category.PRESETS) {
			for (int slot = 1; slot <= Presets.COUNT; slot++) {
				int rowY = this.presetsY + (slot - 1) * (ROW + GAP) + (ROW - 8) / 2;
				String at = Presets.savedAt(slot);
				String own = Presets.name(slot);
				Component name = own != null ? Component.literal(own) : Component.translatable("misty.preset.name", slot);
				graphics.text(font, name, this.presetsX + 8, rowY, at == null ? Ui.MUTED : Ui.TEXT, false);
				Component state = at == null ? Component.translatable("misty.preset.empty") : Component.translatable("misty.preset.saved", at);
				// up to the buttons: the date alone when the sentence does not fit, nothing when even it does not
				int stateX = this.presetsX + 8 + font.width(name) + 8;
				int room = this.presetsX + this.presetsW - 2 * this.presetsButtonW - GAP - 8 - stateX;
				if (font.width(state) > room && at != null) {
					state = Component.literal(at);
				}
				if (font.width(state) <= room) {
					graphics.text(font, state, stateX, rowY, Ui.DIM, false);
				}
			}
		}
	}

	// ── previews: short loops that show what each category does ──

	private void preview(final GuiGraphicsExtractor graphics, final Font font) {
		if (this.previewH == 0) {
			return;
		}
		int x = this.previewX;
		int y = this.previewY;
		int w = this.previewW;
		int h = this.previewH;
		float seconds = (Util.getMillis() % 3_600_000L) / 1000.0F;
		// nothing of a preview goes out of its frame (the low shield sits half under its bottom)
		graphics.enableScissor(x, y, x + w, y + h);
		switch (category) {
			case GENERAL -> this.previewMenu(graphics, x, y, w, h, seconds);
			case HUD -> this.previewHud(graphics, font, x, y, w, h, seconds);
			case ZOOM -> this.previewZoom(graphics, font, x, y, w, h, seconds);
			case FULLBRIGHT -> this.previewFullbright(graphics, font, x, y, w, h, seconds);
			case PVP -> this.previewPvp(graphics, x, y, w, h, seconds);
			case SERVER, PRESETS, ACHIEVEMENTS -> MistyBackground.drawIn(graphics, x, y, w, h, 1.0F);
			case COSMETICS -> this.previewCosmetics(graphics, font, x, y, w, h, seconds);
		}
		graphics.disableScissor();
		Ui.border(graphics, x - 1, y - 1, w + 2, h + 2, 0x4D9CC0FF);
	}

	/** The Misty menu: the landscape, the cloud and the entries sliding in one after the other. */
	private void previewMenu(final GuiGraphicsExtractor graphics, final int x, final int y, final int w, final int h, final float seconds) {
		MistyBackground.drawIn(graphics, x, y, w, h, 1.0F);
		graphics.fill(x, y, x + w / 2, y + h, 0x660A0F1D);
		Ui.logo(graphics, x + 8, y + 6, 12);
		graphics.fill(x + 24, y + 9, x + 52, y + 13, 0xFFFFFFFF);
		float loop = seconds % 4.0F;
		int entries = Math.min(5, (h - 26) / 11);
		for (int i = 0; i < entries; i++) {
			float t = Mth.clamp((loop - i * 0.25F) / 0.4F, 0.0F, 1.0F);
			float ease = 1.0F - (1.0F - t) * (1.0F - t);
			int bladeX = x + 12 + Math.round((1.0F - ease) * -40.0F) + Math.round((float)Math.sin(Math.PI * i / 4) * 6);
			int bladeY = y + 22 + i * 11;
			int alpha = Math.round(255 * ease);
			graphics.fill(bladeX, bladeY, bladeX + 60, bladeY + 8, alpha << 24 | 0x1A2A55);
			graphics.fill(bladeX, bladeY, bladeX + 2, bladeY + 8, alpha << 24 | 0x9CC0FF);
			graphics.fill(bladeX + 6, bladeY + 3, bladeX + 30, bladeY + 5, alpha << 24 | 0xEEF3FF);
		}
	}

	/** The HUD in game: FPS that move, the keys lighting up, the coordinates walking. */
	private void previewHud(final GuiGraphicsExtractor graphics, final Font font, final int x, final int y, final int w, final int h, final float seconds) {
		MistyBackground.drawIn(graphics, x, y, w, h, 1.4F);
		int fps = 140 + Math.round((float)Math.sin(seconds * 2.3F) * 6 + (float)Math.sin(seconds * 7.1F) * 2);
		box(graphics, font, x + 6, y + 6, "FPS " + fps);
		box(graphics, font, x + 6, y + 20, "XYZ " + Math.round(seconds * 4 % 200) + " 64 -32");
		String clock = String.format("%02d:%02d", (int)(seconds / 60) % 24, (int)seconds % 60);
		box(graphics, font, x + w - 6 - font.width(clock) - 6, y + 6, clock);
		// keystrokes: W, then A, S, D, in a loop
		int key = (int)(seconds * 2.5F) % 4;
		// low preview: the keys go left of the clock instead of under it
		boolean low = h < 56;
		int kx = low ? x + w - 6 - font.width(clock) - 6 - 8 - 42 : x + w - 46;
		int ky = low ? y + 4 : y + h - 32;
		keyCap(graphics, font, kx + 14, ky, "W", key == 0);
		keyCap(graphics, font, kx, ky + 14, "A", key == 1);
		keyCap(graphics, font, kx + 14, ky + 14, "S", key == 2);
		keyCap(graphics, font, kx + 28, ky + 14, "D", key == 3);
	}

	/** Zoom: the landscape magnified and back, the key lit while it zooms, the level shown. */
	private void previewZoom(final GuiGraphicsExtractor graphics, final Font font, final int x, final int y, final int w, final int h, final float seconds) {
		float level = Math.clamp(MistyClient.config().zoomLevel, Zoom.MIN, Zoom.MAX);
		// 4 s loop: rest, zoom in, hold, zoom out
		float loop = seconds % 4.0F;
		float t = loop < 0.6F ? 0.0F : loop < 1.2F ? (loop - 0.6F) / 0.6F : loop < 2.8F ? 1.0F : loop < 3.4F ? 1.0F - (loop - 2.8F) / 0.6F : 0.0F;
		float ease = t * t * (3.0F - 2.0F * t);
		float zoom = 1.0F + (level - 1.0F) * ease;
		MistyBackground.drawIn(graphics, x, y, w, h, zoom);
		// crosshair
		int cx = x + w / 2;
		int cy = y + h / 2;
		graphics.fill(cx - 4, cy, cx + 5, cy + 1, 0xCCFFFFFF);
		graphics.fill(cx, cy - 4, cx + 1, cy + 5, 0xCCFFFFFF);
		// the key, held while zooming, and the magnification
		boolean held = loop >= 0.6F && loop < 3.4F;
		KeyMapping key = Zoom.key();
		String name = key != null ? key.getTranslatedKeyMessage().getString() : "C";
		keyCap(graphics, font, x + 6, y + h - 18, name, held);
		String text = String.format("×%.1f", zoom);
		box(graphics, font, x + w - 6 - font.width(text) - 6, y + 6, text);
	}

	/** Fullbright: a dark night, and the same lit up, the line between them sweeping across. */
	private void previewFullbright(final GuiGraphicsExtractor graphics, final Font font, final int x, final int y, final int w, final int h, final float seconds) {
		MistyBackground.drawIn(graphics, x, y, w, h, 1.6F);
		float sweep = 0.5F + 0.42F * (float)Math.sin(seconds * 1.2F);
		int split = x + Math.round(w * sweep);
		// left: the night as the game shows it; right: lit by Misty
		graphics.fill(x, y, split, y + h, 0xC0000000);
		graphics.fill(split, y, x + w, y + h, 0x30FFF4D6);
		graphics.fill(split, y, split + 1, y + h, 0xFFFFFFFF);
		graphics.text(font, Component.translatable("misty.fullbright.before"), x + 6, y + 6, Ui.MUTED, false);
		Component after = Component.translatable("misty.fullbright.after");
		graphics.text(font, after, x + w - 6 - font.width(after), y + 6, 0xFFFFFFFF, false);
		Gui2D.blit(graphics, Category.FULLBRIGHT.icon, split - 8, y + h / 2 - 8, 0.0F, 0.0F, 16, 16, 16, 16, 16, 16);
		KeyMapping key = MistyClient.fullbrightKey();
		if (key != null && !key.isUnbound()) {
			keyCap(graphics, font, x + 6, y + h - 18, key.getTranslatedKeyMessage().getString(), (int)seconds % 2 == 0);
		}
	}

	// ── PvP: a picture taken in the game (a normal world, first person, a diamond sword in the
	// right hand and a shield in the left), the game's own fire over it ──

	/** The world, without the hands (256 colours). */
	private static final Identifier PVP_SCENE = MistyClient.id("textures/gui/pvp/scene.png");
	/** The shield, the sword and the short sword alone, at their place in the picture. */
	private static final Identifier PVP_SHIELD = MistyClient.id("textures/gui/pvp/shield.png");
	private static final Identifier PVP_SWORD = MistyClient.id("textures/gui/pvp/sword.png");
	private static final Identifier PVP_SWORD_SHORT = MistyClient.id("textures/gui/pvp/sword_short.png");
	private static final int PVP_W = 960;
	private static final int PVP_H = 276;
	/** How much lower the low shield is in the picture (measured in the game): a fifth of its height. */
	private static final float PVP_SHIELD_DROP = 0.2033F;
	/**
	 * The fire over this view, taken in the game too: its frames one under the other, each the
	 * bottom of the picture from {@link #PVP_FIRE_TOP} down.
	 */
	private static final Identifier PVP_FIRE = MistyClient.id("textures/gui/pvp/fire.png");
	private static final int PVP_FIRE_FRAMES = 17;
	private static final int PVP_FIRE_H = 199;
	private static final float PVP_FIRE_TOP = 76.4F;
	/** How much lower the low fire is in the picture (measured in the game). */
	private static final float PVP_FIRE_DROP = 0.4288F;

	/** Where each switch has brought the picture (0: off, 1: on), moving towards it. */
	private static float pvpFire;
	private static float pvpShield;
	private static float pvpSword;
	private static long pvpFrame;

	/**
	 * PvP: the view while burning with a sword and a shield in hand, as the three switches leave
	 * them; turning one moves the picture (the fire and the shield go down, the sword gets shorter).
	 */
	private void previewPvp(final GuiGraphicsExtractor graphics, final int x, final int y, final int w, final int h, final float seconds) {
		MistyConfig config = MistyClient.config();
		long now = Util.getMillis();
		// the first time, straight where the switches are; then a 0.3 s move each time one turns
		float step = pvpFrame == 0L ? 1.0F : Mth.clamp((now - pvpFrame) / 300.0F, 0.0F, 1.0F);
		pvpFrame = now;
		pvpFire = towards(pvpFire, config.lowFire, step);
		pvpShield = towards(pvpShield, config.lowShield, step);
		pvpSword = towards(pvpSword, config.shortSword, step);
		// the picture covers the area, the hands kept: what is cut goes from the sky
		float k = Math.max(w / (float)PVP_W, h / (float)PVP_H);
		int dw = Math.round(PVP_W * k);
		int dh = Math.round(PVP_H * k);
		int ox = x + (w - dw) / 2;
		int oy = y + h - dh;
		Gui2D.blit(graphics, PVP_SCENE, ox, oy, 0.0F, 0.0F, dw, dh, PVP_W, PVP_H, PVP_W, PVP_H);
		int shieldY = oy + Math.round(smooth(pvpShield) * PVP_SHIELD_DROP * dh);
		Gui2D.blit(graphics, PVP_SHIELD, ox, shieldY, 0.0F, 0.0F, dw, dh, PVP_W, PVP_H, PVP_W, PVP_H);
		float shorter = smooth(pvpSword);
		if (shorter < 1.0F) {
			Gui2D.blit(graphics, PVP_SWORD, ox, oy, 0.0F, 0.0F, dw, dh, PVP_W, PVP_H, PVP_W, PVP_H, alpha(1.0F - shorter));
		}
		if (shorter > 0.0F) {
			Gui2D.blit(graphics, PVP_SWORD_SHORT, ox, oy, 0.0F, 0.0F, dw, dh, PVP_W, PVP_H, PVP_W, PVP_H, alpha(shorter));
		}
		// the fire over everything, its frames turning (ten a second)
		int frame = (int)(now / 100L % PVP_FIRE_FRAMES);
		int fireY = oy + Math.round((PVP_FIRE_TOP + smooth(pvpFire) * PVP_FIRE_DROP * PVP_H) * k);
		Gui2D.blit(graphics, PVP_FIRE, ox, fireY, 0.0F, frame * (float)PVP_FIRE_H, dw, Math.round(PVP_FIRE_H * k), PVP_W, PVP_FIRE_H, PVP_W,
			PVP_FIRE_H * PVP_FIRE_FRAMES);
	}

	/** A switch's place in the picture, a step nearer to where it is now. */
	private static float towards(final float at, final boolean on, final float step) {
		return on ? Math.min(1.0F, at + step) : Math.max(0.0F, at - step);
	}

	private static float smooth(final float t) {
		return t * t * (3.0F - 2.0F * t);
	}

	private static int alpha(final float a) {
		return Math.round(Mth.clamp(a, 0.0F, 1.0F) * 255.0F) << 24 | 0xFFFFFF;
	}

	/** Cosmetics and network: you with the Misty cape, the cloud before your name, as the others see you. */
	private void previewCosmetics(final GuiGraphicsExtractor graphics, final Font font, final int x, final int y, final int w, final int h, final float seconds) {
		MistyBackground.drawIn(graphics, x, y, w, h, 1.0F);
		int cx = x + w / 2;
		int bob = Math.round((float)Math.sin(seconds * 2.0F) * 2.0F);
		// the cape, swaying
		int zoom = Math.max(1, Math.min(3, (h - 30) / 18));
		Identifier misty = Cosmetics.texturePath();
		Gui2D.blit(graphics, misty, cx - 5 * zoom, y + 22 + bob, 1.0F, 1.0F, 10 * zoom, 16 * zoom, 10, 16, 64, 32);
		// the name tag: the Misty cloud before the name, like in the player list and the chat
		String name = Minecraft.getInstance().getUser().getName();
		int tagW = font.width(name) + 22;
		int tagX = cx - tagW / 2;
		int tagY = y + 6;
		graphics.fill(tagX, tagY, tagX + tagW, tagY + 12, 0x66000000);
		Ui.logo(graphics, tagX + 3, tagY + 2, 8);
		PlayerFaceExtractor.extractRenderState(graphics, PlayerPreview.skin(), tagX - 14, tagY + 1, 10);
		graphics.text(font, name, tagX + 14, tagY + 2, 0xFFFFFFFF, false);
	}

	private static void box(final GuiGraphicsExtractor graphics, final Font font, final int x, final int y, final String text) {
		graphics.fill(x, y, x + font.width(text) + 6, y + 12, 0x990A0F1D);
		graphics.text(font, text, x + 3, y + 2, 0xFFFFFFFF, false);
	}

	private static void keyCap(final GuiGraphicsExtractor graphics, final Font font, final int x, final int y, final String key, final boolean down) {
		int w = Math.max(12, font.width(key) + 6);
		Ui.card(graphics, x, y, w, 12, down ? 0xFF6F9CFF : 0xCC0A0F1D, down ? 0xFFEEF3FF : 0x66FFFFFF);
		graphics.text(font, key, x + (w - font.width(key)) / 2, y + 2, down ? Ui.INK : 0xFFFFFFFF, false);
	}

	@Override
	public void removed() {
		MistyClient.config().save();
	}

	/** A category in the left column: its icon and its name. */
	private final class CategoryRow extends AbstractButton {
		private final Category row;

		CategoryRow(final int x, final int y, final int width, final int height, final Category row) {
			super(x, y, width, height, Component.translatable(row.key));
			this.row = row;
		}

		@Override
		public void onPress(final InputWithModifiers input) {
			MistySettingsScreen.this.choose(this.row);
		}

		@Override
		protected void extractContents(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
			Font font = Minecraft.getInstance().font;
			int x = this.getX();
			int y = this.getY();
			boolean chosen = category == this.row;
			if (chosen || this.isHoveredOrFocused()) {
				graphics.fill(x, y, x + this.getWidth(), y + this.getHeight(), chosen ? 0xFF16223F : 0xFF111A30);
			}
			if (chosen) {
				graphics.fill(x, y, x + 2, y + this.getHeight(), Ui.ACCENT);
			}
			Gui2D.blit(graphics, this.row.icon, x + 8, y + (this.getHeight() - 16) / 2, 0.0F, 0.0F, 16, 16, 16, 16, 16, 16);
			graphics.text(font, this.getMessage(), x + 29, y + (this.getHeight() - 8) / 2, chosen ? 0xFFFFFFFF : Ui.TEXT, false);
		}

		@Override
		protected void updateWidgetNarration(final NarrationElementOutput output) {
			this.defaultButtonNarrationText(output);
		}
	}

	/** How long the motion blur trail is (1 to 9). */
	private static final class MotionBlurSlider extends AbstractSliderButton {
		MotionBlurSlider(final int x, final int y, final int width, final int height) {
			super(x, y, width, height, Component.empty(), (MotionBlur.strength(MistyClient.config()) - MotionBlur.MIN) / (double)(MotionBlur.MAX - MotionBlur.MIN));
			this.updateMessage();
		}

		private int strength() {
			return MotionBlur.MIN + (int)Math.round(this.value * (MotionBlur.MAX - MotionBlur.MIN));
		}

		@Override
		protected void updateMessage() {
			this.setMessage(Component.translatable("misty.option.motionBlurStrength", this.strength() * 10 + " %"));
		}

		@Override
		protected void applyValue() {
			MistyClient.config().motionBlurStrength = this.strength();
		}
	}

	/** How many times the hit particles are spawned (100 % to 1000 %, by 50). */
	private static final class ParticleSlider extends AbstractSliderButton {
		ParticleSlider(final int x, final int y, final int width, final int height) {
			super(x, y, width, height, Component.empty(), (HitParticles.percent(MistyClient.config()) - HitParticles.MIN) / (double)(HitParticles.MAX - HitParticles.MIN));
			this.updateMessage();
		}

		private int percent() {
			int steps = (HitParticles.MAX - HitParticles.MIN) / HitParticles.STEP;
			return HitParticles.MIN + (int)Math.round(this.value * steps) * HitParticles.STEP;
		}

		@Override
		protected void updateMessage() {
			this.setMessage(Component.translatable("misty.option.particleMultiplier", this.percent() + " %"));
		}

		@Override
		protected void applyValue() {
			MistyClient.config().particleMultiplier = this.percent();
		}
	}

	/** How much the zoom magnifies (×1.5 to ×10). */
	private static final class ZoomSlider extends AbstractSliderButton {
		ZoomSlider(final int x, final int y, final int width, final int height) {
			super(x, y, width, height, Component.empty(), (Math.clamp(MistyClient.config().zoomLevel, Zoom.MIN, Zoom.MAX) - Zoom.MIN) / (Zoom.MAX - Zoom.MIN));
			this.updateMessage();
		}

		private float level() {
			return Zoom.MIN + (float)this.value * (Zoom.MAX - Zoom.MIN);
		}

		@Override
		protected void updateMessage() {
			this.setMessage(Component.translatable("misty.option.zoomLevel", String.format("×%.1f", this.level())));
		}

		@Override
		protected void applyValue() {
			MistyClient.config().zoomLevel = Math.round(this.level() * 10.0F) / 10.0F;
		}
	}
}
