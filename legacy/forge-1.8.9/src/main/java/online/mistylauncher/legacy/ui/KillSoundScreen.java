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

import java.io.IOException;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.features.KillSounds;
import org.lwjgl.input.Keyboard;

/**
 * The kill sound's gear, as in the Fabric versions: the ting for players and for mobs, and the
 * sound itself, typed: a game sound's identifier (the wiki's list one click away) or the name of
 * an .ogg file of the sounds folder. The line under the field tells whether the game knows it.
 */
public final class KillSoundScreen extends MistyScreen {
	private static final int WIDTH = 300;
	private static final int ROW = 20;
	private static final int GAP = 4;
	private static final int PAD = 10;
	private static final int HEADER = 22;
	private static final int LINE = 11;
	private static final int TEST = 56;

	private GuiTextField field;

	public KillSoundScreen(final GuiScreen parent) {
		super(parent);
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

	private int fieldW() {
		return this.frameW() - 2 * PAD - TEST - GAP;
	}

	@Override
	public void initGui() {
		this.buttonList.clear();
		Keyboard.enableRepeatEvents(true);
		final Config config = Config.get();
		int x = this.frameX() + PAD;
		int inner = this.frameW() - 2 * PAD;
		int y = this.frameY() + HEADER + PAD;
		this.add(new MistyToggle(x, y, inner, ROW, I18n.format("misty.option.killSoundPlayers"), new MistyToggle.Value() {
			@Override
			public boolean get() {
				return config.killSoundPlayers;
			}

			@Override
			public void set(final boolean value) {
				config.killSoundPlayers = value;
			}
		}).tooltip(I18n.format("misty.option.killSoundPlayers.tip")));
		y += ROW + GAP;
		this.add(new MistyToggle(x, y, inner, ROW, I18n.format("misty.option.killSoundMobs"), new MistyToggle.Value() {
			@Override
			public boolean get() {
				return config.killSoundMobs;
			}

			@Override
			public void set(final boolean value) {
				config.killSoundMobs = value;
			}
		}).tooltip(I18n.format("misty.option.killSoundMobs.tip")));
		y = this.fieldY();
		// the text is written over a Mistly card (drawn under it), not the game's black box
		this.field = new GuiTextField(0, Ui.font(), x + 6, y + 6, this.fieldW() - 12, ROW - 8);
		this.field.setEnableBackgroundDrawing(false);
		this.field.setMaxStringLength(128);
		this.field.setText(config.killSoundChoice);
		this.field.setFocused(true);
		this.add(new MistyButton(x + inner - TEST, y, TEST, ROW, I18n.format("misty.killSound.test"), new Runnable() {
			@Override
			public void run() {
				KillSounds.play(config.killSoundChoice);
			}
		}).tooltip(I18n.format("misty.killSound.input.tip")));
		y += ROW + GAP + LINE + GAP;
		int half = (inner - GAP) / 2;
		this.add(new MistyButton(x, y, half, ROW, I18n.format("misty.killSound.wiki"), new Runnable() {
			@Override
			public void run() {
				KillSounds.openWiki();
			}
		}));
		this.add(new MistyButton(x + half + GAP, y, inner - half - GAP, ROW, I18n.format("misty.killSound.folder"), new Runnable() {
			@Override
			public void run() {
				KillSounds.openFolder();
			}
		}));
		y += ROW + GAP + LINE;
		this.add(new MistyButton(x, y + PAD - GAP, inner, 18, I18n.format("gui.done"), new Runnable() {
			@Override
			public void run() {
				KillSoundScreen.this.mc.displayGuiScreen(KillSoundScreen.this.parent);
			}
		}).primary());
	}

	@Override
	public void updateScreen() {
		super.updateScreen();
		if (this.field != null) {
			this.field.updateCursorCounter();
		}
	}

	@Override
	protected void keyTyped(final char typed, final int key) throws IOException {
		if (key != Keyboard.KEY_ESCAPE && this.field != null && this.field.textboxKeyTyped(typed, key)) {
			Config.get().killSoundChoice = this.field.getText().trim();
			return;
		}
		super.keyTyped(typed, key);
	}

	@Override
	protected void mouseClicked(final int mouseX, final int mouseY, final int button) throws IOException {
		super.mouseClicked(mouseX, mouseY, button);
		if (this.field != null) {
			this.field.mouseClicked(mouseX, mouseY, button);
			this.field.setFocused(true);
		}
	}

	@Override
	protected void drawUnder(final int mouseX, final int mouseY) {
		int fx = this.frameX();
		int fy = this.frameY();
		int fw = this.frameW();
		Ui.card(fx, fy, fw, this.frameH(), 0xF00B1120, 0x33FFFFFF);
		Ui.fill(fx + 1, fy + 1, fx + fw - 1, fy + HEADER, 0xFF111A30);
		Ui.fill(fx + 1, fy + HEADER, fx + fw - 1, fy + HEADER + 1, Ui.LINE);
		Ui.logo(fx + 8, fy + 4, 14);
		Ui.text(I18n.format("misty.module.settings", I18n.format("misty.option.killSound")), fx + 26, fy + (HEADER - 8) / 2, Ui.TEXT);
		int x = fx + PAD;
		int y = this.fieldY();
		Ui.text(I18n.format("misty.killSound.label"), x, y - LINE + 1, Ui.MUTED);
		Ui.card(x, y, this.fieldW(), ROW, 0xFF0B1120, 0x33FFFFFF);
		// what the game makes of what is typed
		KillSounds.Kind kind = KillSounds.kind(Config.get().killSoundChoice);
		int color = kind == KillSounds.Kind.SOUND || kind == KillSounds.Kind.FILE ? 0xFF7BE08A : kind == KillSounds.Kind.UNKNOWN ? 0xFFFF7B7B : Ui.MUTED;
		Ui.text(I18n.format("misty.killSound." + kind.name().toLowerCase(java.util.Locale.ROOT)), x, y + ROW + 3, color);
		// where the player's sounds go
		Ui.text(I18n.format("misty.killSound.hint", "config/mistly-sounds"), x, y + 2 * (ROW + GAP) + LINE + GAP + 2, Ui.MUTED);
	}

	@Override
	protected void drawOver(final int mouseX, final int mouseY) {
		if (this.field != null) {
			this.field.drawTextBox();
		}
	}

	@Override
	public void onGuiClosed() {
		Keyboard.enableRepeatEvents(false);
		Config.save();
	}
}
