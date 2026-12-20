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

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.features.KillSounds;
import org.jspecify.annotations.Nullable;

/**
 * The kill sound's gear: the ting for players and for mobs, and the sound itself, typed: a game
 * sound's identifier (the wiki's list one click away) or the name of an .ogg file of the sounds
 * folder. The line under the field tells whether the game knows it.
 */
public final class KillSoundScreen extends MistyScreen {
	private static final int WIDTH = 300;
	private static final int ROW = 20;
	private static final int GAP = 4;
	private static final int PAD = 10;
	private static final int HEADER = 22;
	private static final int LINE = 11;
	private static final int TEST = 56;

	public KillSoundScreen(final @Nullable Screen parent) {
		super(Component.translatable("misty.module.settings", Component.translatable("misty.option.killSound")), parent);
	}

	@Override
	protected float veil() {
		return 0.55F;
	}

	private int frameW() {
		return Math.min(this.width - 20, WIDTH);
	}

	private int frameH() {
		return HEADER + PAD + 2 * (ROW + GAP) + LINE + (ROW + GAP) + LINE + GAP + (ROW + GAP) + LINE + PAD + 18 + PAD;
	}

	private int frameX() {
		return (this.width - this.frameW()) / 2;
	}

	private int frameY() {
		return (this.height - this.frameH()) / 2;
	}

	/** Where the field is: under the switches and its label. */
	private int fieldY() {
		return this.frameY() + HEADER + PAD + 2 * (ROW + GAP) + LINE;
	}

	@Override
	protected void init() {
		MistyConfig config = MistyClient.config();
		int x = this.frameX() + PAD;
		int inner = this.frameW() - 2 * PAD;
		int y = this.frameY() + HEADER + PAD;
		this.toggle(x, y, inner, "killSoundPlayers", () -> config.killSoundPlayers, value -> config.killSoundPlayers = value);
		y += ROW + GAP;
		this.toggle(x, y, inner, "killSoundMobs", () -> config.killSoundMobs, value -> config.killSoundMobs = value);
		y = this.fieldY();
		EditBox field = new EditBox(this.font, x + 1, y + 1, inner - TEST - GAP - 2, ROW - 2, Component.translatable("misty.killSound.label"));
		field.setMaxLength(128);
		field.setValue(config.killSoundChoice);
		field.setResponder(value -> config.killSoundChoice = value.trim());
		online.mistylauncher.client.compat.Versions.tooltip(field, Component.translatable("misty.killSound.input.tip"));
		this.addRenderableWidget(field);
		this.addRenderableWidget(new MistyButton(x + inner - TEST, y, TEST, ROW, Component.translatable("misty.killSound.test"), () -> KillSounds.play(config.killSoundChoice)));
		y += ROW + GAP + LINE + GAP;
		int half = (inner - GAP) / 2;
		this.addRenderableWidget(new MistyButton(x, y, half, ROW, Component.translatable("misty.killSound.wiki"), KillSounds::openWiki));
		this.addRenderableWidget(new MistyButton(x + half + GAP, y, inner - half - GAP, ROW, Component.translatable("misty.killSound.folder"), KillSounds::openFolder));
		y += ROW + GAP + LINE;
		this.addRenderableWidget(new MistyButton(x, y + PAD - GAP, inner, 18, CommonComponents.GUI_DONE, this::onClose).primary());
	}

	private void toggle(final int x, final int y, final int width, final String key, final BooleanSupplier value, final Consumer<Boolean> change) {
		MistyToggle toggle = new MistyToggle(x, y, width, ROW, Component.translatable("misty.option." + key), value, change);
		online.mistylauncher.client.compat.Versions.tooltip(toggle, Component.translatable("misty.option." + key + ".tip"));
		this.addRenderableWidget(toggle);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		int fx = this.frameX();
		int fy = this.frameY();
		int fw = this.frameW();
		Ui.card(graphics, fx, fy, fw, this.frameH(), 0xF00B1120, 0x33FFFFFF);
		graphics.fill(fx + 1, fy + 1, fx + fw - 1, fy + HEADER, 0xFF111A30);
		graphics.fill(fx + 1, fy + HEADER, fx + fw - 1, fy + HEADER + 1, Ui.LINE);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		int fx = this.frameX();
		int fy = this.frameY();
		int x = fx + PAD;
		Ui.logo(graphics, fx + 8, fy + 4, 14);
		graphics.text(this.font, this.title, fx + 26, fy + (HEADER - 8) / 2, Ui.TEXT, false);
		int y = this.fieldY();
		graphics.text(this.font, Component.translatable("misty.killSound.label"), x, y - LINE + 1, Ui.MUTED, false);
		// what the game makes of what is typed
		KillSounds.Kind kind = KillSounds.kind(MistyClient.config().killSoundChoice);
		int color = switch (kind) {
			case SOUND, FILE -> 0xFF7BE08A;
			case UNKNOWN -> 0xFFFF7B7B;
			default -> Ui.MUTED;
		};
		graphics.text(this.font, Component.translatable("misty.killSound." + kind.name().toLowerCase(java.util.Locale.ROOT)), x, y + ROW + 3, color, false);
		// where the player's sounds go
		graphics.text(this.font, Component.translatable("misty.killSound.hint", "config/mistly-sounds"), x, y + 2 * (ROW + GAP) + LINE + GAP + 2, Ui.MUTED, false);
	}

	@Override
	public void removed() {
		MistyClient.config().save();
	}
}
