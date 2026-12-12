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

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.features.ClipAudio;
import online.mistylauncher.client.features.Clips;
import org.jspecify.annotations.Nullable;

/**
 * The clips' gear: how long a clip is, its quality, its frames a second and its sound, the folder of the
 * clips, and what the recording is doing (FFmpeg downloaded, recording, the key).
 */
public final class ClipSettingsScreen extends MistyScreen {
	private static final int WIDTH = 300;
	private static final int ROW = 20;
	private static final int GAP = 4;
	private static final int PAD = 10;
	private static final int HEADER = 22;
	/** The sliders and the folder's button. */
	private static final int ROWS = 5;
	/** The two lines under them: the key, then the recording's state. */
	private static final int NOTES = 2 * 11;

	/** The settings when the screen opened: the recording starts again if they changed. */
	private final int seconds;
	private final int quality;
	private final int fps;
	private final String audio;

	public ClipSettingsScreen(final @Nullable Screen parent) {
		super(Component.translatable("misty.module.settings", Component.translatable("misty.option.clips")), parent);
		MistyConfig config = MistyClient.config();
		this.seconds = Clips.seconds(config);
		this.quality = Clips.quality(config);
		this.fps = Clips.fps(config);
		this.audio = ClipAudio.Mode.of(config.clipAudio).name();
	}

	@Override
	protected float veil() {
		return 0.55F;
	}

	private int frameW() {
		return Math.min(this.width - 20, WIDTH);
	}

	private int frameH() {
		return HEADER + PAD + ROWS * (ROW + GAP) + NOTES + PAD + 18 + PAD;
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
		int y = this.frameY() + HEADER + PAD;
		this.addRenderableWidget(new SecondsSlider(x, y, inner, ROW));
		y += ROW + GAP;
		this.addRenderableWidget(new QualitySlider(x, y, inner, ROW));
		y += ROW + GAP;
		this.addRenderableWidget(new FpsSlider(x, y, inner, ROW));
		y += ROW + GAP;
		this.addRenderableWidget(new SoundSlider(x, y, inner, ROW));
		y += ROW + GAP;
		this.addRenderableWidget(new MistyButton(x, y, inner, ROW, Component.translatable("misty.clips.folder"), Clips::openFolder));
		y += ROW + GAP + NOTES;
		this.addRenderableWidget(new MistyButton(x, y + PAD - GAP, inner, 18, CommonComponents.GUI_DONE, this::onClose).primary());
	}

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
		Ui.logo(graphics, fx + 8, fy + 4, 14);
		graphics.text(this.font, this.title, fx + 26, fy + (HEADER - 8) / 2, Ui.TEXT, false);
		// the key (changed in the game's controls), then what the recording is doing
		int y = fy + HEADER + PAD + ROWS * (ROW + GAP);
		KeyMapping key = Clips.key();
		Component keyName = key != null ? key.getTranslatedKeyMessage() : Component.literal("F8");
		graphics.text(this.font, Component.translatable("misty.clips.key", keyName), fx + PAD, y, Ui.MUTED, false);
		graphics.text(this.font, Clips.status(), fx + PAD, y + 11, Ui.ACCENT, false);
	}

	@Override
	public void removed() {
		MistyConfig config = MistyClient.config();
		config.save();
		if (Clips.seconds(config) != this.seconds || Clips.quality(config) != this.quality || Clips.fps(config) != this.fps
			|| !ClipAudio.Mode.of(config.clipAudio).name().equals(this.audio)) {
			Clips.restart();
		}
	}

	/** How long a clip is: 10 to 120 seconds, by 5. */
	private static final class SecondsSlider extends AbstractSliderButton {
		private static final int STEPS = (Clips.MAX_SECONDS - Clips.MIN_SECONDS) / Clips.STEP_SECONDS;

		SecondsSlider(final int x, final int y, final int width, final int height) {
			super(x, y, width, height, Component.empty(), (Clips.seconds(MistyClient.config()) - Clips.MIN_SECONDS) / (double)(Clips.MAX_SECONDS - Clips.MIN_SECONDS));
			this.updateMessage();
		}

		private int seconds() {
			return Clips.MIN_SECONDS + (int)Math.round(this.value * STEPS) * Clips.STEP_SECONDS;
		}

		@Override
		protected void updateMessage() {
			this.setMessage(Component.translatable("misty.clips.seconds", this.seconds()));
		}

		@Override
		protected void applyValue() {
			MistyClient.config().clipSeconds = this.seconds();
		}
	}

	/** The clip's quality: 720p, 1080p or the window's size. */
	private static final class QualitySlider extends AbstractSliderButton {
		QualitySlider(final int x, final int y, final int width, final int height) {
			super(x, y, width, height, Component.empty(), index(Clips.quality(MistyClient.config())) / (double)(Clips.QUALITIES.length - 1));
			this.updateMessage();
		}

		private static int index(final int quality) {
			for (int i = 0; i < Clips.QUALITIES.length; i++) {
				if (Clips.QUALITIES[i] == quality) {
					return i;
				}
			}
			return 0;
		}

		private int quality() {
			return Clips.QUALITIES[(int)Math.round(this.value * (Clips.QUALITIES.length - 1))];
		}

		@Override
		protected void updateMessage() {
			int quality = this.quality();
			Component name = quality == 0 ? Component.translatable("misty.clips.quality.window") : Component.literal(quality + "p");
			this.setMessage(Component.translatable("misty.clips.quality", name));
		}

		@Override
		protected void applyValue() {
			MistyClient.config().clipQuality = this.quality();
		}
	}

	/** The clip's frames a second: 30 or 60. */
	private static final class FpsSlider extends AbstractSliderButton {
		FpsSlider(final int x, final int y, final int width, final int height) {
			super(x, y, width, height, Component.empty(), Clips.fps(MistyClient.config()) >= 60 ? 1.0 : 0.0);
			this.updateMessage();
		}

		private int fps() {
			return Clips.FRAME_RATES[(int)Math.round(this.value * (Clips.FRAME_RATES.length - 1))];
		}

		@Override
		protected void updateMessage() {
			this.setMessage(Component.translatable("misty.clips.fps", this.fps()));
		}

		@Override
		protected void applyValue() {
			MistyClient.config().clipFps = this.fps();
		}
	}

	/** What the clips hear: only Minecraft (default), the whole PC, or nothing. */
	private static final class SoundSlider extends AbstractSliderButton {
		private static final ClipAudio.Mode[] MODES = {ClipAudio.Mode.OFF, ClipAudio.Mode.GAME, ClipAudio.Mode.ALL};

		SoundSlider(final int x, final int y, final int width, final int height) {
			super(x, y, width, height, Component.empty(), index(ClipAudio.Mode.of(MistyClient.config().clipAudio)) / (double)(MODES.length - 1));
			this.updateMessage();
		}

		private static int index(final ClipAudio.Mode mode) {
			for (int i = 0; i < MODES.length; i++) {
				if (MODES[i] == mode) {
					return i;
				}
			}
			return 1;
		}

		private ClipAudio.Mode mode() {
			return MODES[(int)Math.round(this.value * (MODES.length - 1))];
		}

		@Override
		protected void updateMessage() {
			ClipAudio.Mode mode = this.mode();
			this.setMessage(Component.translatable("misty.clips.sound", Component.translatable("misty.clips.sound." + mode.name().toLowerCase(java.util.Locale.ROOT))));
		}

		@Override
		protected void applyValue() {
			MistyClient.config().clipAudio = this.mode().name().toLowerCase(java.util.Locale.ROOT);
		}
	}
}
