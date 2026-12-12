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
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import online.mistylauncher.client.MistyClient;
import org.jspecify.annotations.Nullable;

/**
 * The mods of the game, from the menu's "Mods" entry (where Realms was).
 *
 * <p>The loader's own list comes first when there is one: NeoForge's or Forge's (Mistly Client
 * runs there through Sinytra Connector), else Mod Menu's on Fabric. Without any, this plain list
 * of the mods loaded: name, version and what they do.
 */
public final class ModsScreen extends MistyScreen {
	private static final String[] LISTS = {
		"net.neoforged.neoforge.client.gui.ModListScreen",
		"net.minecraftforge.client.gui.ModListScreen",
		"com.terraformersmc.modmenu.gui.ModsScreen",
	};
	private static final int HEADER = 22;
	private static final int ROW = 24;

	private final List<ModMetadata> mods = new ArrayList<>();
	private int scroll;

	private ModsScreen(final @Nullable Screen parent) {
		super(Component.translatable("misty.mods.title"), parent);
		for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
			// the jars inside a mod are part of it, and Java is not a mod
			if (mod.getContainingMod().isPresent() || "java".equals(mod.getMetadata().getId())) {
				continue;
			}
			this.mods.add(mod.getMetadata());
		}
		this.mods.sort(Comparator.comparing(mod -> mod.getName().toLowerCase(Locale.ROOT)));
	}

	/** The loader's list of mods when there is one, else this one. */
	public static Screen open(final @Nullable Screen parent) {
		for (String name : LISTS) {
			try {
				Class<?> list = Class.forName(name, true, ModsScreen.class.getClassLoader());
				return (Screen)list.getConstructor(Screen.class).newInstance(parent);
			} catch (ClassNotFoundException e) {
				// not this loader
			} catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
				MistyClient.LOG.debug("Mod list {} not opened", name, e);
			}
		}
		return new ModsScreen(parent);
	}

	@Override
	protected float veil() {
		return 0.65F;
	}

	private int frameW() {
		return Math.min(this.width - 20, 420);
	}

	private int frameH() {
		return Math.min(this.height - 20, 320);
	}

	private int frameX() {
		return (this.width - this.frameW()) / 2;
	}

	private int frameY() {
		return (this.height - this.frameH()) / 2;
	}

	/** How many mods the list shows at once. */
	private int visible() {
		return Math.max(1, (this.frameH() - HEADER - 40) / ROW);
	}

	private int maxScroll() {
		return Math.max(0, this.mods.size() - this.visible());
	}

	@Override
	protected void init() {
		this.scroll = Math.min(this.scroll, this.maxScroll());
		int fx = this.frameX();
		int fw = this.frameW();
		this.addRenderableWidget(new MistyButton(fx + fw / 2 - 60, this.frameY() + this.frameH() - 26, 120, 18, CommonComponents.GUI_DONE, this::onClose).primary());
	}

	@Override
	public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollX, final double scrollY) {
		if (scrollY != 0) {
			this.scroll = Mth.clamp(this.scroll - (int)Math.signum(scrollY) * 2, 0, this.maxScroll());
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		int fx = this.frameX();
		int fy = this.frameY();
		int fw = this.frameW();
		int fh = this.frameH();
		Ui.card(graphics, fx, fy, fw, fh, 0xF00B1120, 0x33FFFFFF);
		graphics.fill(fx + 1, fy + 1, fx + fw - 1, fy + HEADER, 0xFF111A30);
		graphics.fill(fx + 1, fy + HEADER, fx + fw - 1, fy + HEADER + 1, Ui.LINE);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		Font font = this.font;
		int fx = this.frameX();
		int fy = this.frameY();
		int fw = this.frameW();
		graphics.text(font, this.title, fx + 10, fy + (HEADER - 8) / 2, Ui.TEXT, false);
		String count = String.valueOf(this.mods.size());
		graphics.text(font, count, fx + fw - 10 - font.width(count), fy + (HEADER - 8) / 2, Ui.DIM, false);

		int top = fy + HEADER + 8;
		int textW = fw - 30;
		int end = Math.min(this.mods.size(), this.scroll + this.visible());
		for (int i = this.scroll; i < end; i++) {
			ModMetadata mod = this.mods.get(i);
			int y = top + (i - this.scroll) * ROW;
			if (mouseX >= fx + 6 && mouseX < fx + fw - 12 && mouseY >= y - 2 && mouseY < y + ROW - 2) {
				graphics.fill(fx + 6, y - 2, fx + fw - 12, y + ROW - 2, 0xFF111A30);
			}
			String version = mod.getVersion().getFriendlyString();
			int versionW = Math.min(font.width(version), textW / 3);
			graphics.text(font, font.plainSubstrByWidth(mod.getName(), textW - versionW - 8), fx + 12, y, Ui.TEXT, false);
			graphics.text(font, font.plainSubstrByWidth(version, versionW), fx + fw - 18 - versionW, y, Ui.DIM, false);
			String description = mod.getDescription().replace('\n', ' ');
			if (!description.isEmpty()) {
				String cut = font.plainSubstrByWidth(description, textW);
				graphics.text(font, cut.length() < description.length() ? font.plainSubstrByWidth(description, textW - font.width("…")) + "…" : cut,
					fx + 12, y + 11, Ui.DIM, false);
			}
		}
		int max = this.maxScroll();
		if (max > 0) {
			int h = this.visible() * ROW - 4;
			int x = fx + fw - 8;
			graphics.fill(x, top - 2, x + 2, top - 2 + h, Ui.alpha(Ui.BORDER, 0.6F));
			int bar = Math.max(10, h * this.visible() / this.mods.size());
			int at = top - 2 + (h - bar) * this.scroll / max;
			graphics.fill(x, at, x + 2, at + bar, Ui.ACCENT);
		}
	}
}
