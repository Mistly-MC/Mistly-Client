package online.mistylauncher.client.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.net.FriendMessage;
import online.mistylauncher.client.net.MistyNetwork;
import org.jspecify.annotations.Nullable;

/**
 * Answering a Mistly friend from the game (the reply key, R): their last message, a line to write
 * yours, then Send (or Enter). It goes through the Mistly network like the launcher's Friends page,
 * and the screen closes once it is sent.
 */
public final class FriendReplyScreen extends MistyScreen {
	private static final int WIDTH = 300;
	private static final int ROW = 18;
	private static final int GAP = 6;
	private static final int PAD = 10;
	private static final int HEADER = 22;
	private static final int LINE = 10;
	/** What went wrong, in red. */
	private static final int ERROR = 0xFFFF7A8A;

	private final FriendMessage message;
	/** What is written so far (kept when the window is resized). */
	private String draft = "";
	private boolean sending;
	private Component status = Component.empty();
	private int statusColor = Ui.DIM;
	private @Nullable MistyButton send;

	public FriendReplyScreen(final FriendMessage message, final @Nullable Screen parent) {
		super(Component.translatable("misty.friends.replyTitle", message.name()), parent);
		this.message = message;
	}

	@Override
	protected float veil() {
		return 0.55F;
	}

	private int frameW() {
		return Math.min(this.width - 20, WIDTH);
	}

	private int frameH() {
		return HEADER + PAD + LINE + GAP + ROW + GAP + LINE + GAP + 18 + PAD;
	}

	private int frameX() {
		return (this.width - this.frameW()) / 2;
	}

	private int frameY() {
		return (this.height - this.frameH()) / 2;
	}

	@Override
	protected void init() {
		int x = this.frameX() + PAD;
		int inner = this.frameW() - 2 * PAD;
		int y = this.frameY() + HEADER + PAD + LINE + GAP;
		EditBox box = new EditBox(this.font, x, y, inner, ROW, Component.translatable("misty.friends.replyHint"));
		box.setMaxLength(MistyNetwork.MAX_MESSAGE);
		box.setValue(this.draft);
		box.setResponder(value -> this.draft = value);
		//? if >=1.19.4 {
		box.setHint(Component.translatable("misty.friends.replyHint"));
		//?}
		this.addRenderableWidget(box);
		this.setInitialFocus(box);
		int buttons = y + ROW + GAP + LINE + GAP;
		int half = (inner - GAP) / 2;
		this.send = new MistyButton(x, buttons, half, 18, Component.translatable("misty.friends.send"), this::send).primary();
		this.send.active = !this.sending;
		this.addRenderableWidget(this.send);
		this.addRenderableWidget(new MistyButton(x + half + GAP, buttons, inner - half - GAP, 18, CommonComponents.GUI_CANCEL, this::onClose));
	}

	/** Sends what is written, once at a time; the answer says whether to close or what went wrong. */
	private void send() {
		if (this.sending || this.draft.strip().isEmpty()) {
			return;
		}
		this.sending = true;
		this.setStatus(Component.translatable("misty.friends.sending"), Ui.DIM);
		MistyNetwork.sendMessage(this.message.uuid(), this.draft, (result, wait) -> {
			this.sending = false;
			switch (result) {
				case SENT -> {
					Versions.toast(Component.translatable("misty.friends.title"), Component.translatable("misty.friends.sent", this.message.name()));
					this.onClose();
					return;
				}
				case REFUSED -> this.setStatus(Component.translatable("misty.friends.refused"), ERROR);
				case TOO_FAST -> this.setStatus(Component.translatable("misty.friends.tooFast", wait), ERROR);
				default -> this.setStatus(Component.translatable("misty.friends.failed"), ERROR);
			}
		});
	}

	private void setStatus(final Component text, final int color) {
		this.status = text;
		this.statusColor = color;
		if (this.send != null) {
			this.send.active = !this.sending;
		}
	}

	// Enter sends, as in the chat
	//? if >=1.21.9 {
	@Override
	public boolean keyPressed(final net.minecraft.client.input.KeyEvent event) {
		if (event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN || event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_NUMPADENTER) {
			this.send();
			return true;
		}
		return super.keyPressed(event);
	}
	//?} else {
	/*@Override
	public boolean keyPressed(final int keyCode, final int scanCode, final int modifiers) {
		if (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER || keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER) {
			this.send();
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}
	*///?}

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
		int inner = this.frameW() - 2 * PAD;
		Ui.logo(graphics, fx + 8, fy + 4, 14);
		graphics.text(this.font, this.title, fx + 26, fy + (HEADER - 8) / 2, Ui.TEXT, false);
		// their message, as the notification showed it
		String quoted = this.font.plainSubstrByWidth("« " + this.message.text() + " »", inner);
		graphics.text(this.font, Component.literal(quoted), x, fy + HEADER + PAD, Ui.MUTED, false);
		// sending, or what went wrong
		int statusY = fy + HEADER + PAD + LINE + GAP + ROW + GAP;
		graphics.text(this.font, this.status, x, statusY, this.statusColor, false);
	}
}
