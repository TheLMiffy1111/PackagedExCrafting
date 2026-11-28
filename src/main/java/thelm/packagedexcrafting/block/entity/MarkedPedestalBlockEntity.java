package thelm.packagedexcrafting.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import thelm.packagedauto.block.entity.BaseBlockEntity;
import thelm.packagedexcrafting.inventory.MarkedPedestalItemResourceHandler;

public class MarkedPedestalBlockEntity extends BaseBlockEntity {

	public MarkedPedestalBlockEntity(BlockPos pos, BlockState state) {
		super(PackagedExCraftingBlockEntities.MARKED_PEDESTAL.get(), pos, state);
		setItemHandler(new MarkedPedestalItemResourceHandler(this));
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("block.packagedexcrafting.marked_pedestal");
	}

	public void ejectItem() {
		ItemStack stack = itemHandler.getStack(0);
		itemHandler.setStack(0, ItemStack.EMPTY);
		if(!stack.isEmpty()) {
			double dx = level.getRandom().nextFloat()/2+0.25;
			double dy = level.getRandom().nextFloat()/2+0.75;
			double dz = level.getRandom().nextFloat()/2+0.25;
			ItemEntity itemEntity = new ItemEntity(level, worldPosition.getX()+dx, worldPosition.getY()+dy, worldPosition.getZ()+dz, stack);
			itemEntity.setDefaultPickUpDelay();
			level.addFreshEntity(itemEntity);
		}
	}

	@Override
	public int getComparatorSignal() {
		return itemHandler.getStack(0).isEmpty() ? 0 : 15;
	}

	@Override
	protected void loadSync(ValueInput input) {
		super.loadSync(input);
		itemHandler.deserialize(input);
	}

	@Override
	protected void saveSync(ValueOutput output) {
		super.saveSync(output);
		itemHandler.serialize(output);
	}

	@Override
	public AbstractContainerMenu createMenu(int windowId, Inventory inventory, Player player) {
		return null;
	}
}
