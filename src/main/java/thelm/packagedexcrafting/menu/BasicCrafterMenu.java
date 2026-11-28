package thelm.packagedexcrafting.menu;

import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.transfer.item.ResourceHandlerSlot;
import thelm.packagedauto.menu.BaseMenu;
import thelm.packagedauto.slot.RemoveOnlySlot;
import thelm.packagedexcrafting.block.entity.BasicCrafterBlockEntity;
import thelm.packagedexcrafting.slot.BasicCrafterRemoveOnlySlot;

public class BasicCrafterMenu extends BaseMenu<BasicCrafterBlockEntity> {

	public BasicCrafterMenu(int windowId, Inventory inventory, BasicCrafterBlockEntity blockEntity) {
		super(PackagedExCraftingMenus.BASIC_CRAFTER.get(), windowId, inventory, blockEntity);
		addSlot(new ResourceHandlerSlot(itemHandler, itemHandler, 10, 8, 53));
		for(int i = 0; i < 3; ++i) {
			for(int j = 0; j < 3; ++j) {
				addSlot(new BasicCrafterRemoveOnlySlot(blockEntity, i*3+j, 44+j*18, 17+i*18));
			}
		}
		addSlot(new RemoveOnlySlot(itemHandler, itemHandler, 9, 134, 35));
		setupPlayerInventory();
	}
}
