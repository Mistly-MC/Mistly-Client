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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.resources.I18n;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.song.Lyrics;
import online.mistylauncher.client.view.LyricsView;
import online.mistylauncher.client.view.Preview;
import online.mistylauncher.client.view.View;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.MistlyClient;
import online.mistylauncher.legacy.compat.Painter;
import online.mistylauncher.legacy.features.Marks;
import online.mistylauncher.legacy.features.Media;
import online.mistylauncher.legacy.hud.Hud;
import online.mistylauncher.legacy.hud.HudModule;
import online.mistylauncher.legacy.ui.Palette;

/**
 * The words of the song that plays on the computer ({@link Media}), as they are sung ({@link LyricsView}).
 * Off at first: while it is on, the title and the artist are sent to LRCLIB ({@link Lyrics}).
 */
public final class LyricsModule extends HudModule {
	private static final String PLACE = "place";
	private static final String COLOR = "color";

	private final LyricsView view = new LyricsView(this::taken);

	public LyricsModule() {
		super("lyrics", new Config.Module(false, 7, 0, -72));
	}

	/** The other modules on the screen, in the canvas's units. */
	private List<float[]> taken() {
		Minecraft minecraft = Minecraft.getMinecraft();
		ScaledResolution screen = new ScaledResolution(minecraft, minecraft.displayWidth, minecraft.displayHeight);
		int wide = screen.getScaledWidth();
		int high = screen.getScaledHeight();
		float unit = Painter.unit();
		List<float[]> taken = new ArrayList<>();
		for (HudModule module : Hud.modules()) {
			if (module != this && module.state().enabled && module.available(minecraft)) {
				Hud.Bounds bounds = Hud.bounds(module, minecraft, wide, high, false);
				taken.add(new float[] { bounds.x / unit, bounds.y / unit, bounds.width / unit, bounds.height / unit });
			}
		}
		return taken;
	}

	@Override
	public Preview preview(final Sprites sprites) {
		return Preview.icon("music");
	}

	@Override
	public List<Choice> choices() {
		return Collections.singletonList(new Choice(PLACE, LyricsView.AROUND, "around", "world", "framed"));
	}

	@Override
	public Tint tint() {
		return new Tint(COLOR, 0);
	}

	@Override
	public int width(final Minecraft minecraft, final boolean preview) {
		return Math.round(LyricsView.wide() * Painter.unit());
	}

	@Override
	public int height(final Minecraft minecraft, final boolean preview) {
		return Math.round(LyricsView.high() * Painter.unit());
	}

	@Override
	public boolean available(final Minecraft minecraft) {
		Media.Song song = Media.song();
		return song != null && song.playing && minecraft.theWorld != null && minecraft.thePlayer != null;
	}

	@Override
	public boolean painted() {
		return true;
	}

	@Override
	public void draw(final Minecraft minecraft, final boolean preview) {
	}

	@Override
	public void paint(final Canvas canvas, final Minecraft minecraft, final float x, final float y, final float scale, final boolean preview) {
		float wide = LyricsView.wide() * scale;
		float high = LyricsView.high() * scale;
		int color = Palette.color(this.state().value(COLOR, 0));
		Media.Song song = Media.song();
		if (preview || song == null) {
			this.view.sample(canvas, I18n.format("misty.module.lyrics.sample"), x, y, wide, high, scale, color, View.clock());
			return;
		}
		Lyrics.version(MistlyClient.version());
		List<Lyrics.Line> lines = Lyrics.of(song.title, song.artist, song.duration);
		if (lines.isEmpty()) {
			return;
		}
		int place = this.state().value(PLACE, LyricsView.AROUND);
		boolean framed = place == LyricsView.FRAMED;
		if (place == LyricsView.WORLD) {
			Marks.look(minecraft, this.view);
		}
		this.view.draw(canvas, lines, song.positionNow(), place, framed ? x : 0.0F, framed ? y : 0.0F, wide, high, scale, color, View.clock());
	}
}
