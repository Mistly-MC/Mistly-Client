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

import online.mistylauncher.client.compat.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.TranslatableComponent;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.features.AutoGG;
import org.jspecify.annotations.Nullable;

/**
 * Auto GG's gear: on or off, and what it says, typed (several messages with "|" between them:
 * one of them at random each game). Under it, the servers where it works.
 */
public final class AutoGGScreen extends MistyScreen {
	private static final int WIDTH = 300;
	private static final int ROW = 20;
	private static final int GAP = 4;
	private static final int PAD = 10;
	private static final int HEADER = 22;
	private static final int LINE = 11;

	private @Nullable EditBox field;

	public AutoGGScreen(final @Nullable Screen parent) {
		super(new TranslatableComponent("misty.module.settings", new TranslatableComponent("misty.option.autoGG")), parent);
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
	protected void init() {
		MistyConfig config = MistyClient.config();
		int x = this.frameX() + PAD;
		int inner = this.frameW() - 2 * PAD;
		MistyToggle toggle = new MistyToggle(x, this.frameY() + HEADER + PAD, inner, ROW, new TranslatableComponent("misty.option.autoGG"), () -> config.autoGG,
			value -> config.autoGG = value);
		online.mistylauncher.client.compat.Versions.tooltip(toggle, new TranslatableComponent("misty.option.autoGG.tip"));
		this.addButton(toggle);
		EditBox box = new EditBox(this.font, x + 1, this.fieldY() + 1, inner - 2, ROW - 2, I18n.get("misty.autoGG.label"));
		box.setMaxLength(512);
		box.setValue(config.autoGGMessage);
		box.setResponder(value -> config.autoGGMessage = value);
		this.addButton(box);
		this.field = box;
		this.addButton(new MistyButton(x, this.frameY() + this.frameH() - PAD - 18, inner, 18, new TranslatableComponent("gui.done"), this::onClose).primary());
	}

	@Override
	public void tick() {
		super.tick();
		if (this.field != null) {
			this.field.tick();
		}
	}

	@Override
	public void renderBackground(final GuiGraphics graphics, final int mouseX, final int mouseY, final float a) {
		super.renderBackground(graphics, mouseX, mouseY, a);
		int fx = this.frameX();
		int fy = this.frameY();
		int fw = this.frameW();
		Ui.card(graphics, fx, fy, fw, this.frameH(), 0xF00B1120, 0x33FFFFFF);
		graphics.fill(fx + 1, fy + 1, fx + fw - 1, fy + HEADER, 0xFF111A30);
		graphics.fill(fx + 1, fy + HEADER, fx + fw - 1, fy + HEADER + 1, Ui.LINE);
	}

	@Override
	public void render(final int mouseX, final int mouseY, final float a) { GuiGraphics graphics = new GuiGraphics();
		super.render(mouseX, mouseY, a);
		int fx = this.frameX();
		int fy = this.frameY();
		int x = fx + PAD;
		Ui.logo(graphics, fx + 8, fy + 4, 14);
		graphics.drawString(this.font, this.title, fx + 26, fy + (HEADER - 8) / 2, Ui.TEXT, false);
		int y = this.fieldY();
		graphics.drawString(this.font, new TranslatableComponent("misty.autoGG.label"), x, y - LINE + 1, Ui.MUTED, false);
		// what will be said
		graphics.drawString(this.font, new TranslatableComponent("misty.autoGG.says", String.join(", ", AutoGG.messages(MistyClient.config().autoGGMessage))), x,
			y + ROW + 3, 0xFF7BE08A, false);
		int ty = y + ROW + GAP + LINE;
		for (String line : this.font.split(I18n.get("misty.autoGG.servers"), this.frameW() - 2 * PAD)) {
			graphics.drawString(this.font, new net.minecraft.network.chat.TextComponent(line), x, ty, Ui.MUTED, false);
			ty += LINE - 1;
		}
	}

	@Override
	public void removed() {
		MistyClient.config().save();
	}
}
