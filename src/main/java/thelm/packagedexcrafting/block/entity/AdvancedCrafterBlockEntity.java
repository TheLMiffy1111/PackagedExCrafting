package thelm.packagedexcrafting.block.entity;

import java.util.List;

import com.blakebr0.extendedcrafting.api.TableCraftingInput;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.RangedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandlerUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import thelm.packagedauto.api.IPackageCraftingMachine;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.block.PackagedAutoBlocks;
import thelm.packagedauto.block.entity.BaseBlockEntity;
import thelm.packagedauto.energy.EnergyStorage;
import thelm.packagedexcrafting.inventory.AdvancedCrafterItemResourceHandler;
import thelm.packagedexcrafting.menu.AdvancedCrafterMenu;
import thelm.packagedexcrafting.recipe.ITablePackageRecipeInfo;

public class AdvancedCrafterBlockEntity extends BaseBlockEntity implements IPackageCraftingMachine {

	public static int energyCapacity = 5000;
	public static int energyReq = 1000;
	public static int energyUsage = 125;
	public static boolean drawMEEnergy = true;

	public final ResourceHandler<ItemResource> ejectSlots;
	public final ResourceHandler<ItemResource> outputSlot;

	public boolean isWorking = false;
	public int remainingProgress = 0;
	public ITablePackageRecipeInfo currentRecipe;

	public AdvancedCrafterBlockEntity(BlockPos pos, BlockState state) {
		super(PackagedExCraftingBlockEntities.ADVANCED_CRAFTER.get(), pos, state);
		setItemHandler(new AdvancedCrafterItemResourceHandler(this));
		setEnergyStorage(new EnergyStorage(this, energyCapacity));
		ejectSlots = RangedResourceHandler.of(this::getItemHandler, 0, 26);
		outputSlot = RangedResourceHandler.ofSingleIndex(this::getItemHandler, 25);
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("block.packagedexcrafting.advanced_crafter");
	}

	@Override
	public void tick() {
		if(!level.isClientSide()) {
			if(isWorking) {
				tickProcess();
				if(remainingProgress <= 0) {
					finishProcess();
					ejectItems();
				}
			}
			chargeEnergy();
			if(level.getGameTime() % 8 == 0) {
				ejectItems();
			}
		}
	}

	@Override
	public boolean acceptPackage(IPackageRecipeInfo recipeInfo, List<ItemStack> stacks, Direction direction) {
		if(!isBusy() && recipeInfo.isValid() && recipeInfo instanceof ITablePackageRecipeInfo recipe) {
			if(recipe.getTier() == 2) {
				ItemStack slotStack = itemHandler.getStack(25);
				ItemStack outputStack = recipe.getOutput();
				if(slotStack.isEmpty() || ItemStack.isSameItemSameComponents(slotStack, outputStack) && slotStack.getCount()+outputStack.getCount() <= outputStack.getMaxStackSize()) {
					currentRecipe = recipe;
					isWorking = true;
					remainingProgress = energyReq;
					TableCraftingInput matrix = recipe.getMatrix();
					for(int i = 0; i < matrix.height(); ++i) {
						for(int j = 0; j < matrix.width(); ++j) {
							itemHandler.setStack(i*5+j, matrix.getItem(i*matrix.width()+j).copy());
						}
					}
					setChanged();
					return true;
				}
			}
		}
		return false;
	}

	@Override
	public boolean isBusy() {
		return isWorking || !itemHandler.getStacks().subList(0, 25).stream().allMatch(ItemStack::isEmpty);
	}

	protected void tickProcess() {
		try(Transaction transaction = Transaction.openRoot()) {
			int energy = energyStorage.extract(Math.min(energyUsage, remainingProgress), transaction);
			transaction.commit();
			remainingProgress -= energy;
		}
	}

	protected void finishProcess() {
		if(currentRecipe == null) {
			endProcess();
			return;
		}
		if(itemHandler.getStack(25).isEmpty()) {
			itemHandler.setStack(25, currentRecipe.getOutput());
		}
		else {
			itemHandler.getStack(25).grow(currentRecipe.getOutput().getCount());
		}
		List<ItemStack> remainingItems = currentRecipe.getRemainingItems();
		TableCraftingInput matrix = currentRecipe.getMatrix();
		for(int i = 0; i < matrix.height(); ++i) {
			for(int j = 0; j < matrix.width(); ++j) {
				itemHandler.setStack(i*5+j, remainingItems.get(i*matrix.width()+j));
			}
		}
		endProcess();
	}

	public void endProcess() {
		remainingProgress = 0;
		isWorking = false;
		currentRecipe = null;
		setChanged();
	}

	protected void ejectItems() {
		ResourceHandler<ItemResource> slots = isWorking ? outputSlot : ejectSlots;
		for(Direction direction : Direction.values()) {
			BlockPos offsetPos = worldPosition.relative(direction);
			Block block = level.getBlockState(offsetPos).getBlock();
			ResourceHandler<ItemResource> itemHandler = level.getCapability(Capabilities.Item.BLOCK, offsetPos, direction.getOpposite());
			if(block != PackagedAutoBlocks.UNPACKAGER.get() && itemHandler != null) {
				int moveCount = 0;
				for(int i = 0; i < slots.size(); ++i) {
					moveCount += slots.getAmountAsInt(i);
				}
				if(moveCount > 0) {
					ResourceHandlerUtil.moveStacking(slots, itemHandler, _->true, moveCount, null);
				}
			}
		}
	}

	protected void chargeEnergy() {
		EnergyHandler itemEnergyStorage = ItemAccess.forHandlerIndex(itemHandler, 26).getCapability(Capabilities.Energy.ITEM);
		if(itemEnergyStorage != null) {
			EnergyHandlerUtil.move(itemEnergyStorage, energyStorage, energyStorage.getMaxInsert(), null);
		}
	}

	@Override
	public int getComparatorSignal() {
		if(isWorking) {
			return 1;
		}
		if(!itemHandler.getStacks().subList(0, 26).stream().allMatch(ItemStack::isEmpty)) {
			return 15;
		}
		return 0;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		isWorking = input.getBooleanOr("working", false);
		remainingProgress = input.getIntOr("progress", 0);
		currentRecipe = input.read("recipe", IPackageRecipeInfo.CODEC).
				filter(ITablePackageRecipeInfo.class::isInstance).
				map(ITablePackageRecipeInfo.class::cast).
				filter(r->r.getTier() == 2).
				orElse(null);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putBoolean("working", isWorking);
		output.putInt("progress", remainingProgress);
		output.storeNullable("recipe", IPackageRecipeInfo.CODEC, currentRecipe);
	}

	public int getScaledEnergy(int scale) {
		if(energyStorage.getCapacityAsInt() <= 0) {
			return 0;
		}
		return Math.min(scale * energyStorage.getAmountAsInt() / energyStorage.getCapacityAsInt(), scale);
	}

	public int getScaledProgress(int scale) {
		if(remainingProgress <= 0 || energyReq <= 0) {
			return 0;
		}
		return scale * (energyReq-remainingProgress) / energyReq;
	}

	@Override
	public AbstractContainerMenu createMenu(int windowId, Inventory inventory, Player player) {
		sync(false);
		return new AdvancedCrafterMenu(windowId, inventory, this);
	}
}
