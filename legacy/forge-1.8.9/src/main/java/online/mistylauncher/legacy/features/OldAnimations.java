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

import java.nio.FloatBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemMap;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import online.mistylauncher.legacy.Config;
import org.lwjgl.BufferUtils;

/**
 * The items in hand as in 1.7: 1.8 draws them from models, a little elsewhere, and stops the swing of the arm while
 * you block, eat or draw a bow. Only what you see changes: the hits and the blocks are the game's own.
 */
public final class OldAnimations {
	/** From the place of a flat item in 1.8 to the one it had in 1.7, column after column (worked out from the moves of both games). */
	private static final FloatBuffer ITEM = matrix(-0.2592F, 0.1309F, -0.0067F);
	/** The same for a fishing rod, which 1.7 turned around. */
	private static final FloatBuffer ROD = matrix(0.2207F, 0.1309F, -0.4328F);

	private OldAnimations() {
	}

	private static FloatBuffer matrix(final float x, final float y, final float z) {
		FloatBuffer matrix = BufferUtils.createFloatBuffer(16);
		matrix.put(new float[] {
			0.8790F, 0.0F, -0.0769F, 0.0F,
			0.0F, 0.8824F, 0.0F, 0.0F,
			0.0769F, 0.0F, 0.8790F, 0.0F,
			x, y, z, 1.0F
		});
		matrix.flip();
		return matrix;
	}

	public static boolean blockhit() {
		return Config.get().oldAnimations && Config.get().oldBlockhit;
	}

	public static boolean bow() {
		return Config.get().oldAnimations && Config.get().oldBow;
	}

	public static boolean rod() {
		return Config.get().oldAnimations && Config.get().oldRod;
	}

	/** Before the item in your hand is drawn, in first person. */
	public static void place(final Minecraft minecraft, final ItemStack stack) {
		Config config = Config.get();
		if (!config.oldAnimations || stack == null) {
			return;
		}
		Item item = stack.getItem();
		boolean rod = item == Items.fishing_rod || item == Items.carrot_on_a_stick;
		if (rod ? !config.oldRod : item instanceof ItemBow ? !config.oldBow : !config.oldItems || item instanceof ItemMap) {
			return;
		}
		// the blocks kept their place
		if (minecraft.getRenderItem().getItemModelMesher().getItemModel(stack).isGui3d()) {
			return;
		}
		GlStateManager.multMatrix(rod ? ROD : ITEM);
	}

	/** The bow gets longer as it is drawn, {@code drawn} 1 to 1.2: along itself, as 1.7 did. */
	public static void draw(final float drawn) {
		GlStateManager.rotate(-335.0F, 0.0F, 0.0F, 1.0F);
		GlStateManager.rotate(-50.0F, 0.0F, 1.0F, 0.0F);
		GlStateManager.translate(0.0F, 0.5F, 0.0F);
		GlStateManager.scale(1.0F, 1.0F, drawn);
		GlStateManager.translate(0.0F, -0.5F, 0.0F);
		GlStateManager.rotate(50.0F, 0.0F, 1.0F, 0.0F);
		GlStateManager.rotate(335.0F, 0.0F, 0.0F, 1.0F);
	}

	/** Before the sword of a player who blocks is drawn, in third person: across the chest. */
	public static void block() {
		GlStateManager.translate(0.05F, 0.0F, -0.1F);
		GlStateManager.rotate(-50.0F, 0.0F, 1.0F, 0.0F);
		GlStateManager.rotate(-10.0F, 1.0F, 0.0F, 0.0F);
		GlStateManager.rotate(-60.0F, 0.0F, 0.0F, 1.0F);
	}

	/** Each tick: hitting a block while blocking or drawing swings the arm on your screen. Nothing is sent, and no block breaks. */
	public static void tick(final Minecraft minecraft) {
		EntityPlayerSP player = minecraft.thePlayer;
		if (player == null || minecraft.currentScreen != null || !player.isUsingItem() || !blockhit() || !minecraft.gameSettings.keyBindAttack.isKeyDown()) {
			return;
		}
		MovingObjectPosition aimed = minecraft.objectMouseOver;
		if (aimed != null && aimed.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK && (!player.isSwingInProgress || player.swingProgressInt >= 3 || player.swingProgressInt < 0)) {
			player.swingProgressInt = -1;
			player.isSwingInProgress = true;
		}
	}
}
