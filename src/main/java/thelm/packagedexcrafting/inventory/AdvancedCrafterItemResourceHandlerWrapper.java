package thelm.packagedexcrafting.inventory;

import java.util.stream.IntStream;

import net.minecraft.core.Direction;
import net.neoforged.neoforge.transfer.item.ItemResource;
import thelm.packagedauto.inventory.SidedItemResourceHandlerWrapper;

public class AdvancedCrafterItemResourceHandlerWrapper extends SidedItemResourceHandlerWrapper<AdvancedCrafterItemResourceHandler> {

	public static final int[] INDICES = IntStream.rangeClosed(0, 25).toArray();

	public AdvancedCrafterItemResourceHandlerWrapper(AdvancedCrafterItemResourceHandler wrapped, Direction direction) {
		super(wrapped, direction);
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
		return wrapped.blockEntity.isWorking ? index == 25 : true;
	}
}
