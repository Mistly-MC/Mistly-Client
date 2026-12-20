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

package online.mistylauncher.legacy.mixin;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiListExtended;
import net.minecraft.client.gui.GuiSlot;
import online.mistylauncher.legacy.features.ServerGrid;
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
 * entries by index: the entry under the mouse, the content height and the scroll bar come from the
 * grid, and the entries are drawn here in their cells (their clicks: ServerColumnsListMixin).
 */
@Mixin(GuiSlot.class)
abstract class ServerColumnsSlotMixin implements ServerGrid.Cells {
	@Shadow
	public int width;

	@Shadow
	public int top;

	@Shadow
	public int bottom;

	@Shadow
	public int left;

	@Shadow
	@Final
	public int slotHeight;

	@Shadow
	public int headerPadding;

	@Shadow
	private boolean showSelectionBox;

	@Shadow
	public abstract int getListWidth();

	@Shadow
	protected abstract int getSize();

	@Shadow
	protected abstract boolean isSelected(int index);

	@Shadow
	public abstract int getAmountScrolled();

	@Shadow
	public abstract boolean isMouseYWithinSlotBounds(int mouseY);

	@Shadow
	protected abstract void updateItemPos(int index, int left, int top, float partialTicks);

	// the cells of the entries: row, column (-1: the whole row)
	private int[][] misty$cells() {
		GuiListExtended list = (GuiListExtended) (Object) this;
		List<Object> entries = new ArrayList<Object>();
		for (int i = 0; i < this.getSize(); i++) {
			entries.add(list.getListEntry(i));
		}
		return ServerGrid.cells(entries, ServerGrid.columns(this.width));
	}

	private int misty$cellX(final int[] cell) {
		int gridLeft = ServerGrid.gridLeft(this.left, this.width, this.getListWidth());
		return cell[1] < 0 ? gridLeft : gridLeft + cell[1] * (ServerGrid.columnWidth(this.width, this.getListWidth()) + ServerGrid.GAP);
	}

	private int misty$cellWidth(final int[] cell) {
		return cell[1] < 0 ? ServerGrid.gridWidth(this.width, this.getListWidth()) : ServerGrid.columnWidth(this.width, this.getListWidth());
	}

	private int misty$top(final int[] cell) {
		return this.top + 4 - this.getAmountScrolled() + this.headerPadding + cell[0] * this.slotHeight;
	}

	// the entry whose cell is under the mouse, -1 for none
	private int misty$find(final int[][] cells, final int mouseX, final int mouseY) {
		for (int i = 0; i < cells.length; i++) {
			int x = this.misty$cellX(cells[i]);
			int top = this.misty$top(cells[i]);
			if (mouseX >= x && mouseX <= x + this.misty$cellWidth(cells[i]) && mouseY >= top && mouseY < top + this.slotHeight) {
				return i;
			}
		}
		return -1;
	}

	@Override
	public int[] misty$box(final int index) {
		int[][] cells = this.misty$cells();
		if (index < 0 || index >= cells.length) {
			return null;
		}
		return new int[] { this.misty$cellX(cells[index]) + 2, this.misty$top(cells[index]) };
	}

	@Inject(method = "getSlotIndexFromScreenCoords", at = @At("HEAD"), cancellable = true)
	private void misty$slotAt(final int mouseX, final int mouseY, final CallbackInfoReturnable<Integer> cir) {
		if (ServerGrid.on(this)) {
			cir.setReturnValue(this.misty$find(this.misty$cells(), mouseX, mouseY));
		}
	}

	@Inject(method = "getContentHeight", at = @At("HEAD"), cancellable = true)
	private void misty$height(final CallbackInfoReturnable<Integer> cir) {
		if (ServerGrid.on(this)) {
			cir.setReturnValue(ServerGrid.rows(this.misty$cells()) * this.slotHeight + this.headerPadding);
		}
	}

	// the server list adds 30 to the scroll bar's place
	@Inject(method = "getScrollBarX", at = @At("HEAD"), cancellable = true)
	private void misty$scrollBar(final CallbackInfoReturnable<Integer> cir) {
		if (ServerGrid.on(this)) {
			cir.setReturnValue(ServerGrid.gridLeft(this.left, this.width, this.getListWidth()) + ServerGrid.gridWidth(this.width, this.getListWidth()) + 8 - 30);
		}
	}

	// the list draws its entries itself: drawn here in their cells instead
	@Inject(method = "drawSelectionBox", at = @At("HEAD"), cancellable = true)
	private void misty$draw(final int insideLeft, final int insideTop, final int mouseX, final int mouseY, final float partialTicks, final CallbackInfo ci) {
		if (!ServerGrid.on(this)) {
			return;
		}
		ci.cancel();
		GuiListExtended list = (GuiListExtended) (Object) this;
		int[][] cells = this.misty$cells();
		int height = this.slotHeight - 4;
		int hovered = this.isMouseYWithinSlotBounds(mouseY) ? this.misty$find(cells, mouseX, mouseY) : -1;
		for (int i = 0; i < cells.length; i++) {
			int top = this.misty$top(cells[i]);
			if (top > this.bottom || top + height < this.top) {
				this.updateItemPos(i, insideLeft, top, partialTicks);
				continue;
			}
			int x = this.misty$cellX(cells[i]);
			int cellWidth = this.misty$cellWidth(cells[i]);
			if (this.showSelectionBox && this.isSelected(i)) {
				Gui.drawRect(x, top - 2, x + cellWidth, top + height + 2, 0xFF808080);
				Gui.drawRect(x + 1, top - 1, x + cellWidth - 1, top + height + 1, 0xFF000000);
			}
			list.getListEntry(i).drawEntry(i, x + 2, top, cellWidth - 4, height, mouseX, mouseY, i == hovered, partialTicks);
		}
	}
}
