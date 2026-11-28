package thelm.packagedexcrafting.menu;

import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.transfer.item.ResourceHandlerSlot;
import thelm.packagedauto.menu.BaseMenu;
import thelm.packagedauto.slot.RemoveOnlySlot;
import thelm.packagedexcrafting.block.entity.FluxCrafterBlockEntity;
import thelm.packagedexcrafting.slot.FluxCrafterRemoveOnlySlot;

public class FluxCrafterMenu extends BaseMenu<FluxCrafterBlockEntity> {

	public FluxCrafterMenu(int windowId, Inventory inventory, FluxCrafterBlockEntity blockEntity) {
		super(PackagedExCraftingMenus.FLUX_CRAFTER.get(), windowId, inventory, blockEntity);
		addSlot(new ResourceHandlerSlot(itemHandler, itemHandler, 10, 8, 53));
		for(int i = 0; i < 3; ++i) {
			for(int j = 0; j < 3; ++j) {
				addSlot(new FluxCrafterRemoveOnlySlot(blockEntity, i*3+j, 44+j*18, 17+i*18));
			}
		}
		addSlot(new RemoveOnlySlot(itemHandler, itemHandler, 9, 134, 35));
		setupPlayerInventory();
	}
}
