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
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.Platform;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.view.ModsView;
import org.jspecify.annotations.Nullable;

/**
 * The mods of the game, from the menu's "Mods" entry (where Realms was).
 *
 * <p>The loader's own list comes first when there is one: NeoForge's or Forge's (Mistly Client
 * runs there through Sinytra Connector), else Mod Menu's on Fabric. Without any, this plain list
 * of the mods loaded ({@link ModsView}): name, version and what they do.
 */
public final class ModsScreen extends ViewScreen {
	private static final ModsView VIEW = new ModsView();
	private static final String[] LISTS = {
		"net.neoforged.neoforge.client.gui.ModListScreen",
		"net.minecraftforge.client.gui.ModListScreen",
		"com.terraformersmc.modmenu.gui.ModsScreen",
	};

	private ModsScreen(final @Nullable Screen parent) {
		super(Component.translatable("misty.mods.title"), parent, VIEW);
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
	protected void fill() {
		ModsView.Words words = new ModsView.Words();
		words.title = text("misty.mods.title");
		words.back = text("gui.back");
		words.search = text("misty.mods.search");
		words.none = text("misty.mods.nothing");
		// the jars inside a mod are part of it, and Java is not a mod
		List<Platform.Mod> mods = new ArrayList<>(Platform.mods());
		mods.sort(Comparator.comparing(mod -> mod.name().toLowerCase(Locale.ROOT)));
		List<ModsView.Mod> rows = new ArrayList<>();
		for (Platform.Mod mod : mods) {
			rows.add(new ModsView.Mod(mod.name(), mod.version(), mod.description()));
		}
		VIEW.clear(words, rows, this::onClose, this::changed);
		VIEW.enter();
	}

	@Override
	protected void draw(final Canvas canvas, final float time, final float mouseX, final float mouseY) {
		VIEW.draw(canvas, time, mouseX, mouseY);
	}

	private static String text(final String key) {
		return Component.translatable(key).getString();
	}
}
