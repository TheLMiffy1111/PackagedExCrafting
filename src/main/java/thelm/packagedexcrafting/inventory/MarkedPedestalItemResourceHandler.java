package thelm.packagedexcrafting.inventory;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import thelm.packagedauto.inventory.BaseItemResourceHandler;
import thelm.packagedexcrafting.block.entity.MarkedPedestalBlockEntity;

public class MarkedPedestalItemResourceHandler extends BaseItemResourceHandler<MarkedPedestalBlockEntity> {

	public MarkedPedestalItemResourceHandler(MarkedPedestalBlockEntity blockEntity) {
		super(blockEntity, 1);
	}

	@Override
	protected void onContentsChanged(int index, ItemStack previousContents) {
		sync(false);
	}

	@Override
	public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
		return 0;
	}

	@Override
	public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
		return 0;
	}
}
