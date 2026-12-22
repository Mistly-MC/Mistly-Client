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
import online.mistylauncher.legacy.features.AutoGGServers;
import org.lwjgl.input.Keyboard;

/**
 * Auto GG's gear, as in the Fabric versions: on or off, and what it says, typed (several messages
 * with "|" between them: one of them at random each game). Under it, the servers where it works.
 */
public final class AutoGGScreen extends MistyScreen {
	private static final int WIDTH = 300;
	private static final int ROW = 20;
	private static final int GAP = 4;
	private static final int PAD = 10;
	private static final int HEADER = 22;
	private static final int LINE = 11;

	private GuiTextField field;

	public AutoGGScreen(final GuiScreen parent) {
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
		return HEADER + PAD + ROW + GAP + LINE + ROW + GAP + LINE + 3 * LINE + PAD + 18 + PAD;
	}

	private int frameX() {
		return (this.width - this.frameW()) / 2;
	}

	private int frameY() {
		return (this.height - this.frameH()) / 2;
	}

	private int fieldY() {
		return this.frameY() + HEADER + PAD + ROW + GAP + LINE;
	}

	@Override
	public void initGui() {
		this.buttonList.clear();
		Keyboard.enableRepeatEvents(true);
		final Config config = Config.get();
		int x = this.frameX() + PAD;
		int inner = this.frameW() - 2 * PAD;
		this.add(new MistyToggle(x, this.frameY() + HEADER + PAD, inner, ROW, I18n.format("misty.option.autoGG"), new MistyToggle.Value() {
			@Override
			public boolean get() {
				return config.autoGG;
			}

			@Override
			public void set(final boolean value) {
				config.autoGG = value;
			}
		}).tooltip(I18n.format("misty.option.autoGG.tip")));
		// the text is written over a Mistly card (drawn under it), not the game's black box
		this.field = new GuiTextField(0, Ui.font(), x + 6, this.fieldY() + 6, inner - 12, ROW - 8);
		this.field.setEnableBackgroundDrawing(false);
		this.field.setMaxStringLength(256);
		this.field.setText(config.autoGGMessage);
		this.field.setFocused(true);
		this.add(new MistyButton(x, this.frameY() + this.frameH() - PAD - 18, inner, 18, I18n.format("gui.done"), new Runnable() {
			@Override
			public void run() {
				AutoGGScreen.this.mc.displayGuiScreen(AutoGGScreen.this.parent);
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
			Config.get().autoGGMessage = this.field.getText();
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
		Ui.text(I18n.format("misty.module.settings", I18n.format("misty.option.autoGG")), fx + 26, fy + (HEADER - 8) / 2, Ui.TEXT);
		int x = fx + PAD;
		int y = this.fieldY();
		Ui.text(I18n.format("misty.autoGG.label"), x, y - LINE + 1, Ui.MUTED);
		Ui.card(x, y, fw - 2 * PAD, ROW, 0xFF0B1120, 0x33FFFFFF);
		// what will be said
		StringBuilder says = new StringBuilder();
		for (String message : AutoGGServers.messages(Config.get().autoGGMessage)) {
			says.append(says.length() == 0 ? "" : ", ").append(message);
		}
		Ui.text(I18n.format("misty.autoGG.says", says.toString()), x, y + ROW + 3, 0xFF7BE08A);
		int ty = y + ROW + GAP + LINE;
		for (Object line : Ui.font().listFormattedStringToWidth(I18n.format("misty.autoGG.servers"), fw - 2 * PAD)) {
			Ui.text((String)line, x, ty, Ui.MUTED);
			ty += LINE - 1;
		}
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
