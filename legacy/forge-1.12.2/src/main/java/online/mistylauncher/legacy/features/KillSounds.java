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

package online.mistylauncher.legacy.features;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.audio.SoundManager;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import paulscode.sound.SoundSystem;
import paulscode.sound.SoundSystemConfig;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraft.util.SoundCategory;

/**
 * The kill sound's choice (behind the kill sound's gear), typed by the player, as in the Fabric
 * versions: a game sound's identifier (entity.zombie.death, listed on the wiki: {@link #WIKI}) or the name of
 * an .ogg file of theirs in the config/mistly-sounds folder; empty, or a sound the game does not
 * know: the ting. OGG because the game reads it already: the file is played by the game's sound
 * system (paulscode, with its OGG codec).
 */
public final class KillSounds {
	private static final Logger LOG = LogManager.getLogger("Mistly");

	/** The wiki's list of this version's sounds and their identifiers. */
	public static final String WIKI = "https://minecraft.wiki/w/Sounds.json/Java_Edition_values";
	/** The ting. */
	private static final String TING = "entity.experience_orb.pickup";
	/** A sound, not music: bigger files are skipped. */
	private static final long MAX_FILE = 8L << 20;

	private KillSounds() {
	}

	/** The folder of the player's sounds. */
	public static File folder() {
		return new File(Minecraft.getMinecraft().gameDir, "config/mistly-sounds");
	}

	/** What a choice is, for the line under the field. */
	public enum Kind {
		/** empty: the ting */
		DEFAULT,
		/** a sound the game knows */
		SOUND,
		/** an .ogg of the folder */
		FILE,
		/** neither: the ting plays instead */
		UNKNOWN
	}

	public static Kind kind(final String choice) {
		String name = choice.trim();
		if (name.isEmpty()) {
			return Kind.DEFAULT;
		}
		if (isFile(name)) {
			return new File(folder(), name).isFile() ? Kind.FILE : Kind.UNKNOWN;
		}
		return sound(name) != null ? Kind.SOUND : Kind.UNKNOWN;
	}

	private static boolean isFile(final String name) {
		return name.toLowerCase(Locale.ROOT).endsWith(".ogg") && !name.contains("/") && !name.contains("\\");
	}

	/** The game sound of an identifier ("minecraft:" may be left out); null when the game has none. */
	private static ResourceLocation sound(final String name) {
		try {
			ResourceLocation id = new ResourceLocation(name.toLowerCase(Locale.ROOT));
			return Minecraft.getMinecraft().getSoundHandler().getAccessor(id) != null ? id : null;
		} catch (RuntimeException e) {
			return null;
		}
	}

	/** Plays the choice; the ting when it is empty, unknown, or its file cannot be read. */
	public static void play(final String choice) {
		String name = choice.trim();
		if (isFile(name) && playFile(name)) {
			return;
		}
		ResourceLocation id = isFile(name) || name.isEmpty() ? null : sound(name);
		// the ting: the experience orb sound, a little high
		float pitch = id == null ? 1.5F : 1.0F;
		if (id == null) {
			id = new ResourceLocation(TING);
		}
		Minecraft.getMinecraft().getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(new SoundEvent(id), pitch));
	}

	/** Plays a file of the folder with the game's sound system; false when it cannot. */
	private static boolean playFile(final String name) {
		File file = new File(folder(), name);
		if (!isFile(name) || !file.isFile() || file.length() > MAX_FILE) {
			return false;
		}
		try {
			Minecraft minecraft = Minecraft.getMinecraft();
			SoundManager manager = ReflectionHelper.getPrivateValue(SoundHandler.class, minecraft.getSoundHandler(), "sndManager", "field_147694_f");
			Boolean loaded = ReflectionHelper.getPrivateValue(SoundManager.class, manager, "loaded", "field_148617_f");
			SoundSystem system = ReflectionHelper.getPrivateValue(SoundManager.class, manager, "sndSystem", "field_148620_e");
			if (system == null || loaded == null || !loaded.booleanValue()) {
				return false;
			}
			// the sound system keeps a file's sound by this name: a new one when the file changes
			String identifier = "mistly-" + Integer.toHexString((name + file.lastModified() + file.length()).hashCode()) + ".ogg";
			String source = "mistly-kill-" + System.nanoTime();
			system.newSource(false, source, file.toURI().toURL(), identifier, false, 0.0F, 0.0F, 0.0F, SoundSystemConfig.ATTENUATION_NONE, 0.0F);
			system.setVolume(source, minecraft.gameSettings.getSoundLevel(SoundCategory.MASTER));
			system.setTemporary(source, true);
			system.play(source);
			return true;
		} catch (Throwable e) {
			LOG.warn("Kill sounds: " + name + " not played", e);
			return false;
		}
	}

	/** Opens the folder (made first) in the system's file explorer. */
	public static void openFolder() {
		File folder = folder();
		if (!folder.isDirectory() && !folder.mkdirs()) {
			LOG.warn("Kill sounds: folder not made");
		}
		open(folder.getAbsolutePath());
	}

	/** Opens the wiki's list of sounds in the browser. */
	public static void openWiki() {
		open(WIKI);
	}

	private static void open(final String target) {
		String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
		String opener = os.contains("win") ? "explorer.exe" : os.contains("mac") ? "open" : "xdg-open";
		try {
			new ProcessBuilder(opener, target).start();
		} catch (IOException e) {
			LOG.warn("Kill sounds: " + target + " not opened", e);
		}
	}
}
