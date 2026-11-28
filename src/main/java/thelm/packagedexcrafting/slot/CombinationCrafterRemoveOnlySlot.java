package thelm.packagedexcrafting.slot;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ResourceHandlerSlot;
import thelm.packagedexcrafting.block.entity.CombinationCrafterBlockEntity;

//Code from CoFHCore
public class CombinationCrafterRemoveOnlySlot extends ResourceHandlerSlot {

	public final CombinationCrafterBlockEntity blockEntity;

	public CombinationCrafterRemoveOnlySlot(CombinationCrafterBlockEntity blockEntity, int index, int x, int y) {
		super(blockEntity.getItemHandler(), blockEntity.getItemHandler(), index, x, y);
		this.blockEntity = blockEntity;
	}

	@Override
	public boolean mayPickup(Player player) {
		return !blockEntity.isWorking;
	}

	@Override
	public boolean mayPlace(ItemStack stack) {
		return false;
	}
}
