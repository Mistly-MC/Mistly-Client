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

package online.mistylauncher.client.features;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import online.mistylauncher.client.MistyClient;
import org.lwjgl.openal.AL10;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.libc.LibCStdlib;
import org.jspecify.annotations.Nullable;

/**
 * The kill sound's choice (behind the kill sound's gear), typed by the player: a game sound's
 * identifier (entity.zombie.death, listed on the wiki: {@link #WIKI}) or the name of an .ogg file
 * of theirs in the config/mistly-sounds folder; empty, or a sound the game does not know: the ting.
 * OGG because the game reads it already (its own sounds are OGG): the file is decoded with the
 * game's stb_vorbis and played with its OpenAL, so nothing else is needed.
 */
public final class KillSounds {
	/** The wiki's list of the game's sounds and their identifiers. */
	public static final String WIKI = "https://minecraft.wiki/w/Sounds.json/Java_Edition_values";
	/** A sound, not music: bigger files are skipped. */
	private static final long MAX_FILE = 8L << 20;

	/** The files decoded (by name): decoded again when the file changes. */
	private static final Map<String, Pcm> DECODED = new HashMap<>();
	/** The OpenAL source and buffer of each file playing, freed once it is done. */
	private static final List<int[]> PLAYING = new ArrayList<>();

	private KillSounds() {
	}

	/** A file decoded: 16-bit samples (from stb_vorbis's memory, freed with it). */
	private record Pcm(ShortBuffer samples, int channels, int rate, long stamp) {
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

	/** The folder of the player's sounds. */
	public static Path folder() {
		return FabricLoader.getInstance().getConfigDir().resolve("mistly-sounds");
	}

	public static Kind kind(final String choice) {
		String name = choice.trim();
		if (name.isEmpty()) {
			return Kind.DEFAULT;
		}
		if (isFile(name)) {
			return Files.isRegularFile(folder().resolve(name)) ? Kind.FILE : Kind.UNKNOWN;
		}
		return sound(name) != null ? Kind.SOUND : Kind.UNKNOWN;
	}

	private static boolean isFile(final String name) {
		return name.toLowerCase(Locale.ROOT).endsWith(".ogg") && !name.contains("/") && !name.contains("\\");
	}

	/** The game sound of an identifier ("minecraft:" may be left out); null when the game has none. */
	private static @Nullable Identifier sound(final String name) {
		Identifier id = Identifier.tryParse(name.toLowerCase(Locale.ROOT));
		return id != null && Minecraft.getInstance().getSoundManager().getSoundEvent(id) != null ? id : null;
	}

	/** Plays the choice; the ting when it is empty, unknown, or its file cannot be read. */
	public static void play(final String choice) {
		String name = choice.trim();
		if (isFile(name) && playFile(name)) {
			return;
		}
		Identifier id = isFile(name) || name.isEmpty() ? null : sound(name);
		// the ting: the experience orb sound, a little high
		float pitch = id == null ? 1.5F : 1.0F;
		if (id == null) {
			id = Identifier.withDefaultNamespace("entity.experience_orb.pickup");
		}
		//? if >=1.19.3 {
		SoundEvent event = SoundEvent.createVariableRangeEvent(id);
		//?} else {
		/*SoundEvent event = new SoundEvent(id);
		*///?}
		// since 26.4 the game's UI sounds take a holder
		//? if >=26.4 {
		/*Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(event), pitch, 1.0F));
		*///?} else {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, 1.0F));
		//?}
	}

	/** Each client tick: the files done playing are freed. */
	public static void tick() {
		for (Iterator<int[]> it = PLAYING.iterator(); it.hasNext();) {
			int[] playing = it.next();
			try {
				if (AL10.alGetSourcei(playing[0], AL10.AL_SOURCE_STATE) == AL10.AL_PLAYING) {
					continue;
				}
				AL10.alDeleteSources(playing[0]);
				AL10.alDeleteBuffers(playing[1]);
			} catch (Throwable e) {
				// the sound device was closed or changed: the source went with it
			}
			it.remove();
		}
	}

	/** Plays a file of the folder with the game's OpenAL; false when it cannot. */
	private static boolean playFile(final String name) {
		try {
			Pcm pcm = decoded(name);
			if (pcm == null) {
				return false;
			}
			AL10.alGetError();
			int buffer = AL10.alGenBuffers();
			AL10.alBufferData(buffer, pcm.channels() == 1 ? AL10.AL_FORMAT_MONO16 : AL10.AL_FORMAT_STEREO16, pcm.samples(), pcm.rate());
			int source = AL10.alGenSources();
			AL10.alSourcei(source, AL10.AL_BUFFER, buffer);
			AL10.alSourcei(source, AL10.AL_SOURCE_RELATIVE, AL10.AL_TRUE);
			AL10.alSource3f(source, AL10.AL_POSITION, 0.0F, 0.0F, 0.0F);
			AL10.alSourcef(source, AL10.AL_GAIN, gain());
			if (AL10.alGetError() != AL10.AL_NO_ERROR) {
				AL10.alDeleteSources(source);
				AL10.alDeleteBuffers(buffer);
				return false;
			}
			AL10.alSourcePlay(source);
			PLAYING.add(new int[] { source, buffer });
			return true;
		} catch (Throwable e) {
			MistyClient.LOG.warn("Kill sounds: {} not played", name, e);
			return false;
		}
	}

	/**
	 * The source's gain for the game's master volume: some versions put it on the listener (then
	 * the source keeps 1), others on each sound.
	 */
	private static float gain() {
		float master = Minecraft.getInstance().options.getSoundSourceVolume(SoundSource.MASTER);
		float listener = AL10.alGetListenerf(AL10.AL_GAIN);
		return listener > 0.0F ? Math.min(1.0F, master / listener) : master;
	}

	/** The file decoded, from the cache while it has not changed; null when it cannot be read. */
	private static @Nullable Pcm decoded(final String name) throws IOException {
		Path file = folder().resolve(name);
		if (!isFile(name) || !Files.isRegularFile(file) || Files.size(file) > MAX_FILE) {
			return null;
		}
		long stamp = Files.getLastModifiedTime(file).toMillis() * 31 + Files.size(file);
		Pcm pcm = DECODED.get(name);
		if (pcm != null && pcm.stamp() == stamp) {
			return pcm;
		}
		if (pcm != null) {
			LibCStdlib.free(pcm.samples());
			DECODED.remove(name);
		}
		byte[] bytes = Files.readAllBytes(file);
		ByteBuffer input = MemoryUtil.memAlloc(bytes.length);
		try (MemoryStack stack = MemoryStack.stackPush()) {
			input.put(bytes).flip();
			IntBuffer channels = stack.mallocInt(1);
			IntBuffer rate = stack.mallocInt(1);
			ShortBuffer samples = STBVorbis.stb_vorbis_decode_memory(input, channels, rate);
			if (samples == null) {
				MistyClient.LOG.warn("Kill sounds: {} is not an OGG Vorbis file", name);
				return null;
			}
			if (channels.get(0) < 1 || channels.get(0) > 2) {
				LibCStdlib.free(samples);
				MistyClient.LOG.warn("Kill sounds: {} has {} channels (1 or 2 only)", name, channels.get(0));
				return null;
			}
			pcm = new Pcm(samples, channels.get(0), rate.get(0), stamp);
			DECODED.put(name, pcm);
			return pcm;
		} finally {
			MemoryUtil.memFree(input);
		}
	}

	/** Opens the folder (made first) in the system's file explorer. */
	public static void openFolder() {
		Path folder = folder();
		try {
			Files.createDirectories(folder);
		} catch (IOException e) {
			MistyClient.LOG.warn("Kill sounds: folder not made", e);
		}
		open(folder.toAbsolutePath().toString());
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
			MistyClient.LOG.warn("Kill sounds: {} not opened", target, e);
		}
	}
}
