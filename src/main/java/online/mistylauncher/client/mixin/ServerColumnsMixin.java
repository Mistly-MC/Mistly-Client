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

package online.mistylauncher.client.mixin;

import java.util.List;
import net.minecraft.client.gui.components.AbstractSelectionList;
import online.mistylauncher.client.features.ServerGrid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if >=1.21.9 {
import java.util.function.Predicate;
import net.minecraft.client.gui.navigation.ScreenDirection;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

/**
 * Server columns: the server list's entries in a grid (see ServerGrid). Only the server list, and
 * only with the option on: every other list keeps the game's layout.
 *
 * Since 1.21.9 the entries have their own place: the grid places them after the game (the height
 * and the scroll bar follow). Before, the list draws and finds them by index: the row top, the
 * entry under the mouse, the content height and the scroll bar come from the grid, and each entry
 * is drawn moved to its column.
 */
@Mixin(AbstractSelectionList.class)
// E: the list's entry type (AbstractSelectionList.Entry, not visible here since 1.20.5)
abstract class ServerColumnsMixin<E> {
	@Shadow
	public abstract List<E> children();

	@Shadow
	public abstract int getRowWidth();

	//? if >=1.21.9 {
	@Inject(method = "repositionEntries", at = @At("TAIL"))
	private void misty$place(final CallbackInfo ci) {
		if (ServerGrid.on(this)) {
			ServerGrid.layout((ServerSelectionList) (Object) this, true);
		}
	}

	@Inject(method = "addEntry(Lnet/minecraft/client/gui/components/AbstractSelectionList$Entry;I)I", at = @At("RETURN"))
	private void misty$placeAdded(final CallbackInfoReturnable<Integer> cir) {
		if (ServerGrid.on(this)) {
			ServerGrid.layout((ServerSelectionList) (Object) this, true);
		}
	}

	@Inject(method = "contentHeight", at = @At("HEAD"), cancellable = true)
	private void misty$height(final CallbackInfoReturnable<Integer> cir) {
		if (ServerGrid.on(this)) {
			cir.setReturnValue(ServerGrid.layout((ServerSelectionList) (Object) this, false) + 4);
		}
	}

	@Inject(method = "scrollBarX", at = @At("HEAD"), cancellable = true)
	private void misty$scrollBar(final CallbackInfoReturnable<Integer> cir) {
		if (ServerGrid.on(this)) {
			cir.setReturnValue(ServerGrid.gridRight((ServerSelectionList) (Object) this) + 8);
		}
	}

	// the arrow keys: up and down change the row, left and right the column
	@Inject(method = "nextEntry(Lnet/minecraft/client/gui/navigation/ScreenDirection;Ljava/util/function/Predicate;Lnet/minecraft/client/gui/components/AbstractSelectionList$Entry;)Lnet/minecraft/client/gui/components/AbstractSelectionList$Entry;",
		at = @At("HEAD"), cancellable = true)
	private void misty$next(final ScreenDirection direction, final Predicate<E> allowed, @Coerce final @Nullable E from, final CallbackInfoReturnable<E> cir) {
		if (from != null && ServerGrid.on(this)) {
			ServerSelectionList list = (ServerSelectionList) (Object) this;
			cir.setReturnValue(ServerGrid.next(this.children(), ServerGrid.columns(list.getWidth()), direction, allowed, from));
		}
	}
	//?}

	//? if <1.21.9 {
	/*@Shadow
	@org.spongepowered.asm.mixin.Final
	protected int itemHeight;

	@Shadow
	protected int headerHeight;

	@Shadow
	protected abstract boolean isSelectedItem(int index);

	// the list's place and scroll, whose names changed
	//? if <1.20.3 {
	/^@Shadow
	protected int x0;

	@Shadow
	protected int y0;

	@Shadow
	protected int y1;

	@Shadow
	protected int width;

	private int misty$x() {
		return this.x0;
	}

	private int misty$y() {
		return this.y0;
	}

	private int misty$width() {
		return this.width;
	}
	^///?} else {
	private int misty$x() {
		return ((net.minecraft.client.gui.components.AbstractWidget) (Object) this).getX();
	}

	private int misty$y() {
		return ((net.minecraft.client.gui.components.AbstractWidget) (Object) this).getY();
	}

	private int misty$width() {
		return ((net.minecraft.client.gui.components.AbstractWidget) (Object) this).getWidth();
	}
	//?}

	private int misty$scroll() {
		//? if >=1.21.4 {
		return (int) ((AbstractSelectionList<?>) (Object) this).scrollAmount();
		//?} else {
		/^return (int) ((AbstractSelectionList<?>) (Object) this).getScrollAmount();
		^///?}
	}

	// the cells of the entries (row, column), and the left of each one kept for their clicks
	private int[][] misty$cells() {
		List<E> entries = this.children();
		int columns = ServerGrid.columns(this.misty$width());
		int[][] cells = ServerGrid.cells(entries, columns);
		int[] lefts = new int[cells.length];
		for (int i = 0; i < cells.length; i++) {
			lefts[i] = this.misty$cellX(cells[i]) + 2;
		}
		ServerGrid.remember(entries, lefts, this.misty$x() + this.misty$width() / 2 - this.getRowWidth() / 2 + 2);
		return cells;
	}

	private int misty$cellX(final int[] cell) {
		int left = ServerGrid.gridLeft(this.misty$x(), this.misty$width(), this.getRowWidth());
		return cell[1] < 0 ? left : left + cell[1] * (ServerGrid.columnWidth(this.misty$width(), this.getRowWidth()) + ServerGrid.GAP);
	}

	private int misty$cellWidth(final int[] cell) {
		return cell[1] < 0 ? ServerGrid.gridWidth(this.misty$width(), this.getRowWidth()) : ServerGrid.columnWidth(this.misty$width(), this.getRowWidth());
	}

	private int misty$top(final int[] cell) {
		return this.misty$y() + 4 - this.misty$scroll() + this.headerHeight + cell[0] * this.itemHeight;
	}

	@Inject(method = "getRowTop", at = @At("HEAD"), cancellable = true)
	private void misty$rowTop(final int index, final CallbackInfoReturnable<Integer> cir) {
		if (ServerGrid.on(this)) {
			int[][] cells = this.misty$cells();
			if (index >= 0 && index < cells.length) {
				cir.setReturnValue(this.misty$top(cells[index]));
			}
		}
	}

	// the entry whose cell is under the mouse
	private E misty$find(final int[][] cells, final double mouseX, final double mouseY) {
		for (int i = 0; i < cells.length; i++) {
			int x = this.misty$cellX(cells[i]);
			int top = this.misty$top(cells[i]);
			if (mouseX >= x && mouseX <= x + this.misty$cellWidth(cells[i]) && mouseY >= top && mouseY < top + this.itemHeight) {
				return this.children().get(i);
			}
		}
		return null;
	}

	@Inject(method = "getEntryAtPosition", at = @At("HEAD"), cancellable = true)
	private void misty$entryAt(final double mouseX, final double mouseY, final CallbackInfoReturnable<E> cir) {
		if (!ServerGrid.on(this)) {
			return;
		}
		cir.setReturnValue(this.misty$find(this.misty$cells(), mouseX, mouseY));
	}

	//? if >=1.21.4 {
	@Inject(method = "contentHeight", at = @At("HEAD"), cancellable = true)
	private void misty$height(final CallbackInfoReturnable<Integer> cir) {
		if (ServerGrid.on(this)) {
			cir.setReturnValue(ServerGrid.rows(this.misty$cells()) * this.itemHeight + this.headerHeight + 4);
		}
	}

	@Inject(method = "scrollBarX", at = @At("HEAD"), cancellable = true)
	private void misty$scrollBar(final CallbackInfoReturnable<Integer> cir) {
		if (ServerGrid.on(this)) {
			cir.setReturnValue(this.misty$gridRight() + 8);
		}
	}
	//?} else {
	/^@Inject(method = "getMaxPosition", at = @At("HEAD"), cancellable = true)
	private void misty$height(final CallbackInfoReturnable<Integer> cir) {
		if (ServerGrid.on(this)) {
			cir.setReturnValue(ServerGrid.rows(this.misty$cells()) * this.itemHeight + this.headerHeight);
		}
	}

	@Inject(method = "getScrollbarPosition", at = @At("HEAD"), cancellable = true)
	private void misty$scrollBar(final CallbackInfoReturnable<Integer> cir) {
		if (ServerGrid.on(this)) {
			cir.setReturnValue(this.misty$gridRight() + 8 - SCROLL_BAR_SHIFT);
		}
	}
	^///?}

	// until 1.20.5 the server list adds 30 to the scroll bar's place
	//? if <1.20.5 {
	/^private static final int SCROLL_BAR_SHIFT = 30;
	^///?} else {
	private static final int SCROLL_BAR_SHIFT = 0;
	//?}

	private int misty$gridRight() {
		return ServerGrid.gridLeft(this.misty$x(), this.misty$width(), this.getRowWidth()) + ServerGrid.gridWidth(this.misty$width(), this.getRowWidth());
	}

	//? if <1.19.4 {
	/^// the list draws its entries itself: drawn here in their cells instead
	@Shadow
	private boolean renderSelection;

	@Shadow
	protected abstract boolean isFocused();

	@Inject(method = "renderList", at = @At("HEAD"), cancellable = true)
	private void misty$draw(final com.mojang.blaze3d.vertex.PoseStack pose, final int listX, final int listY, final int mouseX, final int mouseY, final float delta, final org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		if (!ServerGrid.on(this)) {
			return;
		}
		ci.cancel();
		int[][] cells = this.misty$cells();
		int height = this.itemHeight - 4;
		AbstractSelectionList<?> list = (AbstractSelectionList<?>) (Object) this;
		E hovered = list.isMouseOver(mouseX, mouseY) ? this.misty$find(cells, mouseX, mouseY) : null;
		for (int i = 0; i < cells.length; i++) {
			int top = this.misty$top(cells[i]);
			if (top + this.itemHeight < this.y0 || top > this.y1) {
				continue;
			}
			int x = this.misty$cellX(cells[i]);
			int width = this.misty$cellWidth(cells[i]);
			E entry = this.children().get(i);
			if (this.renderSelection && this.isSelectedItem(i)) {
				net.minecraft.client.gui.GuiComponent.fill(pose, x, top - 2, x + width, top + height + 2, this.isFocused() ? -1 : -8355712);
				net.minecraft.client.gui.GuiComponent.fill(pose, x + 1, top - 1, x + width - 1, top + height + 1, -16777216);
			}
			((AbstractSelectionList.Entry<?>) entry).render(pose, i, top, x + 2, width - 4, height, mouseX, mouseY, entry == hovered, delta);
		}
	}
	^///?}

	// each entry drawn moved to its column: its contents, its selection box (drawn around the
	// list's middle by the game) and the mouse, for its hover effects
	//? if >=1.21.6 {
	@com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "renderListItems", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/components/AbstractSelectionList;renderItem(Lnet/minecraft/client/gui/GuiGraphics;IIFIIIII)V"))
	private void misty$drawCell(final AbstractSelectionList<?> list, final net.minecraft.client.gui.GuiGraphics graphics, final int mouseX, final int mouseY, final float delta,
			final int index, final int left, final int top, final int width, final int height, final com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
		int[] cell = ServerGrid.on(this) ? this.misty$cell(index) : null;
		if (cell == null) {
			original.call(list, graphics, mouseX, mouseY, delta, index, left, top, width, height);
			return;
		}
		int cellWidth = this.misty$cellWidth(cell);
		int shift = this.misty$cellX(cell) - this.misty$x() - (this.misty$width() - cellWidth) / 2;
		graphics.pose().pushMatrix();
		graphics.pose().translate(shift, 0.0F);
		original.call(list, graphics, mouseX - shift, mouseY, delta, index, this.misty$cellX(cell) + 2 - shift, top, cellWidth, height);
		graphics.pose().popMatrix();
	}
	//?}
	//? if >=1.20 <1.21.6 {
	/^@com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = { "renderList", "renderListItems" }, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/components/AbstractSelectionList;renderItem(Lnet/minecraft/client/gui/GuiGraphics;IIFIIIII)V"))
	private void misty$drawCell(final AbstractSelectionList<?> list, final net.minecraft.client.gui.GuiGraphics graphics, final int mouseX, final int mouseY, final float delta,
			final int index, final int left, final int top, final int width, final int height, final com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
		int[] cell = ServerGrid.on(this) ? this.misty$cell(index) : null;
		if (cell == null) {
			original.call(list, graphics, mouseX, mouseY, delta, index, left, top, width, height);
			return;
		}
		int cellWidth = this.misty$cellWidth(cell);
		int shift = this.misty$cellX(cell) - this.misty$x() - (this.misty$width() - cellWidth) / 2;
		graphics.pose().pushPose();
		graphics.pose().translate((float) shift, 0.0F, 0.0F);
		original.call(list, graphics, mouseX - shift, mouseY, delta, index, this.misty$cellX(cell) + 2 - shift, top, cellWidth, height);
		graphics.pose().popPose();
	}
	^///?}
	//? if >=1.19.4 <1.20 {
	/^@com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "renderList", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/components/AbstractSelectionList;renderItem(Lcom/mojang/blaze3d/vertex/PoseStack;IIFIIIII)V"))
	private void misty$drawCell(final AbstractSelectionList<?> list, final com.mojang.blaze3d.vertex.PoseStack pose, final int mouseX, final int mouseY, final float delta,
			final int index, final int left, final int top, final int width, final int height, final com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
		int[] cell = ServerGrid.on(this) ? this.misty$cell(index) : null;
		if (cell == null) {
			original.call(list, pose, mouseX, mouseY, delta, index, left, top, width, height);
			return;
		}
		int cellWidth = this.misty$cellWidth(cell);
		int shift = this.misty$cellX(cell) - this.misty$x() - (this.misty$width() - cellWidth) / 2;
		pose.pushPose();
		pose.translate(shift, 0.0, 0.0);
		original.call(list, pose, mouseX - shift, mouseY, delta, index, this.misty$cellX(cell) + 2 - shift, top, cellWidth, height);
		pose.popPose();
	}
	^///?}

	//? if >=1.19.4 {
	private int[] misty$cell(final int index) {
		int[][] cells = this.misty$cells();
		return index >= 0 && index < cells.length ? cells[index] : null;
	}

	// the arrow keys: up and down change the row, left and right the column
	@Inject(method = "nextEntry(Lnet/minecraft/client/gui/navigation/ScreenDirection;Ljava/util/function/Predicate;Lnet/minecraft/client/gui/components/AbstractSelectionList$Entry;)Lnet/minecraft/client/gui/components/AbstractSelectionList$Entry;",
		at = @At("HEAD"), cancellable = true)
	private void misty$next(final net.minecraft.client.gui.navigation.ScreenDirection direction, final java.util.function.Predicate<E> allowed, @org.spongepowered.asm.mixin.injection.Coerce final E from, final CallbackInfoReturnable<E> cir) {
		if (from != null && ServerGrid.on(this)) {
			cir.setReturnValue(ServerGrid.next(this.children(), ServerGrid.columns(this.misty$width()), direction, allowed, from));
		}
	}
	//?}
	*///?}
}
