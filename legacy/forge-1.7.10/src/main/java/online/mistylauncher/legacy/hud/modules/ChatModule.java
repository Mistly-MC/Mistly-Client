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

package online.mistylauncher.legacy.hud.modules;

import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ChatLine;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.resources.I18n;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.view.ChatSelection;
import online.mistylauncher.client.view.Preview;
import online.mistylauncher.client.view.View;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.compat.Painter;
import online.mistylauncher.legacy.hud.ChatLog;
import online.mistylauncher.legacy.hud.Hud;
import online.mistylauncher.legacy.hud.HudModule;
import online.mistylauncher.legacy.ui.Ui;
import org.lwjgl.input.Mouse;

/**
 * The game's chat, placed as the other modules are, and whose messages can be selected and copied. It
 * draws nothing in game: the game's own chat is moved (GuiNewChatMixin), and left alone as long as it
 * is at its first place, the game's.
 */
public final class ChatModule extends HudModule {
	private static final String SELECT = "select";
	/** The game leaves this much under it, for the hearts. */
	private static final int UNDER = 28;
	private static final int START = 2;
	/** The game's margins around the texts, at the chat's own size. */
	private static final int MARGINS = 6;
	private static final ChatSelection VIEW = new ChatSelection();
	private static ChatModule module;

	public ChatModule() {
		super("chat", new Config.Module(true, 6, 0, -UNDER));
		module = this;
	}

	// ── the game's options ──

	private static float scale() {
		return Minecraft.getMinecraft().gameSettings.chatScale;
	}

	private static int wide() {
		return chat().func_146228_f();
	}

	/** Its height, while one writes or not. */
	private static float high(final boolean open) {
		Minecraft minecraft = Minecraft.getMinecraft();
		return GuiNewChat.func_146243_b(open ? minecraft.gameSettings.chatHeightFocused : minecraft.gameSettings.chatHeightUnfocused) * scale();
	}

	/** The height the messages take while one writes: a few of them need no more room than they fill. */
	private static float open() {
		return Math.min((float)high(true), ((ChatLog)chat()).misty$lines().size() * 9.0F * scale());
	}

	private static GuiNewChat chat() {
		return Minecraft.getMinecraft().ingameGUI.getChatGUI();
	}

	// ── in game ──

	private static boolean on() {
		return module != null && module.state().enabled && Config.get().hud;
	}

	private static ScaledResolution screen() {
		Minecraft minecraft = Minecraft.getMinecraft();
		return new ScaledResolution(minecraft, minecraft.displayWidth, minecraft.displayHeight);
	}

	/** Once a frame, before the game draws its chat: finds where it goes. False: at the game's place. */
	public static boolean place() {
		Config.Module state = module == null ? null : module.state();
		if (state == null || !on() || state.anchor == 6 && state.x == 0 && state.y == -UNDER && state.scale == 1.0F) {
			VIEW.home();
			return false;
		}
		Minecraft minecraft = Minecraft.getMinecraft();
		ScaledResolution screen = screen();
		int height = screen.getScaledHeight();
		Hud.Bounds bounds = Hud.bounds(module, minecraft, screen.getScaledWidth(), height, false);
		int high = module.height(minecraft, false);
		VIEW.move(bounds.x, bounds.y, (float)bounds.height / high, high, minecraft.currentScreen instanceof GuiChat ? open() : 0.0F, height - UNDER, height);
		return true;
	}

	public static float size() {
		return VIEW.size;
	}

	public static float x() {
		return VIEW.x;
	}

	/** The game has already gone down to its place when it draws its chat. */
	public static float y() {
		return VIEW.y + (VIEW.size - 1.0F) * (screen().getScaledHeight() - 48);
	}

	/** Where the mouse would be with the chat at the game's place, in pixels of the window from its bottom left corner: what one clicks in it. */
	public static int gameX(final int x) {
		int pixels = screen().getScaleFactor();
		return (int)Math.round(VIEW.gameX((double)x / pixels) * pixels);
	}

	public static int gameY(final int y) {
		ScaledResolution screen = screen();
		int pixels = screen.getScaleFactor();
		double height = Minecraft.getMinecraft().displayHeight / (double)pixels;
		return (int)Math.round((height - VIEW.gameY(height - (double)y / pixels)) * pixels);
	}

	/** Over the chat while one writes: what is selected in it. */
	public static void draw(final GuiScreen screen, final GuiTextField input) {
		if (!on() || !module.setting(SELECT)) {
			return;
		}
		VIEW.lines(START, screen().getScaledHeight() - UNDER, scale(), 9.0F, wide());
		VIEW.draw(Painter.begin(), new Messages(input), screen, input.getText(), Painter.unit(), Painter.mouseX() * Painter.unit(), Painter.mouseY() * Painter.unit(),
			Mouse.isButtonDown(0), Mouse.isButtonDown(1), View.clock(), I18n.format("misty.chat.hint"), I18n.format("misty.chat.copied"));
		Painter.end();
	}

	/** Copies what is selected; false: nothing is, the key is for the line one writes. */
	public static boolean copy() {
		if (!on() || !module.setting(SELECT) || !VIEW.copy(new Messages(null))) {
			return false;
		}
		VIEW.copied(View.clock());
		return true;
	}

	/** One selects the line one writes. */
	public static void clear() {
		VIEW.clear();
	}

	private static final class Messages implements ChatSelection.Log {
		private final List<?> lines = ((ChatLog)chat()).misty$lines();
		private final GuiTextField input;

		Messages(final GuiTextField input) {
			this.input = input;
		}

		@Override
		public int size() {
			return this.lines.size();
		}

		@Override
		public int scroll() {
			return ((ChatLog)chat()).misty$scroll();
		}

		@Override
		public int page() {
			return chat().func_146232_i();
		}

		@Override
		public Object line(final int index) {
			return this.lines.get(index);
		}

		@Override
		public boolean goesOn(final int index) {
			if (index + 1 >= this.lines.size()) {
				return false;
			}
			// the game does not say it: it came with the one above, whose line had no room for its first word
			ChatLine line = (ChatLine)this.lines.get(index);
			ChatLine above = (ChatLine)this.lines.get(index + 1);
			if (line.getUpdatedCounter() != above.getUpdatedCounter() || line.getChatLineID() != above.getChatLineID()) {
				return false;
			}
			String text = this.text(line).trim();
			int word = text.indexOf(' ');
			return Ui.width(this.text(above)) + Ui.width(" " + (word < 0 ? text : text.substring(0, word))) > Math.floor(wide() / scale());
		}

		private static String written(final Object line) {
			return ((ChatLine)line).func_151461_a().getFormattedText();
		}

		@Override
		public String text(final Object line) {
			return written(line).replaceAll("\u00a7.", "");
		}

		@Override
		public float[] edges(final Object line) {
			String written = written(line);
			float[] edges = new float[this.text(line).length() + 1];
			int at = 0;
			for (int i = 0; i < written.length() && at < edges.length - 1; i++) {
				if (written.charAt(i) == '\u00a7') {
					i++;
				} else {
					edges[++at] = Ui.width(written.substring(0, i + 1));
				}
			}
			return edges;
		}

		@Override
		public void copy(final String text) {
			GuiScreen.setClipboardString(text);
		}

		@Override
		public void write(final String text) {
			this.input.setText(text);
		}
	}

	// ── in the editor ──

	@Override
	public List<Setting> settings() {
		return Collections.singletonList(new Setting(SELECT, true));
	}

	/** Never: the game draws it. */
	@Override
	public boolean available(final Minecraft minecraft) {
		return false;
	}

	@Override
	public int width(final Minecraft minecraft, final boolean preview) {
		return Math.round(wide() + MARGINS * scale());
	}

	@Override
	public int height(final Minecraft minecraft, final boolean preview) {
		return Math.round(high(false));
	}

	@Override
	public void draw(final Minecraft minecraft, final boolean preview) {
		int height = this.height(minecraft, preview);
		Ui.fill(0, 0, this.width(minecraft, preview), height, 0x80000000);
		Ui.text(I18n.format("misty.module.chat.sample"), START, height - 17, 0xFFFFFFFF);
		Ui.text("<" + minecraft.getSession().getUsername() + "> gg", START, height - 8, 0xFFFFFFFF);
	}

	@Override
	public Preview preview(final Sprites sprites) {
		return Preview.icon("message");
	}
}
