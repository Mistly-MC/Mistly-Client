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

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.TranslatableComponent;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.GuiGraphics;
import online.mistylauncher.client.compat.Painter;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.features.Marks;
import online.mistylauncher.client.features.Music;
import online.mistylauncher.client.hud.HudManager;
import online.mistylauncher.client.hud.HudModule;
import online.mistylauncher.client.song.Lyrics;
import online.mistylauncher.client.ui.Palette;
import online.mistylauncher.client.view.LyricsView;
import online.mistylauncher.client.view.Preview;
import online.mistylauncher.client.view.View;

/**
 * The words of the song that plays on the computer ({@link Music}), as they are sung ({@link LyricsView}).
 * Off at first: while it is on, the title and the artist are sent to LRCLIB ({@link Lyrics}).
 */
public final class LyricsModule extends HudModule {
	private static final String PLACE = "place";
	private static final String COLOR = "color";

	private final LyricsView view = new LyricsView(this::taken);

	public LyricsModule() {
		super("lyrics", new MistyConfig.Module(false, 7, 0, -72));
	}

	/** The other modules on the screen, in the canvas's units. */
	private List<float[]> taken() {
		Minecraft minecraft = Minecraft.getInstance();
		int wide = minecraft.getWindow().getGuiScaledWidth();
		int high = minecraft.getWindow().getGuiScaledHeight();
		float unit = Painter.unit();
		List<float[]> taken = new ArrayList<>();
		for (HudModule module : HudManager.modules()) {
			if (module != this && module.state().enabled && module.available(minecraft)) {
				HudManager.Bounds bounds = HudManager.bounds(module, minecraft, wide, high, false);
				taken.add(new float[] { bounds.x() / unit, bounds.y() / unit, bounds.width() / unit, bounds.height() / unit });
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
		return List.of(new Choice(PLACE, LyricsView.AROUND, List.of("around", "world", "framed")));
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
		Music.Song song = Music.song();
		return song != null && song.playing() && minecraft.level != null && minecraft.player != null;
	}

	@Override
	public boolean painted() {
		return true;
	}

	@Override
	public void draw(final GuiGraphics graphics, final Minecraft minecraft, final boolean preview) {
	}

	@Override
	public void paint(final Canvas canvas, final Minecraft minecraft, final float x, final float y, final float scale, final boolean preview) {
		float wide = LyricsView.wide() * scale;
		float high = LyricsView.high() * scale;
		int color = Palette.color(this.state().value(COLOR, 0));
		Music.Song song = Music.song();
		if (preview || song == null) {
			this.view.sample(canvas, new TranslatableComponent("misty.module.lyrics.sample").getString(), x, y, wide, high, scale, color, View.clock());
			return;
		}
		Lyrics.version(MistyClient.version());
		List<Lyrics.Line> lines = Lyrics.of(song.title(), song.artist(), song.duration());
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
