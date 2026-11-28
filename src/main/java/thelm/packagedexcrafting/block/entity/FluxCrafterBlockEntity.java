package thelm.packagedexcrafting.block.entity;

import java.util.List;

import com.blakebr0.extendedcrafting.tileentity.FluxAlternatorTileEntity;
import com.google.common.base.Predicates;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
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
import thelm.packagedexcrafting.inventory.FluxCrafterItemResourceHandler;
import thelm.packagedexcrafting.menu.FluxCrafterMenu;
import thelm.packagedexcrafting.recipe.IFluxPackageRecipeInfo;

public class FluxCrafterBlockEntity extends BaseBlockEntity implements IPackageCraftingMachine {

	public static int energyCapacity = 5000;
	public static int energyReq = 500;
	public static int energyUsage = 100;
	public static boolean drawMEEnergy = true;

	public final ResourceHandler<ItemResource> ejectSlots;
	public final ResourceHandler<ItemResource> outputSlot;

	public boolean isWorking = false;
	public int progressReq = 0;
	public int progress = 0;
	public int alternatorUsage = 0;
	public int remainingProgress = 0;
	public IFluxPackageRecipeInfo currentRecipe;

	public FluxCrafterBlockEntity(BlockPos pos, BlockState state) {
		super(PackagedExCraftingBlockEntities.FLUX_CRAFTER.get(), pos, state);
		setItemHandler(new FluxCrafterItemResourceHandler(this));
		setEnergyStorage(new EnergyStorage(this, energyCapacity));
		ejectSlots = RangedResourceHandler.of(this::getItemHandler, 0, 10);
		outputSlot = RangedResourceHandler.ofSingleIndex(this::getItemHandler, 9);
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("block.packagedexcrafting.flux_crafter");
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
		if(!isBusy() && recipeInfo.isValid() && recipeInfo instanceof IFluxPackageRecipeInfo recipe) {
			ItemStack slotStack = itemHandler.getStack(9);
			ItemStack outputStack = recipe.getOutput();
			if(slotStack.isEmpty() || ItemStack.isSameItemSameComponents(slotStack, outputStack) && slotStack.getCount()+outputStack.getCount() <= outputStack.getMaxStackSize()) {
				currentRecipe = recipe;
				isWorking = true;
				progressReq = recipe.getEnergyRequired();
				alternatorUsage = recipe.getEnergyUsage();
				remainingProgress = energyReq;
				CraftingInput matrix = recipe.getMatrix();
				for(int i = 0; i < matrix.height(); ++i) {
					for(int j = 0; j < matrix.width(); ++j) {
						itemHandler.setStack(i*3+j, matrix.getItem(i*matrix.width()+j).copy());
					}
				}
				setChanged();
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean isBusy() {
		return isWorking || !itemHandler.getStacks().subList(0, 9).stream().allMatch(ItemStack::isEmpty);
	}

	protected void tickProcess() {
		if(progress < progressReq) {
			List<FluxAlternatorTileEntity> alternators = getAlternators();
			int alternatorCount = alternators.size();
			try(Transaction transaction = Transaction.openRoot()) {
				for(FluxAlternatorTileEntity alternator : alternators) {
					alternator.getEnergy().extract(alternatorUsage, transaction);
					BlockPos alternatorPos = alternator.getBlockPos();
					Direction direction = alternator.getBlockState().getOptionalValue(BlockStateProperties.FACING).orElse(Direction.UP);
					if(level.isEmptyBlock(alternatorPos.relative(direction))) {
						sendAlternatorParticles(alternatorPos, direction);
					}
				}
				transaction.commit();
			}
			progress += alternatorCount*alternatorUsage;
		}
		if(progress >= progressReq) {
			progress = progressReq;
			try(Transaction transaction = Transaction.openRoot()) {
				int energy = energyStorage.extract(Math.min(energyUsage, remainingProgress), transaction);
				transaction.commit();
				remainingProgress -= energy;
			}
		}
	}

	protected void finishProcess() {
		if(currentRecipe == null) {
			endProcess();
			return;
		}
		if(itemHandler.getStack(9).isEmpty()) {
			itemHandler.setStack(9, currentRecipe.getOutput());
		}
		else {
			itemHandler.getStack(9).grow(currentRecipe.getOutput().getCount());
		}
		CraftingInput matrix = currentRecipe.getMatrix();
		for(int i = 0; i < matrix.height(); ++i) {
			for(int j = 0; j < matrix.width(); ++j) {
				itemHandler.setStack(i*3+j, ItemStack.EMPTY);
			}
		}
		endProcess();
	}

	public void endProcess() {
		progressReq = 0;
		progress = 0;
		alternatorUsage = 0;
		remainingProgress = 0;
		isWorking = false;
		currentRecipe = null;
		setChanged();
	}

	protected List<FluxAlternatorTileEntity> getAlternators() {
		return BlockPos.betweenClosedStream(worldPosition.offset(-3, -3, -3), worldPosition.offset(3, 3, 3)).map(pos->{
			if(level.getBlockEntity(pos) instanceof FluxAlternatorTileEntity alternator && alternator.getEnergy().getAmountAsInt() >= alternatorUsage) {
				return alternator;
			}
			return null;
		}).filter(Predicates.notNull()).toList();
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
		EnergyHandler itemEnergyStorage = ItemAccess.forHandlerIndex(itemHandler, 10).getCapability(Capabilities.Energy.ITEM);
		if(itemEnergyStorage != null) {
			EnergyHandlerUtil.move(itemEnergyStorage, energyStorage, energyStorage.getMaxInsert(), null);
		}
	}

	protected void sendAlternatorParticles(BlockPos pos, Direction direction) {
		if(level == null || level.isClientSide()) {
			return;
		}
		ServerLevel level = (ServerLevel)this.level;
		double x = pos.getX()+direction.getStepX()*0.5+0.5;
		double y = pos.getY()+direction.getStepY()*0.625+0.375;
		double z = pos.getZ()+direction.getStepZ()*0.5+0.5;
		level.sendParticles(DustParticleOptions.REDSTONE, x, y, z, 1, 0, 0, 0, 0.1);
	}

	@Override
	public int getComparatorSignal() {
		if(isWorking) {
			return 1;
		}
		if(!itemHandler.getStacks().subList(0, 10).stream().allMatch(ItemStack::isEmpty)) {
			return 15;
		}
		return 0;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		isWorking = input.getBooleanOr("working", false);
		progressReq = input.getIntOr("progress_req", 0);
		progress = input.getIntOr("progress", 0);
		alternatorUsage = input.getIntOr("alternator_usage", 0);
		remainingProgress = input.getIntOr("energy_progress", 0);
		currentRecipe = input.read("recipe", IPackageRecipeInfo.CODEC).
				filter(IFluxPackageRecipeInfo.class::isInstance).
				map(IFluxPackageRecipeInfo.class::cast).
				orElse(null);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putBoolean("working", isWorking);
		output.putInt("progress_req", progressReq);
		output.putInt("progress", progress);
		output.putInt("alternator_usage", alternatorUsage);
		output.putInt("energy_progress", remainingProgress);
		output.storeNullable("recipe", IPackageRecipeInfo.CODEC, currentRecipe);
	}

	public int getScaledEnergy(int scale) {
		if(energyStorage.getCapacityAsInt() <= 0) {
			return 0;
		}
		return Math.min(scale * energyStorage.getAmountAsInt() / energyStorage.getCapacityAsInt(), scale);
	}

	public int getScaledProgress(int scale) {
		if(progress <= 0 || progressReq <= 0) {
			return 0;
		}
		return scale * progress / progressReq;
	}

	@Override
	public AbstractContainerMenu createMenu(int windowId, Inventory inventory, Player player) {
		sync(false);
		return new FluxCrafterMenu(windowId, inventory, this);
	}
}
