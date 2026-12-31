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
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.Gui2D;
import online.mistylauncher.client.compat.Painter;
import online.mistylauncher.client.compat.Pictures;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.cosmetics.Allowed;
import online.mistylauncher.client.cosmetics.Cosmetic;
import online.mistylauncher.client.cosmetics.CosmeticPictures;
import online.mistylauncher.client.cosmetics.Cosmetics;
import online.mistylauncher.client.cosmetics.Extras;
import online.mistylauncher.client.cosmetics.MinimeSkin;
import online.mistylauncher.client.cosmetics.OfficialCapes;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Pixels;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.features.Emotes;
import online.mistylauncher.client.net.MistyNetwork;
import online.mistylauncher.client.view.Option;
import online.mistylauncher.client.view.WardrobeView;
import org.jspecify.annotations.Nullable;

/**
 * The wardrobe ({@link WardrobeView}): the cosmetics by kind, and you in 3D in what you wear (drag to
 * turn). A click equips at once: the preview, the game and the other Mistly players see it, and the
 * launcher keeps it.
 */
public final class WardrobeScreen extends ViewScreen {
	private static final WardrobeView VIEW = new WardrobeView(Pictures::open);
	private static final float PICTURE = WardrobeView.PICTURE;
	/** The wings are twice as wide as they are high: their picture may be as wide as its card. */
	private static final float WINGS = PICTURE * 1.45F;
	/** The Minime's skin is looked for this long after the last letter typed, in ticks: Mojang is not asked for each of them. */
	private static final int TYPING = 12;
	/** The tabs, for {@code -Dmisty.debug.category=HATS} (or PETS…), which opens on that one. */
	private static final List<String> TABS = List.of("CAPES", "HATS", "WINGS", "PETS", "EMOTES");

	private static final Cosmetic.Slot[] SLOTS = Cosmetic.Slot.values();

	private final PlayerPreview you = new PlayerPreview();
	/** What you wear, looked at once a frame: by the place where it is worn. */
	private final Cosmetic[] worn = new Cosmetic[SLOTS.length];
	private boolean hasYou;
	/** What this account may wear, as it was put in the view: Mistly's network may tell later. */
	private int allowed;
	private String minime = "";
	private int typed;

	private final WardrobeView.Host host = new WardrobeView.Host() {
		@Override
		public void face(final float x, final float y, final float size) {
			PlayerPreview.face(Painter.graphics(), x, y, size);
		}

		@Override
		public void player(final float left, final float top, final float right, final float bottom, final float feetY, final float down) {
			if (!WardrobeScreen.this.hasYou) {
				// from the next frame on: the menu behind still had you in this one
				WardrobeScreen.this.hasYou = true;
				return;
			}
			WardrobeScreen.this.you.draw(Painter.graphics(), Extras.outfit(), left, top, right, bottom, feetY, down, WardrobeScreen.this.lookX, WardrobeScreen.this.lookY);
		}
	};
	/** Where the mouse is, in pixels: you look at it. */
	private float lookX;
	private float lookY;

	public WardrobeScreen(final @Nullable Screen parent) {
		super(Component.translatable("misty.wardrobe.title"), parent, VIEW);
	}

	/** The game's textures were loaded again: so are the pictures. */
	public static void reloaded() {
		VIEW.sprites.forget();
	}

	@Override
	protected void init() {
		super.init();
		this.addRenderableWidget(this.you);
	}

	@Override
	protected boolean hasYou() {
		return this.hasYou;
	}

	@Override
	protected void draw(final Canvas canvas, final float time, final float mouseX, final float mouseY) {
		for (Cosmetic.Slot slot : SLOTS) {
			this.worn[slot.ordinal()] = Extras.worn(slot);
		}
		this.lookX = canvas.pixelX(mouseX);
		this.lookY = canvas.pixelY(mouseY);
		VIEW.draw(canvas, this.host, time, mouseX, mouseY);
	}

	// ── what is in it ──

	@Override
	protected void fill() {
		OfficialCapes.load();
		this.put();
		VIEW.enter();
		int tab = TABS.indexOf(System.getProperty("misty.debug.category", ""));
		if (tab >= 0) {
			VIEW.go(tab);
		}
	}

	/** Mojang listed the official capes. */
	public void capesChanged() {
		this.put();
		VIEW.refresh();
	}

	private void put() {
		MistyConfig config = MistyClient.config();
		this.allowed = allowed();
		WardrobeView.Words words = new WardrobeView.Words();
		words.title = text("misty.wardrobe.title");
		words.back = text("gui.back");
		words.wear = text("misty.wardrobe.equip");
		words.worn = text("misty.wardrobe.equipped");
		words.name = Minecraft.getInstance().getUser().getName();
		VIEW.clear(words, this::onClose, this::changed);

		WardrobeView.Rack capes = this.rack("misty.wardrobe.capes").items(this.items(Cosmetic.Slot.BACK,
			Cosmetic.NONE, Cosmetic.CAPE, Cosmetic.EARLY_CAPE, Cosmetic.TEAM_CAPE, Cosmetic.SHATTERED_CAPE)).title(text("misty.wardrobe.official"));
		if (OfficialCapes.capes().isEmpty()) {
			String why = OfficialCapes.loading() ? "loading" : OfficialCapes.failed() ? "failed" : "empty";
			capes.add(Option.note(() -> text("misty.wardrobe.official." + why)));
		} else {
			String restart = text("misty.wardrobe.official.restart");
			capes.small(this.official()).add(Option.note(() -> OfficialCapes.pending() ? restart : ""));
		}

		this.rack("misty.wardrobe.hats").items(this.items(Cosmetic.Slot.HAT,
			Cosmetic.NONE, Cosmetic.CLOUDLY, Cosmetic.BUNNY, Cosmetic.CHRISTMAS_HAT, Cosmetic.WITCH_HAT, Cosmetic.DEMON_HORNS, Cosmetic.HALO, Cosmetic.DARK_SHADES));

		IntSupplier[] colors = new IntSupplier[Extras.TINTS.length];
		String[] names = new String[colors.length];
		for (int i = 0; i < colors.length; i++) {
			int color = Extras.SWATCHES[i];
			colors[i] = () -> color;
			names[i] = text("misty.wings.tint." + Extras.TINTS[i]);
		}
		this.rack("misty.wardrobe.wings").items(this.items(Cosmetic.Slot.WINGS, Cosmetic.NONE, Cosmetic.WINGS, Cosmetic.DEMON_WINGS, Cosmetic.ANGEL_WINGS))
			.add(Option.colors(text("misty.wings.colour"), colors, names, WardrobeScreen::tint, i -> {
				config.wingsTint = Extras.TINTS[i];
				Extras.changed();
			}).when(() -> {
				Cosmetic wings = this.worn[Cosmetic.Slot.WINGS.ordinal()];
				return wings != Cosmetic.DEMON_WINGS && wings != Cosmetic.ANGEL_WINGS;
			}));

		this.minime = config.minimeSkin;
		this.rack("misty.wardrobe.pets").items(this.items(Cosmetic.Slot.PET, Cosmetic.NONE, Cosmetic.MINIME))
			.add(Option.choice(text("misty.wardrobe.shoulder"), new String[] {text("misty.wardrobe.shoulder.left"), text("misty.wardrobe.shoulder.right")},
				() -> config.minimeRight ? 1 : 0, side -> {
					config.minimeRight = side == 1;
					Extras.changed();
				}))
			.add(Option.text(text("misty.wardrobe.minimeSkin"), text("misty.wardrobe.minimeSkin.hint"), config.minimeSkin, 16, name -> {
				this.minime = name;
				this.typed = TYPING;
			}, null, null).tip(text("misty.wardrobe.minimeSkin.tip")));

		List<WardrobeView.Item> emotes = new ArrayList<>();
		for (Emotes.Emote emote : Emotes.ALL) {
			if (!Emotes.forTwo(emote)) {
				emotes.add(new WardrobeView.Item(emote.name().getString(), emote.id(), null, () -> {
					Emotes.Playing playing = Emotes.playing();
					return playing != null && playing.emote() == emote;
				}, () -> Emotes.preview(emote)).silent());
			}
		}
		var key = Emotes.key();
		String wheel = key == null || key.isUnbound() ? "" : Component.translatable("misty.wardrobe.emotes.tip", Versions.keyName(key)).getString();
		VIEW.rack(text("misty.wardrobe.emotes")).items(emotes).add(Option.note(() -> wheel));
	}

	/** A tab of cosmetics; when they are all turned off, it says so. */
	private WardrobeView.Rack rack(final String name) {
		WardrobeView.Rack rack = VIEW.rack(text(name));
		if (!MistyClient.config().cosmetics) {
			rack.add(Option.note(() -> text("misty.wardrobe.off")));
		}
		return rack;
	}

	private List<WardrobeView.Item> items(final Cosmetic.Slot slot, final Cosmetic... all) {
		List<WardrobeView.Item> items = new ArrayList<>();
		for (Cosmetic cosmetic : all) {
			if (!Allowed.offered(cosmetic)) {
				continue;
			}
			boolean locked = locked(cosmetic);
			WardrobeView.Item item = new WardrobeView.Item(text("misty.cosmetic." + (cosmetic == Cosmetic.NONE ? "none" : cosmetic.id())), "none", picture(slot, cosmetic, !locked),
				() -> this.worn[slot.ordinal()] == cosmetic, () -> Extras.equip(slot, cosmetic));
			if (locked) {
				item.locked(text(switch (cosmetic) {
					case TEAM_CAPE -> "misty.wardrobe.locked.team";
					case SHATTERED_CAPE -> "misty.wardrobe.locked.shattered";
					default -> "misty.wardrobe.locked";
				}));
			}
			items.add(cosmetic == Cosmetic.MINIME ? item.drawn(WardrobeScreen::minime) : item);
		}
		return items;
	}

	/** What shows it; null: an icon. {@code moves}: a cape that burns does. */
	private static @Nullable Supplier<Sprites.Sprite> picture(final Cosmetic.Slot slot, final Cosmetic cosmetic, final boolean moves) {
		if (cosmetic == Cosmetic.NONE || slot == Cosmetic.Slot.PET) {
			return null;
		}
		if (slot == Cosmetic.Slot.BACK) {
			Sprites.Sprite[] cape = CosmeticPictures.cape(VIEW.sprites, PICTURE, cosmetic, moves);
			return cape.length == 1 ? () -> cape[0] : () -> cape[Cosmetics.frame()];
		}
		if (slot == Cosmetic.Slot.HAT) {
			Sprites.Sprite hat = CosmeticPictures.hat(VIEW.sprites, PICTURE, cosmetic);
			return () -> hat;
		}
		if (cosmetic == Cosmetic.WINGS) {
			Sprites.Sprite[] wings = new Sprites.Sprite[Extras.TINTS.length];
			for (int i = 0; i < wings.length; i++) {
				wings[i] = CosmeticPictures.wings(VIEW.sprites, WINGS, Extras.TINTS[i]);
			}
			return () -> wings[tint()];
		}
		Sprites.Sprite wings = CosmeticPictures.wings(VIEW.sprites, WINGS, cosmetic == Cosmetic.DEMON_WINGS ? Extras.DEMON : Extras.ANGEL);
		return () -> wings;
	}

	/** The colour of the mist wings, as its number. */
	private static int tint() {
		String tint = Extras.tint(MistyClient.config().wingsTint);
		for (int i = 0; i < Extras.TINTS.length; i++) {
			if (Extras.TINTS[i].equals(tint)) {
				return i;
			}
		}
		return 0;
	}

	/** The capes of the account at Mojang's, "none" first. */
	private List<WardrobeView.Item> official() {
		List<WardrobeView.Item> items = new ArrayList<>();
		items.add(official(OfficialCapes.NONE, text("misty.wardrobe.official.none"), null));
		for (OfficialCapes.Cape cape : OfficialCapes.capes()) {
			Sprites.Sprite[] picture = new Sprites.Sprite[1];
			items.add(official(cape.id(), cape.name(), () -> {
				if (picture[0] == null) {
					Pixels texture = OfficialCapes.pixels(cape.id());
					picture[0] = texture == null ? null : CosmeticPictures.official(VIEW.small, WardrobeView.SMALL_PICTURE, cape.id(), texture);
				}
				return picture[0];
			}));
		}
		return items;
	}

	private static WardrobeView.Item official(final String id, final String name, final @Nullable Supplier<Sprites.Sprite> picture) {
		return new WardrobeView.Item(name, "none", picture, () -> id.equals(OfficialCapes.worn()), () -> {
			OfficialCapes.choose(id);
			// a Mistly cape would hide it
			switch (Extras.worn(Cosmetic.Slot.BACK)) {
				case CAPE, EARLY_CAPE, TEAM_CAPE, SHATTERED_CAPE -> Extras.equip(Cosmetic.Slot.BACK, Cosmetic.NONE);
				default -> {
				}
			}
		});
	}

	/**
	 * Not this account's (yet): the early player cape is for the accounts the Mistly site counts
	 * among the first players, and the site says which others it may wear.
	 */
	private static boolean locked(final Cosmetic cosmetic) {
		return cosmetic == Cosmetic.EARLY_CAPE && !MistyNetwork.early() || !Allowed.has(cosmetic);
	}

	/** What is offered and what is locked, in one number. */
	private static int allowed() {
		int all = 1;
		for (Cosmetic cosmetic : Cosmetic.values()) {
			all = all * 31 + (!Allowed.offered(cosmetic) ? 0 : locked(cosmetic) ? 1 : 2);
		}
		return all;
	}

	private static String text(final String key) {
		return Component.translatable(key).getString();
	}

	/** Your Minime, from the front, in the skin it wears. */
	private static void minime(final float left, final float top, final float right, final float bottom) {
		GuiGraphicsExtractor graphics = Painter.graphics();
		PlayerSkin skin = MinimeSkin.skin(MistyClient.config().minimeSkin, PlayerPreview.skin());
		//? if >=1.21.9 {
		Identifier texture = skin.body().texturePath();
		//?} else {
		/*Identifier texture = skin.texture();
		*///?}
		int arm = "SLIM".equals(skin.model().name()) ? 3 : 4;
		// whole pixels: a skin is 16 of them wide and 32 tall
		int pixel = Math.max(1, Math.round((bottom - top) * 0.8F / 32.0F));
		int x = Math.round((left + right) / 2.0F) - 4 * pixel;
		int y = Math.round((top + bottom) / 2.0F) - 16 * pixel;
		float unit = (float)(1.0 / Minecraft.getInstance().getWindow().getGuiScale());
		Gui2D.push(graphics);
		Gui2D.scale(graphics, unit, unit);
		// the skin, then what is over it
		for (int over = 0; over < 2; over++) {
			part(graphics, texture, x, y + 20 * pixel, 4, over * 16 + 20, 4, 12, pixel);
			part(graphics, texture, x + 4 * pixel, y + 20 * pixel, 20 - over * 16, 52, 4, 12, pixel);
			part(graphics, texture, x, y + 8 * pixel, 20, over * 16 + 20, 8, 12, pixel);
			part(graphics, texture, x - arm * pixel, y + 8 * pixel, 44, over * 16 + 20, arm, 12, pixel);
			part(graphics, texture, x + 8 * pixel, y + 8 * pixel, 36 + over * 16, 52, arm, 12, pixel);
			part(graphics, texture, x, y, 8 + over * 32, 8, 8, 8, pixel);
		}
		Gui2D.pop(graphics);
	}

	private static void part(final GuiGraphicsExtractor graphics, final Identifier texture, final int x, final int y, final int u, final int v, final int w, final int h, final int pixel) {
		Gui2D.blit(graphics, texture, x, y, u, v, w * pixel, h * pixel, w, h, 64, 64);
	}

	// ── while it is open ──

	@Override
	public void tick() {
		super.tick();
		if (this.typed > 0 && --this.typed == 0) {
			this.wearSkin();
		}
		if (allowed() != this.allowed) {
			this.capesChanged();
		}
	}

	/** The skin typed for the Minime: the other players see it too. */
	private void wearSkin() {
		String skin = MinimeSkin.clean(this.minime);
		if (!skin.equals(MistyClient.config().minimeSkin)) {
			MistyClient.config().minimeSkin = skin;
			Extras.changed();
		}
	}

	@Override
	public void removed() {
		if (this.typed > 0) {
			this.typed = 0;
			this.wearSkin();
		}
		super.removed();
	}

	// the emote key opens the wheel over the wardrobe
	//? if >=1.21.9 {
	@Override
	public boolean keyPressed(final net.minecraft.client.input.KeyEvent event) {
		return !this.spots.writing() && Emotes.menuKey(this, event) || super.keyPressed(event);
	}
	//?} else {
	/*@Override
	public boolean keyPressed(final int keyCode, final int scanCode, final int modifiers) {
		return !this.spots.writing() && Emotes.menuKey(this, keyCode, scanCode) || super.keyPressed(keyCode, scanCode, modifiers);
	}
	*///?}
}
