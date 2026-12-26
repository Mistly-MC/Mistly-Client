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
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.view.ModsView;
import org.jspecify.annotations.Nullable;

/**
 * The mods of the game, from the menu's "Mods" entry (where Realms was).
 *
 * <p>Mod Menu's list comes first when it is there. Without it, this plain list of the mods loaded
 * ({@link ModsView}): name, version and what they do.
 */
public final class ModsScreen extends ViewScreen {
	private static final ModsView VIEW = new ModsView();
	/** Mod Menu's lists: its first versions had another name. */
	private static final String[] LISTS = {
		"com.terraformersmc.modmenu.gui.ModsScreen",
		"io.github.prospector.modmenu.gui.ModListScreen",
	};

	private ModsScreen(final @Nullable Screen parent) {
		super(new net.minecraft.network.chat.TranslatableComponent("misty.mods.title"), parent, VIEW);
	}

	/** Mod Menu's list of mods when it is there, else this one. */
	public static Screen open(final @Nullable Screen parent) {
		for (String name : LISTS) {
			try {
				Class<?> list = Class.forName(name, true, ModsScreen.class.getClassLoader());
				return (Screen)list.getConstructor(Screen.class).newInstance(parent);
			} catch (ClassNotFoundException e) {
				// not there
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
		List<ModMetadata> mods = new ArrayList<>();
		for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
			if (mod.getContainingMod().isEmpty() && !"java".equals(mod.getMetadata().getId())) {
				mods.add(mod.getMetadata());
			}
		}
		mods.sort(Comparator.comparing(mod -> mod.getName().toLowerCase(Locale.ROOT)));
		List<ModsView.Mod> rows = new ArrayList<>();
		for (ModMetadata mod : mods) {
			rows.add(new ModsView.Mod(mod.getName(), mod.getVersion().getFriendlyString(), mod.getDescription()));
		}
		VIEW.clear(words, rows, this::onClose, this::changed);
		VIEW.enter();
	}

	@Override
	protected void draw(final Canvas canvas, final float time, final float mouseX, final float mouseY) {
		VIEW.draw(canvas, time, mouseX, mouseY);
	}

	private static String text(final String key) {
		return new net.minecraft.network.chat.TranslatableComponent(key).getString();
	}
}
