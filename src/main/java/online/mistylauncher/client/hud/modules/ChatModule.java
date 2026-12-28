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

package online.mistylauncher.client.hud.modules;

import java.util.List;
import net.minecraft.client.Minecraft;
//? if >=26.1 {
import net.minecraft.client.multiplayer.chat.GuiMessage;
//?} else {
/*import net.minecraft.client.GuiMessage;
*///?}
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.Painter;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.hud.ChatLog;
import online.mistylauncher.client.hud.HudManager;
import online.mistylauncher.client.hud.HudModule;
import online.mistylauncher.client.view.ChatSelection;
import online.mistylauncher.client.view.Preview;
import online.mistylauncher.client.view.View;

/**
 * The game's chat, placed as the other modules are, and whose messages can be selected and copied. It
 * draws nothing in game: the game's own chat is moved (ChatComponentMixin), and left alone as long as
 * it is at its first place, the game's.
 */
public final class ChatModule extends HudModule {
	private static final String SELECT = "select";
	/** The game leaves this much under it, for the hearts. */
	private static final int UNDER = 40;
	/** The game's margins around the texts, at the chat's own size. */
	//? if >=1.17 {
	private static final int START = 4;
	private static final int MARGINS = 12;
	//?} else {
	/*private static final int START = 2;
	private static final int MARGINS = 6;
	*///?}
	private static final ChatSelection VIEW = new ChatSelection();
	private static ChatModule module;

	public ChatModule() {
		super("chat", new MistyConfig.Module(true, 6, 0, -UNDER));
		module = this;
	}

	// ── the game's options ──

	private static double scale() {
		//? if >=1.19 {
		return Minecraft.getInstance().options.chatScale().get();
		//?} else {
		/*return Minecraft.getInstance().options.chatScale;
		*///?}
	}

	private static int wide() {
		//? if >=1.19 {
		return ChatComponent.getWidth(Minecraft.getInstance().options.chatWidth().get());
		//?} else {
		/*return ChatComponent.getWidth(Minecraft.getInstance().options.chatWidth);
		*///?}
	}

	/** Its height, while one writes or not. */
	private static double high(final boolean open) {
		net.minecraft.client.Options options = Minecraft.getInstance().options;
		//? if >=1.19 {
		return ChatComponent.getHeight(open ? options.chatHeightFocused().get() : options.chatHeightUnfocused().get()) * scale();
		//?} else {
		/*return ChatComponent.getHeight(open ? options.chatHeightFocused : options.chatHeightUnfocused) * scale();
		*///?}
	}

	/** The height the messages take while one writes: a few of them need no more room than they fill. */
	private static float open() {
		return Math.min((float)high(true), ((ChatLog)chat()).misty$lines().size() * (float)line() * (float)scale());
	}

	/** A line's height, at the chat's own size. */
	private static double line() {
		//? if >=1.19.4 {
		return (int)(9.0 * (Minecraft.getInstance().options.chatLineSpacing().get() + 1.0));
		//?} else if >=1.19 {
		/*return 9.0 * (Minecraft.getInstance().options.chatLineSpacing().get() + 1.0);
		*///?} else {
		/*return 9.0 * (Minecraft.getInstance().options.chatLineSpacing + 1.0);
		*///?}
	}

	// ── in game ──

	private static boolean on() {
		return module != null && module.state().enabled && MistyClient.config().hud;
	}

	/** Once a frame, before the game draws its chat: finds where it goes. False: at the game's place. */
	public static boolean place() {
		MistyConfig.Module state = module == null ? null : module.state();
		if (state == null || !on() || state.anchor == 6 && state.x == 0 && state.y == -UNDER && state.scale == 1.0F) {
			VIEW.home();
			return false;
		}
		Minecraft minecraft = Minecraft.getInstance();
		int height = minecraft.getWindow().getGuiScaledHeight();
		HudManager.Bounds bounds = HudManager.bounds(module, minecraft, minecraft.getWindow().getGuiScaledWidth(), height, false);
		boolean open = Versions.screen() instanceof ChatScreen;
		VIEW.move(bounds.x(), bounds.y(), (float)bounds.height() / module.height(minecraft, false), module.height(minecraft, false), open ? open() : 0.0F, height - UNDER, height);
		return true;
	}

	public static float size() {
		return VIEW.size;
	}

	public static float x() {
		return VIEW.x;
	}

	/** {@code from}: the game has already gone down this much when it draws its chat. */
	public static float y(final float from) {
		return VIEW.y + (VIEW.size - 1.0F) * from;
	}

	/** Where the mouse would be with the chat at the game's place: what one clicks in it. */
	public static double gameX(final double x) {
		return VIEW.gameX(x);
	}

	public static double gameY(final double y) {
		return VIEW.gameY(y);
	}

	/** The left or right button is down. */
	private static boolean held(final boolean right) {
		//? if >=26.4 {
		/*// the game no longer says it
		return (org.lwjgl.sdl.SDLMouse.SDL_GetMouseState(null, null) & (right ? 4 : 1)) != 0;
		*///?} else {
		return right ? Minecraft.getInstance().mouseHandler.isRightPressed() : Minecraft.getInstance().mouseHandler.isLeftPressed();
		//?}
	}

	/** Over the chat while one writes: what is selected in it. */
	public static void draw(final GuiGraphicsExtractor graphics, final ChatScreen screen, final EditBox input) {
		if (!on() || !module.setting(SELECT)) {
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		double scale = scale();
		int foot = minecraft.getWindow().getGuiScaledHeight() - UNDER;
		//? if >=1.19.4 {
		VIEW.lines((float)(START * scale), (float)(Math.floor(foot / scale) * scale), (float)scale, (float)line(), wide());
		//?} else {
		/*VIEW.lines(START, foot, (float)scale, (float)line(), wide());
		*///?}
		VIEW.draw(Painter.begin(graphics), new Messages(chat(), input), screen, input.getValue(), Painter.unit(), Painter.mouseX() * Painter.unit(), Painter.mouseY() * Painter.unit(),
			held(false), held(true), View.clock(),
			Component.translatable("misty.chat.hint").getString(), Component.translatable("misty.chat.copied").getString());
		Painter.end();
	}

	/** Copies what is selected; false: nothing is, the key is for the line one writes. */
	public static boolean copy() {
		if (!on() || !module.setting(SELECT) || !VIEW.copy(new Messages(chat(), null))) {
			return false;
		}
		VIEW.copied(View.clock());
		return true;
	}

	/** One selects the line one writes. */
	public static void clear() {
		VIEW.clear();
	}

	private static ChatComponent chat() {
		//? if >=26.2 {
		return Minecraft.getInstance().gui.hud.getChat();
		//?} else {
		/*return Minecraft.getInstance().gui.getChat();
		*///?}
	}

	private static final class Messages implements ChatSelection.Log {
		private final ChatComponent chat;
		private final List<?> lines;
		private final EditBox input;

		Messages(final ChatComponent chat, final EditBox input) {
			this.chat = chat;
			this.input = input;
			this.lines = ((ChatLog)chat).misty$lines();
		}

		@Override
		public int size() {
			return this.lines.size();
		}

		@Override
		public int scroll() {
			return ((ChatLog)this.chat).misty$scroll();
		}

		@Override
		public int page() {
			return this.chat.getLinesPerPage();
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
			//? if >=1.19 {
			return !((GuiMessage.Line)this.lines.get(index + 1)).endOfEntry();
			//?} else {
			/*// the game does not say it: it came with the one above, and starts with the space the game puts there
			return ((GuiMessage<?>)this.lines.get(index)).getAddedTime() == ((GuiMessage<?>)this.lines.get(index + 1)).getAddedTime()
				&& this.text(this.lines.get(index)).startsWith(" ");
			*///?}
		}

		private static FormattedCharSequence content(final Object line) {
			//? if >=1.19 {
			return ((GuiMessage.Line)line).content();
			//?} else {
			/*return (FormattedCharSequence)((GuiMessage<?>)line).getMessage();
			*///?}
		}

		@Override
		public String text(final Object line) {
			StringBuilder text = new StringBuilder();
			content(line).accept((index, style, letter) -> {
				text.appendCodePoint(letter);
				return true;
			});
			return text.toString();
		}

		@Override
		public float[] edges(final Object line) {
			Font font = Minecraft.getInstance().font;
			float[] edges = new float[this.text(line).length() + 1];
			int[] at = { 0 };
			content(line).accept((index, style, letter) -> {
				float end = edges[at[0]] + font.getSplitter().stringWidth(FormattedCharSequence.codepoint(letter, style));
				if (Character.charCount(letter) == 2) {
					edges[at[0] + 1] = edges[at[0]];
					at[0]++;
				}
				edges[++at[0]] = end;
				return true;
			});
			return edges;
		}

		@Override
		public void copy(final String text) {
			Minecraft.getInstance().keyboardHandler.setClipboard(text);
		}

		@Override
		public void write(final String text) {
			this.input.setValue(text);
		}
	}

	// ── in the editor ──

	@Override
	public List<Setting> settings() {
		return List.of(new Setting(SELECT, true));
	}

	/** Never: the game draws it. */
	@Override
	public boolean available(final Minecraft minecraft) {
		return false;
	}

	@Override
	public int width(final Minecraft minecraft, final boolean preview) {
		return (int)Math.round(wide() + MARGINS * scale());
	}

	@Override
	public int height(final Minecraft minecraft, final boolean preview) {
		return (int)Math.round(high(false));
	}

	@Override
	public void draw(final GuiGraphicsExtractor graphics, final Minecraft minecraft, final boolean preview) {
		int height = this.height(minecraft, preview);
		graphics.fill(0, 0, this.width(minecraft, preview), height, 0x80000000);
		graphics.text(minecraft.font, Component.translatable("misty.module.chat.sample"), START, height - 18, 0xFFFFFFFF, true);
		graphics.text(minecraft.font, Component.literal("<" + minecraft.getUser().getName() + "> gg"), START, height - 9, 0xFFFFFFFF, true);
	}

	@Override
	public Preview preview(final Sprites sprites) {
		return Preview.icon("message");
	}
}
