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
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MaterialColor;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.GuiGraphics;
import online.mistylauncher.client.compat.Painter;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ground;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.features.Marks;
import online.mistylauncher.client.hud.HudModule;
import online.mistylauncher.client.map.Waypoints;
import online.mistylauncher.client.view.MapView;
import online.mistylauncher.client.view.Preview;
import org.jspecify.annotations.Nullable;

/**
 * Mini-map ({@link MapView}): the ground seen from above around the player, in the colours of the game's
 * maps (shaded by the relief, like them), north up. Like them too, nothing of the ground under a ceiling
 * (the Nether), and nobody on it.
 */
public final class MinimapModule extends HudModule {
	private static final String ZOOM = "zoom";
	private static final String SQUARE = "square";
	private static final String INFO = "info";
	/** Under glass or a rail, which have no colour, as far down as this. */
	private static final int DEEP = 48;

	private final MapView view = new MapView();
	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
	private int ticked = -1;
	private String biome = "";

	public MinimapModule() {
		super("minimap", new MistyConfig.Module(false, 2, -8, 8));
	}

	@Override
	public Preview preview(final Sprites sprites) {
		return Preview.map(sprites);
	}

	@Override
	public List<Choice> choices() {
		return List.of(new Choice(ZOOM, 1, List.of("near", "normal", "far")));
	}

	@Override
	public List<Setting> settings() {
		return List.of(new Setting(SQUARE, false), new Setting(INFO, true));
	}

	@Override
	public int width(final Minecraft minecraft, final boolean preview) {
		return Math.round(MapView.wide() * Painter.unit());
	}

	@Override
	public int height(final Minecraft minecraft, final boolean preview) {
		return Math.round(MapView.high(this.setting(INFO)) * Painter.unit());
	}

	@Override
	public boolean available(final Minecraft minecraft) {
		return minecraft.level != null && minecraft.player != null;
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
		this.view.near = this.state().value(ZOOM, 1);
		this.view.round = !this.setting(SQUARE);
		this.view.info = this.setting(INFO);
		this.view.letters(new net.minecraft.network.chat.TranslatableComponent("misty.module.minimap.letters").getString());
		ClientLevel level = minecraft.level;
		LocalPlayer player = minecraft.player;
		if (level == null || player == null) {
			this.view.sample(canvas, x, y, scale, new net.minecraft.network.chat.TranslatableComponent("biome.minecraft.plains").getString());
			return;
		}
		if (this.ticked != player.tickCount) {
			this.ticked = player.tickCount;
			boolean under = level.getDimension().isHasCeiling();
			this.view.follow(canvas, scale, level, Mth.floor(player.getX()), Mth.floor(player.getZ()), (chunkX, chunkZ) -> under ? null : this.chunk(level, chunkX, chunkZ));
			if (player.tickCount % 10 == 0 || this.biome.isEmpty()) {
				this.biome = biome(level, player);
			}
		}
		boolean points = MistyClient.config().waypoints;
		float part = Marks.partial(minecraft);
		this.view.draw(canvas, x, y, scale, player.xo + (player.getX() - player.xo) * part, player.zo + (player.getZ() - player.zo) * part, player.getViewYRot(part), this.biome,
			points ? Waypoints.all() : null, points ? Marks.dimension(level) : "");
	}

	private static String biome(final ClientLevel level, final LocalPlayer player) {
		return new net.minecraft.network.chat.TranslatableComponent(level.getBiome(new BlockPos(player)).getDescriptionId()).getString();
	}

	/** The colours of a chunk, seen from above; null when the game does not have it. */
	private int @Nullable [] chunk(final ClientLevel level, final int chunkX, final int chunkZ) {
		// not the level, which says yes for all of them
		ChunkSource source = level.getChunkSource();
		if (!source.hasChunk(chunkX, chunkZ)) {
			return null;
		}
		boolean north = source.hasChunk(chunkX, chunkZ - 1);
		int[] colors = new int[256];
		int x0 = chunkX << 4;
		int z0 = chunkZ << 4;
		for (int column = 0; column < 16; column++) {
			int x = x0 + column;
			// the height of the block north of the first row, for its shade
			int before = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, north ? z0 - 1 : z0);
			for (int row = 0; row < 16; row++) {
				int height = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z0 + row);
				MaterialColor color = MaterialColor.NONE;
				for (int down = 1; down <= DEEP && color == MaterialColor.NONE; down++) {
					BlockState state = level.getBlockState(this.pos.set(x, height - down, z0 + row));
					color = state.getMapColor(level, this.pos);
				}
				int shade = color == MaterialColor.WATER ? Ground.water(this.depth(level, height - 1), x + z0 + row) : Integer.compare(height, before);
				colors[row << 4 | column] = color == MaterialColor.NONE ? 0 : color(color, shade);
				before = height;
			}
		}
		return colors;
	}

	/** How deep the water is under here, in blocks, as far as it matters. */
	private int depth(final ClientLevel level, final int top) {
		int depth = 0;
		while (depth < Ground.DEEPEST) {
			this.pos.setY(top - depth);
			if (level.getBlockState(this.pos).getFluidState().isEmpty()) {
				break;
			}
			depth++;
		}
		return depth;
	}

	/** As the game's maps: lighter going up, darker going down. */
	private static int color(final MaterialColor color, final int up) {
		// the shades were numbers before 1.17 (0 low, 1 normal, 2 high)
		int abgr = color.calculateRGBColor(up + 1);
		return 0xFF000000 | (abgr & 0xFF) << 16 | abgr & 0xFF00 | (abgr >> 16) & 0xFF;
	}
}
