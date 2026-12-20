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
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.components.AbstractSelectionList;
import online.mistylauncher.client.features.ServerGrid;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Server columns: the server list's entries in a grid (see ServerGrid). Only the server list, and
 * only with the option on: every other list keeps the game's layout. The list draws and finds its
 * entries by index: the row top, the entry under the mouse, the content height and the scroll bar
 * come from the grid, and the entries are drawn here in their cells.
 */
@Mixin(AbstractSelectionList.class)
abstract class ServerColumnsMixin<E extends AbstractSelectionList.Entry<E>> {
	@Shadow
	@Final
	protected int itemHeight;

	@Shadow
	protected int headerHeight;

	@Shadow
	protected int x0;

	@Shadow
	protected int y0;

	@Shadow
	protected int y1;

	@Shadow
	protected int width;

	@Shadow
	private boolean renderSelection;

	@Shadow
	public abstract List<E> children();

	@Shadow
	public abstract int getRowWidth();

	@Shadow
	public abstract double getScrollAmount();

	@Shadow
	protected abstract boolean isSelectedItem(int index);

	@Shadow
	protected abstract boolean isFocused();

	@Shadow
	public abstract boolean isMouseOver(double mouseX, double mouseY);

	// the cells of the entries (row, column), and the left of each one kept for their clicks
	private int[][] misty$cells() {
		List<E> entries = this.children();
		int[][] cells = ServerGrid.cells(entries, ServerGrid.columns(this.width));
		int[] lefts = new int[cells.length];
		for (int i = 0; i < cells.length; i++) {
			lefts[i] = this.misty$cellX(cells[i]) + 2;
		}
		ServerGrid.remember(entries, lefts, this.x0 + this.width / 2 - this.getRowWidth() / 2 + 2);
		return cells;
	}

	private int misty$cellX(final int[] cell) {
		int left = ServerGrid.gridLeft(this.x0, this.width, this.getRowWidth());
		return cell[1] < 0 ? left : left + cell[1] * (ServerGrid.columnWidth(this.width, this.getRowWidth()) + ServerGrid.GAP);
	}

	private int misty$cellWidth(final int[] cell) {
		return cell[1] < 0 ? ServerGrid.gridWidth(this.width, this.getRowWidth()) : ServerGrid.columnWidth(this.width, this.getRowWidth());
	}

	private int misty$top(final int[] cell) {
		return this.y0 + 4 - (int) this.getScrollAmount() + this.headerHeight + cell[0] * this.itemHeight;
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

	@Inject(method = "getRowTop", at = @At("HEAD"), cancellable = true)
	private void misty$rowTop(final int index, final CallbackInfoReturnable<Integer> cir) {
		if (ServerGrid.on(this)) {
			int[][] cells = this.misty$cells();
			if (index >= 0 && index < cells.length) {
				cir.setReturnValue(this.misty$top(cells[index]));
			}
		}
	}

	@Inject(method = "getEntryAtPosition", at = @At("HEAD"), cancellable = true)
	private void misty$entryAt(final double mouseX, final double mouseY, final CallbackInfoReturnable<E> cir) {
		if (ServerGrid.on(this)) {
			cir.setReturnValue(this.misty$find(this.misty$cells(), mouseX, mouseY));
		}
	}

	@Inject(method = "getMaxPosition", at = @At("HEAD"), cancellable = true)
	private void misty$height(final CallbackInfoReturnable<Integer> cir) {
		if (ServerGrid.on(this)) {
			cir.setReturnValue(ServerGrid.rows(this.misty$cells()) * this.itemHeight + this.headerHeight);
		}
	}

	// the server list adds 30 to the scroll bar's place
	@Inject(method = "getScrollbarPosition", at = @At("HEAD"), cancellable = true)
	private void misty$scrollBar(final CallbackInfoReturnable<Integer> cir) {
		if (ServerGrid.on(this)) {
			cir.setReturnValue(ServerGrid.gridLeft(this.x0, this.width, this.getRowWidth()) + ServerGrid.gridWidth(this.width, this.getRowWidth()) + 8 - 30);
		}
	}

	// the list draws its entries itself: drawn here in their cells instead
	@Inject(method = "renderList", at = @At("HEAD"), cancellable = true)
	private void misty$draw(final int listX, final int listY, final int mouseX, final int mouseY, final float delta, final CallbackInfo ci) {
		if (!ServerGrid.on(this)) {
			return;
		}
		ci.cancel();
		int[][] cells = this.misty$cells();
		int height = this.itemHeight - 4;
		E hovered = this.isMouseOver(mouseX, mouseY) ? this.misty$find(cells, mouseX, mouseY) : null;
		for (int i = 0; i < cells.length; i++) {
			int top = this.misty$top(cells[i]);
			if (top + this.itemHeight < this.y0 || top > this.y1) {
				continue;
			}
			int x = this.misty$cellX(cells[i]);
			int cellWidth = this.misty$cellWidth(cells[i]);
			E entry = this.children().get(i);
			if (this.renderSelection && this.isSelectedItem(i)) {
				GuiComponent.fill(x, top - 2, x + cellWidth, top + height + 2, this.isFocused() ? -1 : -8355712);
				GuiComponent.fill(x + 1, top - 1, x + cellWidth - 1, top + height + 1, -16777216);
			}
			entry.render(i, top, x + 2, cellWidth - 4, height, mouseX, mouseY, entry == hovered, delta);
		}
	}
}
