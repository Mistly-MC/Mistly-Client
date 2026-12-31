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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.ResourceLocation;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Pixels;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.view.Option;
import online.mistylauncher.client.view.WardrobeView;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.Keys;
import online.mistylauncher.legacy.compat.GlStateManager;
import online.mistylauncher.legacy.compat.Painter;
import online.mistylauncher.legacy.compat.Pictures;
import online.mistylauncher.legacy.features.Allowed;
import online.mistylauncher.legacy.features.CosmeticPictures;
import online.mistylauncher.legacy.features.Emotes;
import online.mistylauncher.legacy.features.Extras;
import online.mistylauncher.legacy.features.MinimeSkin;
import online.mistylauncher.legacy.features.OfficialCapes;
import online.mistylauncher.legacy.features.OptiFineCape;
import online.mistylauncher.legacy.features.Outfit;
import online.mistylauncher.legacy.net.MistyNetwork;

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
	private static final List<String> TABS = Arrays.asList("CAPES", "HATS", "WINGS", "PETS", "EMOTES");

	/** Where the cosmetics are worn, and those that are worn there. */
	private static final String[] SLOTS = {Extras.BACK, Extras.HAT, Extras.WINGS_SLOT, Extras.PET};
	private static final int BACK = 0;
	private static final int HEAD = 1;
	private static final int ON_BACK = 2;
	private static final int PET = 3;
	private static final String[][] ALL = {
		{Outfit.NONE, Outfit.CAPE, Outfit.EARLY_CAPE, Outfit.TEAM_CAPE, Outfit.SHATTERED_CAPE},
		{Outfit.NONE, Outfit.CLOUDLY, Extras.BUNNY, Extras.CHRISTMAS_HAT, Extras.WITCH_HAT, Extras.DEMON_HORNS, Extras.HALO, Extras.DARK_SHADES},
		{Outfit.NONE, Extras.WINGS, Extras.DEMON_WINGS, Extras.ANGEL_WINGS},
		{Outfit.NONE, Extras.MINIME},
	};

	private final PlayerPreview you = new PlayerPreview();
	/** What you wear, looked at once a frame: by the place where it is worn. */
	private final String[] worn = new String[SLOTS.length];
	private boolean hasYou;
	/** What this account may wear, as it was put in the view: Mistly's network may tell later. */
	private int allowed;
	private String minime = "";
	private int typed;

	private final WardrobeView.Host host = new WardrobeView.Host() {
		@Override
		public void face(final float x, final float y, final float size) {
			SelfSkin.face(x, y, size);
		}

		@Override
		public void player(final float left, final float top, final float right, final float bottom, final float feetY, final float down) {
			if (!WardrobeScreen.this.hasYou) {
				// from the next frame on: the menu behind still had you in this one
				WardrobeScreen.this.hasYou = true;
				return;
			}
			WardrobeScreen.this.you.draw(left, top, right, bottom, feetY, down, WardrobeScreen.this.lookX, WardrobeScreen.this.lookY);
		}
	};
	/** Where the mouse is, in pixels: you look at it. */
	private float lookX;
	private float lookY;

	public WardrobeScreen(final GuiScreen parent) {
		super(parent, VIEW);
	}

	/** The game's textures were loaded again: so are the pictures. */
	public static void reloaded() {
		VIEW.sprites.forget();
	}

	@Override
	protected boolean hasYou() {
		return this.hasYou;
	}

	@Override
	protected void draw(final Canvas canvas, final float time, final float mouseX, final float mouseY) {
		for (int i = 0; i < SLOTS.length; i++) {
			this.worn[i] = Extras.worn(SLOTS[i]);
		}
		this.lookX = canvas.pixelX(mouseX);
		this.lookY = canvas.pixelY(mouseY);
		VIEW.draw(canvas, this.host, time, mouseX, mouseY);
	}

	// ── you, turned with the mouse ──

	@Override
	protected void mouseClicked(final int mouseX, final int mouseY, final int button) {
		if (button == 0 && !this.spots.click()) {
			this.you.press(mouseX, mouseY);
		}
	}

	@Override
	protected void mouseClickMove(final int mouseX, final int mouseY, final int button, final long since) {
		this.you.drag(mouseX, mouseY);
	}

	@Override
	protected void mouseMovedOrUp(final int mouseX, final int mouseY, final int button) {
		// it also comes with each move of the mouse, with -1
		if (button < 0) {
			return;
		}
		this.you.release();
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

	/** Mojang listed the official capes, or the site told what this account may wear. */
	private void again() {
		this.put();
		VIEW.refresh();
	}

	private void put() {
		if (Outfit.EARLY_CAPE.equals(Outfit.back()) && !Config.get().earlyCape) {
			// the launcher put it on: it is this account's
			Config.get().earlyCape = true;
		}
		Config config = Config.get();
		this.allowed = allowed();
		WardrobeView.Words words = new WardrobeView.Words();
		words.title = text("misty.wardrobe.title");
		words.back = text("gui.back");
		words.wear = text("misty.wardrobe.equip");
		words.worn = text("misty.wardrobe.equipped");
		words.name = SelfSkin.name();
		VIEW.clear(words, this::back, this::changed);

		WardrobeView.Rack capes = this.rack("misty.wardrobe.capes").items(this.items(BACK)).title(text("misty.wardrobe.official"));
		if (OfficialCapes.capes().isEmpty()) {
			String why = text("misty.wardrobe.official." + (OfficialCapes.loading() ? "loading" : OfficialCapes.failed() ? "failed" : "empty"));
			capes.add(Option.note(() -> why));
		} else {
			String restart = text("misty.wardrobe.official.restart");
			capes.small(this.official()).add(Option.note(() -> OfficialCapes.pending() ? restart : ""));
		}

		if (OptiFineCape.installed()) {
			String world = text("misty.wardrobe.optifine.world");
			capes.title(text("misty.wardrobe.optifine"))
				.add(Option.toggle(text("misty.wardrobe.optifine.show"), () -> Config.get().optifineCape, on -> {
					Config.get().optifineCape = on;
					Config.save();
				}).tip(text("misty.wardrobe.optifine.tip")))
				.add(Option.note(() -> Config.get().optifineCape && net.minecraft.client.Minecraft.getMinecraft().theWorld == null ? world : ""));
		}

		this.rack("misty.wardrobe.hats").items(this.items(HEAD));

		IntSupplier[] colors = new IntSupplier[Extras.TINTS.length];
		String[] names = new String[colors.length];
		for (int i = 0; i < colors.length; i++) {
			int color = Extras.SWATCHES[i];
			colors[i] = () -> color;
			names[i] = text("misty.wings.tint." + Extras.TINTS[i]);
		}
		this.rack("misty.wardrobe.wings").items(this.items(ON_BACK))
			.add(Option.colors(text("misty.wings.colour"), colors, names, WardrobeScreen::tint, i -> {
				Config.get().wingsTint = Extras.TINTS[i];
				Config.save();
			}).when(() -> !Extras.DEMON_WINGS.equals(this.worn[ON_BACK]) && !Extras.ANGEL_WINGS.equals(this.worn[ON_BACK])));

		this.minime = config.minimeSkin;
		this.rack("misty.wardrobe.pets").items(this.items(PET))
			.add(Option.choice(text("misty.wardrobe.shoulder"), new String[] {text("misty.wardrobe.shoulder.left"), text("misty.wardrobe.shoulder.right")},
				() -> Config.get().minimeRight ? 1 : 0, side -> {
					Config.get().minimeRight = side == 1;
					Config.save();
				}))
			.add(Option.text(text("misty.wardrobe.minimeSkin"), text("misty.wardrobe.minimeSkin.hint"), config.minimeSkin, 16, name -> {
				this.minime = name;
				this.typed = TYPING;
			}, null, null).tip(text("misty.wardrobe.minimeSkin.tip")));

		List<WardrobeView.Item> emotes = new ArrayList<>();
		for (int i = 0; i < Emotes.IDS.length; i++) {
			int emote = i;
			emotes.add(new WardrobeView.Item(Emotes.name(emote), Emotes.IDS[emote], null, () -> {
				Emotes.Playing playing = Emotes.playing();
				return playing != null && playing.emote == emote;
			}, () -> Emotes.preview(emote)).silent());
		}
		int key = Keys.EMOTES.getKeyCode();
		String wheel = key == 0 ? "" : I18n.format("misty.wardrobe.emotes.tip", GameSettings.getKeyDisplayString(key));
		VIEW.rack(text("misty.wardrobe.emotes")).items(emotes).add(Option.note(() -> wheel));
	}

	/** A tab of cosmetics; when they are all turned off, it says so. */
	private WardrobeView.Rack rack(final String name) {
		WardrobeView.Rack rack = VIEW.rack(text(name));
		if (!Config.get().cape) {
			String off = text("misty.wardrobe.off");
			rack.add(Option.note(() -> off));
		}
		return rack;
	}

	private List<WardrobeView.Item> items(final int slot) {
		List<WardrobeView.Item> items = new ArrayList<>();
		for (String cosmetic : ALL[slot]) {
			if (!Allowed.offered(cosmetic)) {
				continue;
			}
			boolean locked = locked(cosmetic);
			WardrobeView.Item item = new WardrobeView.Item(Outfit.name(cosmetic), "none", picture(slot, cosmetic, !locked),
				() -> cosmetic.equals(this.worn[slot]), () -> Extras.equip(SLOTS[slot], cosmetic));
			if (locked) {
				item.locked(text(Outfit.TEAM_CAPE.equals(cosmetic) ? "misty.wardrobe.locked.team"
					: Outfit.SHATTERED_CAPE.equals(cosmetic) ? "misty.wardrobe.locked.shattered" : "misty.wardrobe.locked"));
			}
			items.add(Extras.MINIME.equals(cosmetic) ? item.drawn(WardrobeScreen::minime) : item);
		}
		return items;
	}

	/** What shows it; null: an icon. {@code moves}: a cape that burns does. */
	private static Supplier<Sprites.Sprite> picture(final int slot, final String cosmetic, final boolean moves) {
		if (Outfit.NONE.equals(cosmetic) || slot == PET) {
			return null;
		}
		if (slot == BACK) {
			Sprites.Sprite[] cape = CosmeticPictures.cape(VIEW.sprites, PICTURE, cosmetic, moves);
			return cape.length == 1 ? () -> cape[0] : () -> cape[Outfit.frame()];
		}
		if (slot == HEAD) {
			Sprites.Sprite hat = CosmeticPictures.hat(VIEW.sprites, PICTURE, cosmetic);
			return () -> hat;
		}
		if (Extras.WINGS.equals(cosmetic)) {
			Sprites.Sprite[] wings = new Sprites.Sprite[Extras.TINTS.length];
			for (int i = 0; i < wings.length; i++) {
				wings[i] = CosmeticPictures.wings(VIEW.sprites, WINGS, Extras.TINTS[i]);
			}
			return () -> wings[tint()];
		}
		Sprites.Sprite wings = CosmeticPictures.wings(VIEW.sprites, WINGS, Extras.DEMON_WINGS.equals(cosmetic) ? Extras.DEMON : Extras.ANGEL);
		return () -> wings;
	}

	/** The colour of the mist wings, as its number. */
	private static int tint() {
		return Arrays.asList(Extras.TINTS).indexOf(Extras.tint(Config.get().wingsTint));
	}

	/** The capes of the account at Mojang's, "none" first. */
	private List<WardrobeView.Item> official() {
		List<WardrobeView.Item> items = new ArrayList<>();
		items.add(official(OfficialCapes.NONE, text("misty.wardrobe.official.none"), null));
		for (OfficialCapes.Cape cape : OfficialCapes.capes()) {
			Sprites.Sprite[] picture = new Sprites.Sprite[1];
			items.add(official(cape.id, cape.name, () -> {
				if (picture[0] == null) {
					Pixels texture = OfficialCapes.pixels(cape.id);
					picture[0] = texture == null ? null : CosmeticPictures.official(VIEW.small, WardrobeView.SMALL_PICTURE, cape.id, texture);
				}
				return picture[0];
			}));
		}
		return items;
	}

	private static WardrobeView.Item official(final String id, final String name, final Supplier<Sprites.Sprite> picture) {
		return new WardrobeView.Item(name, "none", picture, () -> id.equals(OfficialCapes.worn()), () -> {
			OfficialCapes.choose(id);
			// so would the OptiFine cape
			if (!id.equals(OfficialCapes.NONE) && Config.get().optifineCape && OptiFineCape.installed()) {
				Config.get().optifineCape = false;
				Config.save();
			}
			// a Mistly cape would hide it
			if (Outfit.mistlyCape(Outfit.back())) {
				Extras.equip(Extras.BACK, Outfit.NONE);
			}
		});
	}

	/**
	 * Not this account's (yet): the early player cape is for the accounts the Mistly site counts
	 * among the first players, and the site says which others it may wear.
	 */
	private static boolean locked(final String cosmetic) {
		return Outfit.EARLY_CAPE.equals(cosmetic) && !Config.get().earlyCape && !MistyNetwork.early() || !Allowed.has(cosmetic);
	}

	/** What is offered and what is locked, in one number. */
	private static int allowed() {
		int all = 1;
		for (String[] slot : ALL) {
			for (String cosmetic : slot) {
				all = all * 31 + (!Allowed.offered(cosmetic) ? 0 : locked(cosmetic) ? 1 : 2);
			}
		}
		return all;
	}

	private static String text(final String key) {
		return I18n.format(key);
	}

	/** Your Minime, from the front, in the skin it wears. */
	private static void minime(final float left, final float top, final float right, final float bottom) {
		String name = Config.get().minimeSkin;
		ResourceLocation other = MinimeSkin.texture(name);
		ResourceLocation texture = other != null ? other : SelfSkin.texture();
		int arm = (other != null ? MinimeSkin.slim(name) : SelfSkin.slim()) ? 3 : 4;
		// whole pixels: a skin is 16 of them wide and 32 tall
		int pixel = Math.max(1, Math.round((bottom - top) * 0.8F / 32.0F));
		int x = Math.round((left + right) / 2.0F) - 4 * pixel;
		int y = Math.round((top + bottom) / 2.0F) - 16 * pixel;
		float unit = 1.0F / Painter.pixels();
		GlStateManager.pushMatrix();
		GlStateManager.scale(unit, unit, 1.0F);
		// the skin, then what is over it
		for (int over = 0; over < 2; over++) {
			part(texture, x, y + 20 * pixel, 4, over * 16 + 20, 4, 12, pixel);
			part(texture, x + 4 * pixel, y + 20 * pixel, 20 - over * 16, 52, 4, 12, pixel);
			part(texture, x, y + 8 * pixel, 20, over * 16 + 20, 8, 12, pixel);
			part(texture, x - arm * pixel, y + 8 * pixel, 44, over * 16 + 20, arm, 12, pixel);
			part(texture, x + 8 * pixel, y + 8 * pixel, 36 + over * 16, 52, arm, 12, pixel);
			part(texture, x, y, 8 + over * 32, 8, 8, 8, pixel);
		}
		GlStateManager.popMatrix();
	}

	private static void part(final ResourceLocation texture, final int x, final int y, final int u, final int v, final int w, final int h, final int pixel) {
		Ui.blit(texture, x, y, u, v, w * pixel, h * pixel, w, h, 64, 64, 0xFFFFFFFF);
	}

	// ── while it is open ──

	@Override
	public void updateScreen() {
		if (this.typed > 0 && --this.typed == 0) {
			this.wearSkin();
		}
		if (OfficialCapes.changed() || allowed() != this.allowed) {
			this.again();
		}
	}

	/** The skin typed for the Minime: the other players see it too. */
	private void wearSkin() {
		String skin = MinimeSkin.clean(this.minime);
		if (!skin.equals(Config.get().minimeSkin)) {
			Config.get().minimeSkin = skin;
			Config.save();
		}
	}

	@Override
	public void onGuiClosed() {
		if (this.typed > 0) {
			this.typed = 0;
			this.wearSkin();
		}
		super.onGuiClosed();
	}

	/** The emote key opens the wheel over the wardrobe. */
	@Override
	protected void keyTyped(final char typed, final int key) {
		if (this.spots.writing() || !Emotes.menuKey(this, key)) {
			super.keyTyped(typed, key);
		}
	}
}
