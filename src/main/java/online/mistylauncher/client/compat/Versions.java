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

package online.mistylauncher.client.compat;

import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * What changes from one Minecraft version to the next, in one place. The rest of the mod calls
 * these instead of the game, so a new version is mostly a matter of this class.
 *
 * <p>The {@code //?} comments are Stonecutter conditions: each jar is built with the code of its
 * Minecraft version (see stonecutter.gradle.kts, which also renames what only changed name).
 */
public final class Versions {
	private Versions() {
	}

	/** Opens a screen ({@code null}: back to the game). */
	public static void setScreen(final @Nullable Screen screen) {
		//? if >=26.2 {
		Minecraft.getInstance().gui.setScreen(screen);
		//?} else {
		/*Minecraft.getInstance().setScreen(screen);
		*///?}
	}

	/** A key's name as it is on the keyboard: some versions write its letter in lower case. */
	public static String keyName(final KeyMapping key) {
		String name = key.getTranslatedKeyMessage().getString();
		return name.length() == 1 ? name.toUpperCase(Locale.ROOT) : name;
	}

	/** The screen open now ({@code null}: playing). */
	public static @Nullable Screen screen() {
		//? if >=26.2 {
		return Minecraft.getInstance().gui.screen();
		//?} else {
		/*return Minecraft.getInstance().screen;
		*///?}
	}

	/** Nothing drawn on it shows: RRLS gives such a one to the loading screens it hides. */
	public static boolean blank(final GuiGraphicsExtractor graphics) {
		//? if >=1.21.6 {
		return ((online.mistylauncher.client.mixin.GuiGraphicsAccessor)graphics).misty$state() == null;
		//?} else if >=1.20 {
		/*return graphics.bufferSource() == null;
		*///?} else {
		/*return false;
		*///?}
	}

	/** The overlay over the screens (the loading screen), or null. */
	public static @Nullable Overlay overlay() {
		//? if >=26.2 {
		return Minecraft.getInstance().gui.overlay();
		//?} else {
		/*return Minecraft.getInstance().getOverlay();
		*///?}
	}

	/** Sets the overlay over the screens (the loading screen). */
	public static void setOverlay(final @Nullable Overlay overlay) {
		//? if >=26.2 {
		Minecraft.getInstance().gui.setOverlay(overlay);
		//?} else {
		/*Minecraft.getInstance().setOverlay(overlay);
		*///?}
	}

	/** The subtitles drawn above the screens. */
	public static void extractDeferredSubtitles() {
		//? if >=26.2 {
		Minecraft.getInstance().gui.hud.extractDeferredSubtitles();
		//?} else if >=26.1 {
		/*Minecraft.getInstance().gui.extractDeferredSubtitles();
		*///?} else if >=1.21.9 {
		/*Minecraft.getInstance().gui.renderDeferredSubtitles();
		*///?}
		// before 1.21.9 the subtitles are drawn with the rest of the interface
	}

	/** Opens a page in the browser. */
	public static void openUri(final java.net.URI page) {
		//? if >=26.3 {
		com.mojang.blaze3d.Blaze3D.openUri(page);
		//?} else {
		/*net.minecraft.util.Util.getPlatform().openUri(page);
		*///?}
	}

	/** The interface is hidden (F1). */
	public static boolean guiHidden() {
		//? if >=26.2 {
		return Minecraft.getInstance().gui.hud.isHidden();
		//?} else {
		/*return Minecraft.getInstance().options.hideGui;
		*///?}
	}

	/** The player entity type. */
	public static EntityType<Player> playerType() {
		//? if >=26.2 {
		return net.minecraft.world.entity.EntityTypes.PLAYER;
		//?} else {
		/*return EntityType.PLAYER;
		*///?}
	}

	/** The game's Options screen, opened from a menu (not from a world). */
	public static Screen options(final Screen parent) {
		Minecraft minecraft = Minecraft.getInstance();
		//? if >=26.3 {
		return new OptionsScreen(parent, minecraft.options);
		//?} else if >=26.1 {
		/*return new OptionsScreen(parent, minecraft.options, false);
		*///?} else {
		/*return new OptionsScreen(parent, minecraft.options);
		*///?}
	}

	/** A player's id (a record since 1.21.9, a class with getters before). */
	public static java.util.UUID id(final com.mojang.authlib.GameProfile profile) {
		//? if >=1.21.9 {
		return profile.id();
		//?} else {
		/*return profile.getId();
		*///?}
	}

	/** A player's name. */
	public static String name(final com.mojang.authlib.GameProfile profile) {
		//? if >=1.21.9 {
		return profile.name();
		//?} else {
		/*return profile.getName();
		*///?}
	}

	/** A short message above the hotbar. */
	public static void overlayMessage(final Component message) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null) {
			return;
		}
		//? if >=26.1 {
		minecraft.player.sendOverlayMessage(message);
		//?} else {
		/*minecraft.player.displayClientMessage(message, true);
		*///?}
	}

	/** Whether the F3 screen is open. */
	public static boolean debugScreen() {
		//? if >=1.21.9 {
		return Minecraft.getInstance().debugEntries.isOverlayVisible();
		//?} else if >=1.20.2 {
		/*return Minecraft.getInstance().getDebugOverlay().showDebugScreen();
		*///?} else {
		/*return Minecraft.getInstance().options.renderDebug;
		*///?}
	}

	/** "1.21.1", "26.3"… */
	public static String minecraftVersion() {
		//? if >=1.21.6 {
		return net.minecraft.SharedConstants.getCurrentVersion().name();
		//?} else {
		/*return net.minecraft.SharedConstants.getCurrentVersion().getName();
		*///?}
	}

	/** An image pixel, in ARGB (ABGR before 1.21.2). */
	public static void setPixel(final com.mojang.blaze3d.platform.NativeImage image, final int x, final int y, final int argb) {
		//? if >=1.21.2 {
		image.setPixel(x, y, argb);
		//?} else {
		/*image.setPixelRGBA(x, y, argb & 0xFF00FF00 | (argb & 0xFF) << 16 | (argb >> 16) & 0xFF);
		*///?}
	}

	/** An image pixel, read in ARGB (stored ABGR before 1.21.2). */
	public static int getPixel(final com.mojang.blaze3d.platform.NativeImage image, final int x, final int y) {
		//? if >=1.21.2 {
		return image.getPixel(x, y);
		//?} else {
		/*int abgr = image.getPixelRGBA(x, y);
		return abgr & 0xFF00FF00 | (abgr & 0xFF) << 16 | (abgr >> 16) & 0xFF;
		*///?}
	}

	/**
	 * A notification at the top right, like the game's own (5 seconds). The toasts are kept by the
	 * Gui since 26.2, by a ToastManager since 1.21.2 and by a ToastComponent before; the kinds of
	 * toast were an enum before 1.20.3. Game thread only.
	 */
	public static void toast(final Component title, final Component message) {
		//? if >=26.2 {
		net.minecraft.client.gui.components.toasts.SystemToast.add(Minecraft.getInstance().gui.toastManager(),
			net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId.NARRATOR_TOGGLE, title, message);
		//?} else if >=1.21.2 {
		/*net.minecraft.client.gui.components.toasts.SystemToast.add(Minecraft.getInstance().getToastManager(),
			net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId.NARRATOR_TOGGLE, title, message);
		*///?} else if >=1.20.3 {
		/*net.minecraft.client.gui.components.toasts.SystemToast.add(Minecraft.getInstance().getToasts(),
			net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId.NARRATOR_TOGGLE, title, message);
		*///?} else {
		/*net.minecraft.client.gui.components.toasts.SystemToast.add(Minecraft.getInstance().getToasts(),
			net.minecraft.client.gui.components.toasts.SystemToast.SystemToastIds.NARRATOR_TOGGLE, title, message);
		*///?}
	}

	/** A dye's colour (RGB): from the game's tints since 26.4, an int since 1.21, three floats before. */
	public static int dyeColor(final net.minecraft.world.item.DyeColor dye) {
		//? if >=26.4 {
		/*return net.minecraft.util.CommonColors.TEXTURE_TINT_COLORS.pick(dye) & 0xFFFFFF;
		*///?} else if >=1.21 {
		return dye.getTextureDiffuseColor() & 0xFFFFFF;
		//?} else {
		/*float[] rgb = dye.getTextureDiffuseColors();
		return Math.round(rgb[0] * 255) << 16 | Math.round(rgb[1] * 255) << 8 | Math.round(rgb[2] * 255);
		*///?}
	}

	//? if <1.21.2 {
	/*// A model drawn in white, full: the colour given as an int since 1.21, as four floats before
	public static void renderModel(final net.minecraft.client.model.Model model, final com.mojang.blaze3d.vertex.PoseStack pose,
		final com.mojang.blaze3d.vertex.VertexConsumer buffer, final int light, final int overlay) {
		//? if >=1.21 {
		model.renderToBuffer(pose, buffer, light, overlay);
		//?} else {
		/^model.renderToBuffer(pose, buffer, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
		^///?}
	}
	*///?}

	//? if <1.21.2 {
	/*// the matrix of a pose stack scaled as the game's inventory does: its normals left as they are, or
	// turned with it since 1.20.5 (lit from behind otherwise)
	public static void scaleMatrix(final com.mojang.blaze3d.vertex.PoseStack stack, final float x, final float y, final float z) {
		//? if >=1.20.5 {
		stack.scale(x, y, z);
		//?} else if >=1.19.3 {
		/^stack.last().pose().mul(new org.joml.Matrix4f().scaling(x, y, z));
		^///?} else {
		/^stack.last().pose().multiply(com.mojang.math.Matrix4f.createScaleMatrix(x, y, z));
		^///?}
	}

	// the light on a player drawn by hand: from above, as in the game's inventory. Before 1.17 it had none
	// of its own, and the light of the items comes from the left: a face looking at you was in the shade
	public static void figureLight() {
		//? if >=1.17 {
		com.mojang.blaze3d.platform.Lighting.setupForEntityInInventory();
		//?} else {
		/^com.mojang.blaze3d.systems.RenderSystem.setupLevelDiffuseLighting(FIGURE_LIGHT_0, FIGURE_LIGHT_1, STRAIGHT);
		^///?}
	}
	*///?}

	//? if <1.17 {
	/*private static final com.mojang.math.Vector3f FIGURE_LIGHT_0 = new com.mojang.math.Vector3f(0.2F, -1.0F, -1.0F);
	private static final com.mojang.math.Vector3f FIGURE_LIGHT_1 = new com.mojang.math.Vector3f(-0.2F, -1.0F, 0.0F);
	private static final com.mojang.math.Matrix4f STRAIGHT = com.mojang.math.Matrix4f.createScaleMatrix(1.0F, 1.0F, 1.0F);
	*///?}

	/** The food of an item (null: not food): a data component since 1.20.5, the item's before. */
	public static net.minecraft.world.food.@org.jspecify.annotations.Nullable FoodProperties food(final net.minecraft.world.item.ItemStack stack) {
		//? if >=1.20.5 {
		return stack.get(net.minecraft.core.component.DataComponents.FOOD);
		//?} else {
		/*return stack.getItem().getFoodProperties();
		*///?}
	}

	/** The food points eating it gives. */
	public static int nutrition(final net.minecraft.world.food.FoodProperties food) {
		//? if >=1.20.5 {
		return food.nutrition();
		//?} else {
		/*return food.getNutrition();
		*///?}
	}

	/** The saturation eating it gives (given as a modifier before 1.20.5: nutrition × modifier × 2). */
	public static float saturation(final net.minecraft.world.food.FoodProperties food) {
		//? if >=1.20.5 {
		return food.saturation();
		//?} else {
		/*return food.getNutrition() * food.getSaturationModifier() * 2.0F;
		*///?}
	}

	/**
	 * What a container item (a shulker box) holds, put in {@code items}; false when it holds nothing
	 * (a data component since 1.20.5, its block entity's NBT before).
	 */
	public static boolean containerItems(final net.minecraft.world.item.ItemStack stack, final net.minecraft.core.NonNullList<net.minecraft.world.item.ItemStack> items) {
		//? if >=1.20.5 {
		net.minecraft.world.item.component.ItemContainerContents contents = stack.get(net.minecraft.core.component.DataComponents.CONTAINER);
		if (contents == null) {
			return false;
		}
		contents.copyInto(items);
		return true;
		//?} else {
		/*net.minecraft.nbt.CompoundTag tag = net.minecraft.world.item.BlockItem.getBlockEntityData(stack);
		if (tag == null || !tag.contains("Items", 9)) {
			return false;
		}
		net.minecraft.world.ContainerHelper.loadAllItems(tag, items);
		return true;
		*///?}
	}

	/** An effect's kind, as a holder (it is one since 1.20.5). */
	public static net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect(final net.minecraft.world.effect.MobEffectInstance effect) {
		//? if >=1.20.5 {
		return effect.getEffect();
		//?} else if >=1.17 {
		/*return net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect.getEffect());
		*///?} else {
		/*// no holders before 1.18.2: the effect itself
		return effect.getEffect();
		*///?}
	}

	/** The objective shown in the sidebar (the slots were numbers before 1.20.2: the sidebar's is 1). */
	public static net.minecraft.world.scores.@org.jspecify.annotations.Nullable Objective sidebar(final net.minecraft.world.scores.Scoreboard scoreboard) {
		//? if >=1.20.2 {
		return scoreboard.getDisplayObjective(net.minecraft.world.scores.DisplaySlot.SIDEBAR);
		//?} else {
		/*return scoreboard.getDisplayObjective(1);
		*///?}
	}

	/** A widget's tooltip under the mouse (widgets got their own in 1.19.3: none before). */
	public static void tooltip(final net.minecraft.client.gui.components.AbstractWidget widget, final net.minecraft.network.chat.Component text) {
		//? if >=1.19.3 {
		widget.setTooltip(net.minecraft.client.gui.components.Tooltip.create(text));
		//?}
	}

	//? if <1.19 {
	/*// the frames per second, before 1.19 only written in the game's F3 text ("60 fps T: ...")
	public static int fps() {
		String text = net.minecraft.client.Minecraft.getInstance().fpsString;
		int end = text.indexOf(' ');
		try {
			return Integer.parseInt(end < 0 ? text : text.substring(0, end));
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	// one item of a stack (copyWithCount came in 1.19)
	public static net.minecraft.world.item.ItemStack one(final net.minecraft.world.item.ItemStack stack) {
		net.minecraft.world.item.ItemStack copy = stack.copy();
		copy.setCount(1);
		return copy;
	}

	// the squared distance from a point to a box (0 inside it)
	public static double distanceToSqr(final net.minecraft.world.phys.AABB box, final net.minecraft.world.phys.Vec3 point) {
		double x = Math.max(Math.max(box.minX - point.x, point.x - box.maxX), 0.0);
		double y = Math.max(Math.max(box.minY - point.y, point.y - box.maxY), 0.0);
		double z = Math.max(Math.max(box.minZ - point.z, point.z - box.maxZ), 0.0);
		return x * x + y * y + z * z;
	}
	*///?}
}
