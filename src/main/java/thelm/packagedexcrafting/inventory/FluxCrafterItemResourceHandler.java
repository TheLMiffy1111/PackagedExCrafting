package thelm.packagedexcrafting.inventory;

import net.minecraft.core.Direction;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.item.ItemResource;
import thelm.packagedauto.inventory.BaseItemResourceHandler;
import thelm.packagedexcrafting.block.entity.FluxCrafterBlockEntity;

public class FluxCrafterItemResourceHandler extends BaseItemResourceHandler<FluxCrafterBlockEntity> {

	public FluxCrafterItemResourceHandler(FluxCrafterBlockEntity blockEntity) {
		super(blockEntity, 11);
	}

	@Override
	public boolean isValid(int index, ItemResource resource) {
		if(index == 10) {
			return ItemAccess.forStack(resource.toStack()).getCapability(Capabilities.Energy.ITEM) != null;
		}
		return false;
	}

	@Override
	public ResourceHandler<ItemResource> getWrapperForDirection(Direction side) {
		return wrapperMap.computeIfAbsent(side, s->new FluxCrafterItemResourceHandlerWrapper(this, s));
	}

	@Override
	public int get(int id) {
		return switch(id) {
		case 0 -> blockEntity.progress;
		case 1 -> blockEntity.progressReq;
		case 2 -> blockEntity.isWorking ? 1 : 0;
		case 3 -> blockEntity.getEnergyStorage().getAmountAsInt();
		default -> 0;
		};
	}

	@Override
	public void set(int id, int value) {
		switch(id) {
		case 0 -> blockEntity.progress = value;
		case 1 -> blockEntity.progressReq = value;
		case 2 -> blockEntity.isWorking = value != 0;
		case 3 -> blockEntity.getEnergyStorage().setEnergyStored(value);
		}
	}

	@Override
	public int getCount() {
		return 4;
	}
}
