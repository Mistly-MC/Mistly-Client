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

import java.util.List;
import net.minecraft.util.Mth;
import online.mistylauncher.client.cosmetics.OfficialCapes;

import online.mistylauncher.client.compat.Gui2D;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.cosmetics.Cosmetic;
import online.mistylauncher.client.cosmetics.Cosmetics;
import online.mistylauncher.client.cosmetics.Extras;
import org.jspecify.annotations.Nullable;

/**
 * The wardrobe, laid out like Essential's: the categories on the left, the cosmetics of the
 * chosen one in the middle, your outfit in 3D on the right (drag to turn). A click equips at
 * once: the preview, the game and the other Misty players see it, and the launcher keeps it.
 */
public final class WardrobeScreen extends MistyScreen {
	private static final int HEADER = 22;
	private static final int CATEGORY_ROW = 22;
	private static final int GAP = 8;

	/** The categories: capes, hats, wings and pets; the emotes are shown as coming. */
	private enum Category {
		CAPES("misty.wardrobe.capes", "cape", 0xFF9CC0FF, Cosmetic.Slot.BACK, Cosmetic.NONE, Cosmetic.CAPE, Cosmetic.EARLY_CAPE, Cosmetic.TEAM_CAPE, Cosmetic.SHATTERED_CAPE),
		HATS("misty.wardrobe.hats", "hats", 0xFF8FE3C8, Cosmetic.Slot.HAT, Cosmetic.NONE, Cosmetic.CLOUDLY, Cosmetic.BUNNY, Cosmetic.CHRISTMAS_HAT,
			Cosmetic.WITCH_HAT, Cosmetic.DEMON_HORNS, Cosmetic.HALO),
		WINGS("misty.wardrobe.wings", "wings", 0xFFC9A8FF, Cosmetic.Slot.WINGS, Cosmetic.NONE, Cosmetic.WINGS, Cosmetic.DEMON_WINGS,
			Cosmetic.ANGEL_WINGS),
		PETS("misty.wardrobe.pets", "pets", 0xFFFFC46B, Cosmetic.Slot.PET, Cosmetic.NONE, Cosmetic.MINIME),
		EMOTES("misty.wardrobe.emotes", "emotes", 0xFFFF9CB7, Cosmetic.Slot.NONE);

		final String key;
		final Identifier icon;
		final int color;
		/** Where its cosmetics are worn (NONE: a category to come). */
		final Cosmetic.Slot slot;
		/** Its cosmetics, "nothing" first (the Misty capes come with their elytra). */
		final Cosmetic[] items;
		final boolean open;

		Category(final String key, final String icon, final int color, final Cosmetic.Slot slot, final Cosmetic... items) {
			this.key = key;
			this.icon = MistyClient.id("textures/gui/icons/" + icon + ".png");
			this.color = color;
			this.slot = slot;
			this.items = items;
			this.open = items.length > 0;
		}

		/** Its cosmetics, without those the Misty team disabled. */
		Cosmetic[] offered() {
			return java.util.Arrays.stream(this.items).filter(online.mistylauncher.client.cosmetics.Allowed::offered).toArray(Cosmetic[]::new);
		}
	}

	/**
	 * Not this account's (yet): the early player cape is for the accounts the Misty site counts
	 * among the first players, and the site says which others it may wear.
	 */
	private static boolean locked(final Cosmetic cosmetic) {
		return cosmetic == Cosmetic.EARLY_CAPE && !online.mistylauncher.client.net.MistyNetwork.early()
			|| !online.mistylauncher.client.cosmetics.Allowed.has(cosmetic);
	}

	// development: -Dmisty.debug.category=HATS (or PETS…) opens on that category
	private Category category = debugCategory();

	private static Category debugCategory() {
		for (Category known : Category.values()) {
			if (known.name().equals(System.getProperty("misty.debug.category"))) {
				return known;
			}
		}
		return Category.CAPES;
	}

	/** Where the options of the category (the wings' colours, the Minime's shoulder) are, under its cards. */
	private int optionsY;
	/**
	 * The capes' column scrolls as a whole (the Mistly capes, then the official ones and the
	 * restart note) when it is taller than the frame: how far down it is, in pixels.
	 */
	private static int middleScroll;
	/** The capes' column, where its cards are cut when they scroll past its edges (no cut elsewhere). */
	private static int clipTop = Integer.MIN_VALUE / 2;
	private static int clipBottom = Integer.MAX_VALUE / 2;
	private int middleMaxScroll;
	/** The rows of official capes (the restart note goes under them). */
	private int officialShown;
	/** The widgets of the capes' column, shown only while they are inside the frame. */
	private final List<net.minecraft.client.gui.components.AbstractWidget> scrolled = new java.util.ArrayList<>();
	private static final int SCROLL_STEP = 24;
	private static final int OFFICIAL_W = 28;
	private static final int OFFICIAL_H = 40;

	public WardrobeScreen(final @Nullable Screen parent) {
		super(Component.translatable("misty.wardrobe.title"), parent);
	}

	@Override
	protected float veil() {
		return 0.65F;
	}

	// ── the frame and its three columns ──

	private int frameW() {
		return Math.min(this.width - 20, 580);
	}

	private int frameH() {
		return Math.min(this.height - 20, 330);
	}

	private int frameX() {
		return (this.width - this.frameW()) / 2;
	}

	private int frameY() {
		return (this.height - this.frameH()) / 2;
	}

	private int leftW() {
		return Math.max(84, Math.min(110, this.frameW() / 5));
	}

	private int rightW() {
		return Math.max(110, Math.min(210, this.frameW() * 2 / 5));
	}

	private int middleX() {
		return this.frameX() + this.leftW();
	}

	private int middleW() {
		return this.frameW() - this.leftW() - this.rightW();
	}

	private int rightX() {
		return this.frameX() + this.frameW() - this.rightW();
	}

	@Override
	protected void init() {
		int fy = this.frameY();
		int fh = this.frameH();

		// categories
		Category[] all = Category.values();
		for (int i = 0; i < all.length; i++) {
			this.addRenderableWidget(new CategoryRow(this.frameX() + 1, fy + HEADER + 4 + i * CATEGORY_ROW, this.leftW() - 2, all[i]));
		}

		// the cosmetics of the chosen category
		this.scrolled.clear();
		this.middleMaxScroll = 0;
		if (this.category.open) {
			int room = this.middleW() - 2 * 10;
			boolean capes = this.category == Category.CAPES;
			int cardW = capes ? Math.min(76, (room - 2 * GAP) / 3) : Math.min(76, (room - GAP) / 2);
			int cardH = Math.min(96, fh - HEADER - 50);
			int columns = Math.max(1, (room + GAP) / (cardW + GAP));
			Cosmetic[] items = this.category.offered();
			int rows = (items.length + columns - 1) / columns;
			if (!capes) {
				// cards smaller when they need more than one row
				int fitH = (fh - HEADER - 34 - (rows - 1) * GAP) / Math.max(1, rows);
				cardH = Math.max(52, Math.min(cardH, fitH));
			}
			// the capes' column scrolls as a whole: the cards keep their size
			int shift = capes ? middleScroll : 0;
			clipTop = Integer.MIN_VALUE / 2;
			clipBottom = Integer.MAX_VALUE / 2;
			for (int i = 0; i < items.length; i++) {
				int x = this.middleX() + 10 + i % columns * (cardW + GAP);
				int y = fy + HEADER + 10 + i / columns * (cardH + GAP) - shift;
				this.scrolled.add(this.addRenderableWidget(new Card(x, y, cardW, cardH, this.category.slot, items[i])));
			}
			int below = fy + HEADER + 10 + rows * (cardH + GAP) + 4 - shift;
			this.optionsY = below;
			if (this.category == Category.WINGS) {
				// the colours of the wings, as on the Misty site
				int size = 14;
				int startX = this.middleX() + 10;
				for (int i = 0; i < Extras.TINTS.length; i++) {
					this.addRenderableWidget(new Swatch(startX + i * (size + 4), below + 12, size, i));
				}
			} else if (capes) {
				// the account's official capes, small, under the Mistly ones
				OfficialCapes.load();
				int end = this.official(below + 12);
				// the note under them (restart, or why there is none) and a little room
				int content = end + 30 + shift;
				this.middleMaxScroll = Math.max(0, content - this.middleBottom());
				if (middleScroll > this.middleMaxScroll) {
					middleScroll = this.middleMaxScroll;
					this.rebuildWidgets();
					return;
				}
				// what is half out of the column is cut at its edge; what is all out is hidden
				clipTop = this.middleTop();
				clipBottom = this.middleBottom();
				for (net.minecraft.client.gui.components.AbstractWidget widget : this.scrolled) {
					if (widget.getY() + widget.getHeight() <= clipTop || widget.getY() >= clipBottom) {
						widget.visible = false;
						widget.active = false;
					}
				}
			} else if (this.category == Category.PETS) {
				// the shoulder the Minime sits on
				this.addRenderableWidget(new MistyButton(this.middleX() + 10, below + 12, Math.min(140, room), 18, shoulder(), () -> {
					MistyClient.config().minimeRight = !MistyClient.config().minimeRight;
					Extras.changed();
					this.rebuildWidgets();
				}));
				// its skin: the one of a player chosen by name (empty: yours)
				net.minecraft.client.gui.components.EditBox name = new net.minecraft.client.gui.components.EditBox(this.font, this.middleX() + 10, below + 36,
					Math.min(140, room), 18, Component.translatable("misty.wardrobe.minimeSkin"));
				name.setMaxLength(16);
				name.setValue(MistyClient.config().minimeSkin);
				//? if >=1.19.4 {
				name.setHint(Component.translatable("misty.wardrobe.minimeSkin"));
				//?}
				name.setResponder(value -> {
					MistyClient.config().minimeSkin = online.mistylauncher.client.cosmetics.MinimeSkin.clean(value);
					Extras.changed();
				});
				online.mistylauncher.client.compat.Versions.tooltip(name, Component.translatable("misty.wardrobe.minimeSkin.tip"));
				this.addRenderableWidget(name);
			}
		}

		// your outfit, and done
		int previewH = fh - HEADER - 62;
		int previewW = Math.min(this.rightW() - 20, previewH * 3 / 5);
		this.addRenderableWidget(new PlayerPreview(this.rightX() + (this.rightW() - previewW) / 2, fy + HEADER + 12, previewW, previewH, online.mistylauncher.client.cosmetics.Extras::outfit)
			.sideRoom((this.rightW() - previewW) / 2 - 2));
		this.addRenderableWidget(new MistyButton(this.rightX() + 10, fy + fh - 26, this.rightW() - 20, 18, CommonComponents.GUI_DONE, this::onClose).primary());
	}

	/** The cards of the official capes (and "none"), in rows from {@code top}; where they end. */
	private int official(final int top) {
		int room = this.middleW() - 2 * 10;
		int columns = Math.max(1, (room + 4) / (OFFICIAL_W + 4));
		List<OfficialCapes.Cape> capes = OfficialCapes.capes();
		int count = capes.isEmpty() ? 0 : capes.size() + 1;
		int total = (count + columns - 1) / columns;
		this.officialShown = total;
		for (int i = 0; i < count; i++) {
			int x = this.middleX() + 10 + i % columns * (OFFICIAL_W + 4);
			int y = top + i / columns * (OFFICIAL_H + 4);
			OfficialCard card = i == 0 ? new OfficialCard(x, y, OfficialCapes.NONE, Component.translatable("misty.wardrobe.official.none"))
				: new OfficialCard(x, y, capes.get(i - 1).id(), Component.literal(capes.get(i - 1).name()));
			online.mistylauncher.client.compat.Versions.tooltip(card, card.getMessage());
			this.scrolled.add(this.addRenderableWidget(card));
		}
		return top + total * (OFFICIAL_H + 4);
	}

	/** The top and the bottom of what the capes' column shows (above the line about turned-off cosmetics). */
	private int middleTop() {
		return this.frameY() + HEADER + 2;
	}

	private int middleBottom() {
		return this.frameY() + this.frameH() - (MistyClient.config().cosmetics ? 4 : 20);
	}

	/** Whether something of this height at {@code y} is all inside the capes' column. */
	private boolean inMiddle(final int y, final int height) {
		return y >= this.middleTop() && y + height <= this.middleBottom();
	}

	/** A click on the part of a card cut off by the capes' column hits nothing. */
	private boolean cutOff(final double x, final double y) {
		if (y >= clipTop && y < clipBottom) {
			return false;
		}
		for (net.minecraft.client.gui.components.AbstractWidget widget : this.scrolled) {
			if (widget.isMouseOver(x, y)) {
				return true;
			}
		}
		return false;
	}

	//? if >=1.21.9 {
	@Override
	public boolean mouseClicked(final net.minecraft.client.input.MouseButtonEvent event, final boolean doubleClick) {
		return this.cutOff(event.x(), event.y()) || super.mouseClicked(event, doubleClick);
	}
	//?} else {
	/*@Override
	public boolean mouseClicked(final double x, final double y, final int button) {
		return this.cutOff(x, y) || super.mouseClicked(x, y, button);
	}
	*///?}

	@Override
	public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollX, final double scrollY) {
		if (this.category == Category.CAPES && this.middleMaxScroll > 0 && scrollY != 0 && mouseX >= this.middleX() && mouseX < this.rightX()) {
			int next = Mth.clamp(middleScroll - (int)Math.signum(scrollY) * SCROLL_STEP, 0, this.middleMaxScroll);
			if (next != middleScroll) {
				middleScroll = next;
				this.rebuildWidgets();
			}
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	/** The official capes came from Mojang while the wardrobe is open: their cards are laid out again. */
	public void capesChanged() {
		this.rebuildWidgets();
	}

	private static Component shoulder() {
		return Component.translatable("misty.wardrobe.shoulder", Component.translatable(MistyClient.config().minimeRight ? "misty.wardrobe.shoulder.right" : "misty.wardrobe.shoulder.left"));
	}

	// the emote key opens the emote wheel over the menu
	//? if >=1.21.9 {
	@Override
	public boolean keyPressed(final net.minecraft.client.input.KeyEvent event) {
		if (online.mistylauncher.client.features.Emotes.menuKey(this, event)) {
			return true;
		}
		return super.keyPressed(event);
	}
	//?} else {
	/*@Override
	public boolean keyPressed(final int keyCode, final int scanCode, final int modifiers) {
		if (online.mistylauncher.client.features.Emotes.menuKey(this, keyCode, scanCode)) {
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}
	*///?}

	private void choose(final Category chosen) {
		this.category = chosen;
		this.rebuildWidgets();
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		// the launcher's landscape behind the wardrobe (in the menu and in game), lightly veiled
		online.mistylauncher.client.menu.MistyBackground.draw(graphics, this.width, this.height);
		graphics.fill(0, 0, this.width, this.height, Ui.alpha(Ui.INK, 0.35F));
		int fx = this.frameX();
		int fy = this.frameY();
		int fw = this.frameW();
		int fh = this.frameH();

		// frame, headers, separators
		Ui.card(graphics, fx, fy, fw, fh, 0xF00B1120, 0x33FFFFFF);
		graphics.fill(fx + 1, fy + 1, fx + fw - 1, fy + HEADER, 0xFF111A30);
		graphics.fill(fx + 1, fy + HEADER, fx + fw - 1, fy + HEADER + 1, Ui.LINE);
		graphics.fill(this.middleX(), fy + 1, this.middleX() + 1, fy + fh - 1, Ui.LINE);
		graphics.fill(this.rightX(), fy + 1, this.rightX() + 1, fy + fh - 1, Ui.LINE);
		// the outfit stands on a pedestal of light, in a slightly lighter corner
		graphics.fill(this.rightX() + 1, fy + HEADER + 1, fx + fw - 1, fy + fh - 1, 0x40111A30);
		int center = this.rightX() + this.rightW() / 2;
		// under the feet of the preview (which ends 50 pixels above the bottom)
		int feet = fy + fh - 56;
		for (int i = 0; i < 6; i++) {
			int half = 50 - i * 8;
			graphics.fill(center - half, feet + i, center + half, feet + i + 1, Ui.alpha(Ui.FILL, 0.10F + i * 0.05F));
		}
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		Font font = this.font;
		int fy = this.frameY();
		int fh = this.frameH();
		int textY = fy + (HEADER - 8) / 2;

		graphics.text(font, this.title, this.frameX() + 10, textY, Ui.TEXT, false);

		// middle: the category and how many you have
		Component name = Component.translatable(this.category.key);
		graphics.text(font, name, this.middleX() + 10, textY, Ui.TEXT, false);
		if (this.category.open) {
			int owned = 0;
			Cosmetic[] offered = this.category.offered();
			for (Cosmetic item : offered) {
				owned += locked(item) ? 0 : 1;
			}
			String count = " [" + owned + "/" + offered.length + "]";
			graphics.text(font, count, this.middleX() + 10 + font.width(name), textY, Ui.DIM, false);
			if (this.category == Category.WINGS && !oneColour()) {
				graphics.text(font, Component.translatable("misty.wings.colour"), this.middleX() + 10, this.optionsY, Ui.MUTED, false);
			}
			if (this.category == Category.CAPES) {
				// the texts scroll with the column: each one only while it is inside it
				if (this.inMiddle(this.optionsY, 9)) {
					graphics.text(font, Component.translatable("misty.wardrobe.official"), this.middleX() + 10, this.optionsY, Ui.MUTED, false);
				}
				if (OfficialCapes.capes().isEmpty()) {
					String why = OfficialCapes.loading() ? "misty.wardrobe.official.loading"
						: OfficialCapes.failed() ? "misty.wardrobe.official.failed" : "misty.wardrobe.official.empty";
					// on several lines: in one, it ran over the outfit on the right
					int whyY = this.optionsY + 14;
					for (net.minecraft.util.FormattedCharSequence line : font.split(Component.translatable(why), this.middleW() - 20)) {
						if (this.inMiddle(whyY, 9)) {
							graphics.text(font, line, this.middleX() + 10, whyY, Ui.DIM, false);
						}
						whyY += 10;
					}
				} else {
					// the new cape is seen in game once the game starts again
					Component restart = Component.translatable("misty.wardrobe.official.restart");
					float scale = Math.min(1.0F, (this.middleW() - 20) / (float)font.width(restart));
					int restartY = this.optionsY + 14 + this.officialShown * (OFFICIAL_H + 4);
					if (this.inMiddle(restartY, 9)) {
						Gui2D.push(graphics);
						Gui2D.translate(graphics, this.middleX() + 10, restartY);
						Gui2D.scale(graphics, scale, scale);
						graphics.text(font, restart, 0, 0, OfficialCapes.pending() ? Ui.ACCENT : Ui.DIM, false);
						Gui2D.pop(graphics);
					}
				}
				if (this.middleMaxScroll > 0) {
					// where the column is: a thin bar on its right
					int top = this.middleTop() + 4;
					int h = this.middleBottom() - top - 4;
					int x = this.middleX() + this.middleW() - 5;
					graphics.fill(x, top, x + 2, top + h, Ui.alpha(Ui.BORDER, 0.6F));
					int bar = Math.max(12, h * h / (h + this.middleMaxScroll));
					int at = top + (h - bar) * middleScroll / this.middleMaxScroll;
					graphics.fill(x, at, x + 2, at + bar, Ui.ACCENT);
				}
			}
			if (!MistyClient.config().cosmetics) {
				graphics.text(font, Component.translatable("misty.wardrobe.off"), this.middleX() + 10, fy + fh - 16, 0xFFFFB46B, false);
			}
		} else {
			// a category to come: its icon, big, and a word
			int cx = this.middleX() + this.middleW() / 2;
			int cy = fy + fh / 2 - 10;
			Gui2D.blit(graphics, this.category.icon, cx - 16, cy - 24, 0.0F, 0.0F, 32, 32, 16, 16, 16, 16);
			Ui.centered(graphics, font, Component.translatable("misty.wardrobe.coming"), cx, cy + 16, Ui.TEXT);
			Ui.centered(graphics, font, Component.translatable("misty.wardrobe.coming.text"), cx, cy + 28, Ui.DIM);
		}

		// right: your outfit
		int center = this.rightX() + this.rightW() / 2;
		Ui.centered(graphics, font, Component.translatable("misty.wardrobe.outfit"), center, textY, Ui.ACCENT);
		Ui.centered(graphics, font, Component.literal(Minecraft.getInstance().getUser().getName()), center, fy + fh - 38, Ui.MUTED);
	}

	/** A category in the left column: its icon and its name, coloured; the coming ones dimmed. */
	private final class CategoryRow extends AbstractButton {
		private final Category category;

		CategoryRow(final int x, final int y, final int width, final Category category) {
			super(x, y, width, CATEGORY_ROW, Component.translatable(category.key));
			this.category = category;
		}

		@Override
		public void onPress(final InputWithModifiers input) {
			WardrobeScreen.this.choose(this.category);
		}

		@Override
		protected void extractContents(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
			Font font = Minecraft.getInstance().font;
			int x = this.getX();
			int y = this.getY();
			boolean chosen = WardrobeScreen.this.category == this.category;
			boolean hot = this.isHoveredOrFocused();
			if (chosen || hot) {
				graphics.fill(x, y, x + this.getWidth(), y + this.getHeight(), chosen ? 0xFF16223F : 0xFF111A30);
			}
			if (chosen) {
				graphics.fill(x, y, x + 2, y + this.getHeight(), this.category.color);
			}
			float alpha = this.category.open ? 1.0F : 0.55F;
			Gui2D.blit(graphics, this.category.icon, x + 8, y + 3, 0.0F, 0.0F, 16, 16, 16, 16, 16, 16, Ui.alpha(0xFFFFFFFF, alpha));
			graphics.text(font, this.getMessage(), x + 29, y + 7, Ui.alpha(this.category.color, alpha), false);
		}

		@Override
		protected void updateWidgetNarration(final NarrationElementOutput output) {
			this.defaultButtonNarrationText(output);
		}
	}

	/** The wings worn have one colour only (the demon or angel wings). */
	private static boolean oneColour() {
		Cosmetic worn = Extras.worn(Cosmetic.Slot.WINGS);
		return worn != Cosmetic.WINGS && worn != Cosmetic.NONE;
	}

	/** A colour of the wings: a square of it, framed when it is the one worn. */
	private static final class Swatch extends AbstractButton {
		private final int index;

		Swatch(final int x, final int y, final int size, final int index) {
			super(x, y, size, size, Component.translatable("misty.wings.tint." + Extras.TINTS[index]));
			this.index = index;
		}

		@Override
		public void onPress(final InputWithModifiers input) {
			// the demon and angel wings take no colour: the squares are hidden with them
			if (oneColour()) {
				return;
			}
			MistyClient.config().wingsTint = Extras.TINTS[this.index];
			Extras.changed();
		}

		@Override
		protected void extractContents(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
			int x = this.getX();
			int y = this.getY();
			int size = this.getWidth();
			if (oneColour()) {
				return;
			}
			boolean chosen = Extras.tint(MistyClient.config().wingsTint).equals(Extras.TINTS[this.index]);
			graphics.fill(x, y, x + size, y + size, chosen ? 0xFFFFFFFF : this.isHoveredOrFocused() ? Ui.ACCENT : Ui.BORDER);
			graphics.fill(x + 2, y + 2, x + size - 2, y + size - 2, Extras.SWATCHES[this.index]);
		}

		@Override
		protected void updateWidgetNarration(final NarrationElementOutput output) {
			this.defaultButtonNarrationText(output);
		}
	}

	/** An official cape of the account: its front, framed when it is the one worn. */
	private static final class OfficialCard extends AbstractButton {
		private final String id;

		OfficialCard(final int x, final int y, final String id, final Component name) {
			super(x, y, OFFICIAL_W, OFFICIAL_H, name);
			this.id = id;
		}

		@Override
		public void onPress(final InputWithModifiers input) {
			OfficialCapes.choose(this.id);
			// a Mistly cape stays on top of it: taken off so the official one shows (the rest is kept)
			Cosmetic back = Extras.worn(Cosmetic.Slot.BACK);
			if (back == Cosmetic.CAPE || back == Cosmetic.EARLY_CAPE || back == Cosmetic.TEAM_CAPE || back == Cosmetic.SHATTERED_CAPE) {
				Extras.equip(Cosmetic.Slot.BACK, Cosmetic.NONE);
			}
		}

		@Override
		protected void extractContents(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
			// cut at the edges of the capes' column while it scrolls
			graphics.enableScissor(this.getX() - 1, clipTop, this.getX() + this.getWidth() + 1, clipBottom);
			this.draw(graphics);
			graphics.disableScissor();
		}

		private void draw(final GuiGraphicsExtractor graphics) {
			int x = this.getX();
			int y = this.getY();
			int w = this.getWidth();
			int h = this.getHeight();
			boolean worn = this.id.equals(OfficialCapes.worn());
			boolean hot = this.isHoveredOrFocused();
			Ui.card(graphics, x, y, w, h, worn ? 0xFF16223F : hot ? 0xFF131D36 : 0xFF0F172B, worn ? Ui.ACCENT : hot ? Ui.alpha(Ui.ACCENT, 0.6F) : Ui.BORDER);
			int cx = x + w / 2;
			if (this.id.equals(OfficialCapes.NONE)) {
				int s = 12;
				int top = y + (h - s) / 2;
				for (int i = 0; i < s; i++) {
					graphics.fill(cx - s / 2 + i, top + i, cx - s / 2 + i + 1, top + i + 1, Ui.DIM);
					graphics.fill(cx + s / 2 - i - 1, top + i, cx + s / 2 - i, top + i + 1, Ui.DIM);
				}
				return;
			}
			Identifier texture = OfficialCapes.path(this.id);
			if (texture != null) {
				// front of the cape: 10 × 16 at (1, 1) on a 64 × 32 texture (bigger ones scale it all)
				int tw = OfficialCapes.width(this.id);
				float k = tw / 64.0F;
				Gui2D.blit(graphics, texture, cx - 10, y + (h - 32) / 2, k, k, 20, 32, Math.round(10 * k), Math.round(16 * k), tw, tw / 2);
			}
		}

		@Override
		protected void updateWidgetNarration(final NarrationElementOutput output) {
			this.defaultButtonNarrationText(output);
		}
	}

	/** One cosmetic: its picture, its name, "equipped" when worn. */
	private static final class Card extends AbstractButton {
		private final Cosmetic.Slot slot;
		private final Cosmetic cosmetic;

		Card(final int x, final int y, final int width, final int height, final Cosmetic.Slot slot, final Cosmetic cosmetic) {
			super(x, y, width, height, Component.translatable("misty.cosmetic." + (cosmetic == Cosmetic.NONE ? "none" : cosmetic.id())));
			this.slot = slot;
			this.cosmetic = cosmetic;
		}

		@Override
		public void onPress(final InputWithModifiers input) {
			if (!locked(this.cosmetic)) {
				Extras.equip(this.slot, this.cosmetic);
			}
		}

		@Override
		protected void extractContents(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
			// cut at the edges of the capes' column while it scrolls
			graphics.enableScissor(this.getX() - 1, clipTop, this.getX() + this.getWidth() + 1, clipBottom);
			this.draw(graphics);
			graphics.disableScissor();
		}

		private void draw(final GuiGraphicsExtractor graphics) {
			Font font = Minecraft.getInstance().font;
			int x = this.getX();
			int y = this.getY();
			int w = this.getWidth();
			int h = this.getHeight();
			boolean worn = Extras.worn(this.slot) == this.cosmetic;
			boolean locked = locked(this.cosmetic);
			boolean hot = this.isHoveredOrFocused();
			// picture area on top (lighter at the bottom, like a stand), name and state under it
			int pictureH = h - 30;
			Ui.card(graphics, x, y, w, h, worn ? 0xFF16223F : hot ? 0xFF131D36 : 0xFF0F172B, worn ? Ui.ACCENT : hot ? Ui.alpha(Ui.ACCENT, 0.6F) : Ui.BORDER);
			graphics.fillGradient(x + 1, y + 1, x + w - 1, y + pictureH, 0x00000000, 0x30FFFFFF);

			int cx = x + w / 2;
			Identifier misty = Cosmetics.texturePath();
			int zoom = Math.clamp((pictureH - 8) / 16, 1, 4);
			switch (this.cosmetic) {
				// front of the cape: 10 × 16 at (1, 1) of the 64 × 32 texture
				case CAPE -> Gui2D.blit(graphics, misty, cx - 5 * zoom, y + (pictureH - 16 * zoom) / 2, 1.0F, 1.0F, 10 * zoom, 16 * zoom, 10, 16, 64, 32);
				// the animated capes are drawn at four times the size: its front at (4, 4), 40 × 64 of 256 × 128 (same places on the 512 × 256 ones)
				case TEAM_CAPE, SHATTERED_CAPE -> Gui2D.blit(graphics, Cosmetics.texturePath(this.cosmetic), cx - 5 * zoom, y + (pictureH - 16 * zoom) / 2, 4.0F, 4.0F, 10 * zoom, 16 * zoom, 40, 64, 256, 128, locked ? 0xFF6F7C99 : 0xFFFFFFFF);
				case EARLY_CAPE -> Gui2D.blit(graphics, Cosmetics.texturePath(Cosmetic.EARLY_CAPE), cx - 5 * zoom, y + (pictureH - 16 * zoom) / 2, 1.0F, 1.0F, 10 * zoom, 16 * zoom, 10, 16, 64, 32, locked ? 0xFF6F7C99 : 0xFFFFFFFF);
				case CLOUDLY -> cloud(graphics, cx, y + pictureH / 2, Math.clamp(pictureH / 18, 1, 3));
				// the new ones: the icon of their category, big
				case BUNNY, CHRISTMAS_HAT, WITCH_HAT, DEMON_HORNS, HALO, WINGS, DEMON_WINGS, ANGEL_WINGS, MINIME -> {
					String icon = this.cosmetic.slot() == Cosmetic.Slot.WINGS ? "wings" : this.cosmetic == Cosmetic.MINIME ? "pets" : "hats";
					int s = Math.clamp((pictureH - 8) / 16, 1, 3) * 16;
					Gui2D.blit(graphics, MistyClient.id("textures/gui/icons/" + icon + ".png"), cx - s / 2, y + (pictureH - s) / 2, 0.0F, 0.0F, s, s, 16, 16, 16, 16);
				}
				case ELYTRA -> {
				}
				case NONE -> {
					int s = Math.min(24, pictureH - 12);
					int top = y + (pictureH - s) / 2;
					for (int i = 0; i < s; i++) {
						graphics.fill(cx - s / 2 + i, top + i, cx - s / 2 + i + 2, top + i + 2, Ui.DIM);
						graphics.fill(cx + s / 2 - i - 2, top + i, cx + s / 2 - i, top + i + 2, Ui.DIM);
					}
				}
			}
			if (locked) {
				// a padlock in the corner
				int lx = x + w - 13;
				int ly = y + 3;
				graphics.fill(lx + 2, ly, lx + 8, ly + 1, Ui.MUTED);
				graphics.fill(lx + 1, ly + 1, lx + 2, ly + 4, Ui.MUTED);
				graphics.fill(lx + 8, ly + 1, lx + 9, ly + 4, Ui.MUTED);
				graphics.fill(lx, ly + 4, lx + 10, ly + 10, 0xFFFFC46B);
				graphics.fill(lx + 4, ly + 6, lx + 6, ly + 8, Ui.INK);
			}
			if (worn) {
				// a small check in the corner
				Ui.panel(graphics, x + w - 13, y + 3, 10, 10, Ui.FILL);
				graphics.text(font, "✔", x + w - 11, y + 4, Ui.INK, false);
			}

			float nameScale = Math.min(1.0F, (w - 6) / (float)font.width(this.getMessage()));
			Ui.centeredScaled(graphics, font, this.getMessage(), cx, y + h - 24, nameScale, worn ? 0xFFFFFFFF : Ui.TEXT, false);
			Component state = locked ? Component.translatable(this.cosmetic == Cosmetic.TEAM_CAPE ? "misty.wardrobe.locked.team" : this.cosmetic == Cosmetic.SHATTERED_CAPE ? "misty.wardrobe.locked.shattered" : "misty.wardrobe.locked")
				: worn ? Component.translatable("misty.wardrobe.equipped") : Component.translatable("misty.wardrobe.equip");
			Gui2D.push(graphics);
			Gui2D.translate(graphics, cx, y + h - 12);
			// "Join shatteredsmp.net" is longer than a narrow card
			float stateScale = Math.min(0.75F, (w - 6) / (float)font.width(state));
			Gui2D.scale(graphics, stateScale, stateScale);
			graphics.text(font, state, -font.width(state) / 2, 0, locked ? 0xFFFFC46B : worn ? Ui.ACCENT : Ui.DIM, false);
			Gui2D.pop(graphics);
		}

		/** Cloudly in the card: a pixel cloud, {@code px} screen pixels per cloud pixel. */
		private static void cloud(final GuiGraphicsExtractor graphics, final int cx, final int cy, final int px) {
			// rows of the cloud, from the top: start and length, in cloud pixels (16 wide)
			int[][] rows = {{6, 4}, {4, 8}, {3, 10}, {1, 14}, {0, 16}, {0, 16}, {1, 14}};
			for (int r = 0; r < rows.length; r++) {
				int color = r < 2 ? 0xFFFFFFFF : r < 5 ? 0xFFF1F6FF : 0xFFD6E2FF;
				graphics.fill(cx - 8 * px + rows[r][0] * px, cy - 4 * px + r * px, cx - 8 * px + (rows[r][0] + rows[r][1]) * px, cy - 4 * px + (r + 1) * px, color);
			}
		}

		@Override
		protected void updateWidgetNarration(final NarrationElementOutput output) {
			this.defaultButtonNarrationText(output);
		}
	}
}
