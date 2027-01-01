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

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ground;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.map.Waypoints;
import online.mistylauncher.client.view.MapView;
import online.mistylauncher.client.view.Preview;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.compat.Painter;
import online.mistylauncher.legacy.features.Marks;
import online.mistylauncher.legacy.hud.HudModule;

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
		super("minimap", new Config.Module(false, 2, -8, 8));
	}

	@Override
	public Preview preview(final Sprites sprites) {
		return Preview.map(sprites);
	}

	@Override
	public List<Choice> choices() {
		return Collections.singletonList(new Choice(ZOOM, 1, "near", "normal", "far"));
	}

	@Override
	public List<Setting> settings() {
		return Arrays.asList(new Setting(SQUARE, false), new Setting(INFO, true));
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
	public boolean painted() {
		return true;
	}

	@Override
	public void draw(final Minecraft minecraft, final boolean preview) {
	}

	@Override
	public void paint(final Canvas canvas, final Minecraft minecraft, final float x, final float y, final float scale, final boolean preview) {
		this.view.near = this.state().value(ZOOM, 1);
		this.view.round = !this.setting(SQUARE);
		this.view.info = this.setting(INFO);
		this.view.letters(I18n.format("misty.module.minimap.letters"));
		WorldClient world = minecraft.theWorld;
		EntityPlayerSP player = minecraft.thePlayer;
		if (world == null || player == null) {
			this.view.sample(canvas, x, y, scale, "Plains");
			return;
		}
		if (this.ticked != player.ticksExisted) {
			this.ticked = player.ticksExisted;
			boolean under = Marks.under(world);
			this.view.follow(canvas, scale, world, MathHelper.floor_double(player.posX), MathHelper.floor_double(player.posZ), (chunkX, chunkZ) -> under ? null : this.chunk(world, chunkX, chunkZ));
			if (player.ticksExisted % 10 == 0 || this.biome.isEmpty()) {
				this.biome = world.getBiomeGenForCoords(new BlockPos(player)).biomeName;
			}
		}
		boolean points = Config.get().waypoints;
		float part = Marks.partial();
		this.view.draw(canvas, x, y, scale, player.prevPosX + (player.posX - player.prevPosX) * part, player.prevPosZ + (player.posZ - player.prevPosZ) * part,
			player.prevRotationYaw + (player.rotationYaw - player.prevRotationYaw) * part, this.biome, points ? Waypoints.all() : null, points ? Marks.dimension(world) : "");
	}

	/** The colours of a chunk, seen from above; null when the game does not have it. */
	private int[] chunk(final WorldClient world, final int chunkX, final int chunkZ) {
		if (!loaded(world, chunkX, chunkZ)) {
			return null;
		}
		boolean north = loaded(world, chunkX, chunkZ - 1);
		int[] colors = new int[256];
		int x0 = chunkX << 4;
		int z0 = chunkZ << 4;
		for (int column = 0; column < 16; column++) {
			int x = x0 + column;
			// the height of the block north of the first row, for its shade
			int before = world.getHeight(this.pos.set(x, 0, north ? z0 - 1 : z0)).getY();
			for (int row = 0; row < 16; row++) {
				int height = world.getHeight(this.pos.set(x, 0, z0 + row)).getY();
				MapColor color = MapColor.airColor;
				for (int down = 1; down <= Math.min(DEEP, height) && color == MapColor.airColor; down++) {
					IBlockState state = world.getBlockState(this.pos.set(x, height - down, z0 + row));
					color = state.getBlock().getMapColor(state);
				}
				// lighter going up, darker going down; water by its depth
				int up = color == MapColor.waterColor ? Ground.water(this.depth(world, x, height - 1, z0 + row), x + z0 + row) : Integer.compare(height, before);
				colors[row << 4 | column] = color == MapColor.airColor ? 0 : 0xFF000000 | color.getMapColor(up + 1);
				before = height;
			}
		}
		return colors;
	}

	/** How deep the water is under here, in blocks, as far as it matters. */
	private int depth(final WorldClient world, final int x, final int top, final int z) {
		int depth = 0;
		while (depth < Ground.DEEPEST && world.getBlockState(this.pos.set(x, top - depth, z)).getBlock().getMaterial().isLiquid()) {
			depth++;
		}
		return depth;
	}

	private static boolean loaded(final WorldClient world, final int chunkX, final int chunkZ) {
		return !world.getChunkFromChunkCoords(chunkX, chunkZ).isEmpty();
	}
}
