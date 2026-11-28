package thelm.packagedexcrafting.inventory;

import net.minecraft.core.Direction;
import net.neoforged.neoforge.transfer.item.ItemResource;
import thelm.packagedauto.inventory.SidedItemResourceHandlerWrapper;

public class CombinationCrafterItemResourceHandlerWrapper extends SidedItemResourceHandlerWrapper<CombinationCrafterItemResourceHandler> {

	public static final int[] INDICES = {0, 1};

	public CombinationCrafterItemResourceHandlerWrapper(CombinationCrafterItemResourceHandler itemHandler, Direction direction) {
		super(itemHandler, direction);
	}

	@Override
	public int[] getIndicesForDirection(Direction direction) {
		return INDICES;
	}

	@Override
	public boolean canInsertItem(int index, ItemResource resource, Direction direction) {
		return false;
	}

	@Override
	public boolean canExtractItem(int index, ItemResource resource, Direction direction) {
		return wrapped.blockEntity.isWorking ? index == 1 : true;
	}
}
