package thelm.packagedexcrafting.inventory;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.item.ItemResource;
import thelm.packagedauto.inventory.BaseItemResourceHandler;
import thelm.packagedexcrafting.block.entity.CombinationCrafterBlockEntity;

public class CombinationCrafterItemResourceHandler extends BaseItemResourceHandler<CombinationCrafterBlockEntity> {

	public CombinationCrafterItemResourceHandler(CombinationCrafterBlockEntity blockEntity) {
		super(blockEntity, 3);
	}

	@Override
	protected void onContentsChanged(int index, ItemStack previousContents) {
		if(index < 2) {
			sync(false);
		}
	}

	@Override
	public boolean isValid(int index, ItemResource resource) {
		if(index == 2) {
			return ItemAccess.forStack(resource.toStack()).getCapability(Capabilities.Energy.ITEM) != null;
		}
		return false;
	}

	@Override
	public ResourceHandler<ItemResource> getWrapperForDirection(Direction side) {
		return wrapperMap.computeIfAbsent(side, s->new CombinationCrafterItemResourceHandlerWrapper(this, s));
	}

	@Override
	public int get(int id) {
		return switch(id) {
		case 0 -> (int)(blockEntity.energyReq & 0xFFFFFFFFL);
		case 1 -> (int)(blockEntity.remainingProgress & 0xFFFFFFFFL);
		case 2 -> (int)(blockEntity.energyReq >>> 32);
		case 3 -> (int)(blockEntity.remainingProgress >>> 32);
		case 4 -> blockEntity.isWorking ? 1 : 0;
		case 5 -> blockEntity.getEnergyStorage().getAmountAsInt();
		default -> 0;
		};
	}

	@Override
	public void set(int id, int value) {
		switch(id) {
		case 0 -> blockEntity.energyReq = (blockEntity.energyReq | 0xFFFFFFFFL) & value;
		case 1 -> blockEntity.remainingProgress = (blockEntity.remainingProgress | 0xFFFFFFFFL) & value;
		case 2 -> blockEntity.energyReq = (blockEntity.energyReq | 0xFFFFFFFF00000000L) & ((long)value << 32 | 0xFFFFFFFFL);
		case 3 -> blockEntity.remainingProgress = (blockEntity.remainingProgress | 0xFFFFFFFF00000000L) & ((long)value << 32 | 0xFFFFFFFFL);
		case 4 -> blockEntity.isWorking = value != 0;
		case 5 -> blockEntity.getEnergyStorage().setEnergyStored(value);
		}
	}

	@Override
	public int getCount() {
		return 6;
	}
}
