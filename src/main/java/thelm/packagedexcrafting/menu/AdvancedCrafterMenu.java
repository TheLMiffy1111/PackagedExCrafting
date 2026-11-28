package thelm.packagedexcrafting.menu;

import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.transfer.item.ResourceHandlerSlot;
import thelm.packagedauto.menu.BaseMenu;
import thelm.packagedauto.slot.RemoveOnlySlot;
import thelm.packagedexcrafting.block.entity.AdvancedCrafterBlockEntity;
import thelm.packagedexcrafting.slot.AdvancedCrafterRemoveOnlySlot;

public class AdvancedCrafterMenu extends BaseMenu<AdvancedCrafterBlockEntity> {

	public AdvancedCrafterMenu(int windowId, Inventory inventory, AdvancedCrafterBlockEntity blockEntity) {
		super(PackagedExCraftingMenus.ADVANCED_CRAFTER.get(), windowId, inventory, blockEntity);
		addSlot(new ResourceHandlerSlot(itemHandler, itemHandler, 26, 8, 71));
		for(int i = 0; i < 5; ++i) {
			for(int j = 0; j < 5; ++j) {
				addSlot(new AdvancedCrafterRemoveOnlySlot(blockEntity, i*5+j, 44+j*18, 17+i*18));
			}
		}
		addSlot(new RemoveOnlySlot(itemHandler, itemHandler, 25, 170, 53));
		setupPlayerInventory();
	}

	@Override
	public int getPlayerInvX() {
		return 19;
	}

	@Override
	public int getPlayerInvY() {
		return 120;
	}
}
