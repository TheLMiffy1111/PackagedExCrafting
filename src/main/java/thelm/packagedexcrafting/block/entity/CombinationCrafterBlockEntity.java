package thelm.packagedexcrafting.block.entity;

import java.util.ArrayList;
import java.util.List;

import com.google.common.base.Predicates;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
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
import thelm.packagedauto.inventory.BaseItemResourceHandler;
import thelm.packagedauto.util.MiscHelper;
import thelm.packagedexcrafting.inventory.CombinationCrafterItemResourceHandler;
import thelm.packagedexcrafting.menu.CombinationCrafterMenu;
import thelm.packagedexcrafting.recipe.ICombinationPackageRecipeInfo;

public class CombinationCrafterBlockEntity extends BaseBlockEntity implements IPackageCraftingMachine {

	public static int energyCapacity = 5000000;
	public static boolean drawMEEnergy = false;

	public final ResourceHandler<ItemResource> ejectSlots;
	public final ResourceHandler<ItemResource> outputSlot;

	public int requiredPedestals = 0;
	public boolean isWorking = false;
	public long energyReq = 0;
	public long remainingProgress = 0;
	public int energyUsage = 0;
	public ICombinationPackageRecipeInfo currentRecipe;
	public List<BlockPos> pedestals = new ArrayList<>();

	public CombinationCrafterBlockEntity(BlockPos pos, BlockState state) {
		super(PackagedExCraftingBlockEntities.COMBINATION_CRAFTER.get(), pos, state);
		setItemHandler(new CombinationCrafterItemResourceHandler(this));
		setEnergyStorage(new EnergyStorage(this, energyCapacity));
		ejectSlots = RangedResourceHandler.of(this::getItemHandler, 0, 2);
		outputSlot = RangedResourceHandler.ofSingleIndex(this::getItemHandler, 1);
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("block.packagedexcrafting.combination_crafter");
	}

	public Component getMessage() {
		if(isWorking) {
			return null;
		}
		int usablePedestals = getEmptyPedestals().size();
		MutableComponent message = Component.translatable("block.packagedexcrafting.combination_crafter.pedestals.usable", usablePedestals);
		if(requiredPedestals > 0) {
			message.append("\n");
			message.append(Component.translatable("block.packagedexcrafting.combination_crafter.pedestals.required", requiredPedestals));
		}
		return message;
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
		if(!isBusy() && recipeInfo.isValid() && recipeInfo instanceof ICombinationPackageRecipeInfo recipe) {
			List<ItemStack> pedestalInputs = recipe.getPedestalInputs();
			List<BlockPos> emptyPedestals = getEmptyPedestals();
			requiredPedestals = Math.max(requiredPedestals, pedestalInputs.size());
			if(emptyPedestals.size() >= pedestalInputs.size()) {
				pedestals.clear();
				pedestals.addAll(emptyPedestals.subList(0, pedestalInputs.size()));
				currentRecipe = recipe;
				isWorking = true;
				energyReq = remainingProgress = recipe.getEnergyRequired();
				energyUsage = recipe.getEnergyUsage();
				itemHandler.setStack(0, recipe.getCoreInput());
				for(int i = 0; i < pedestals.size(); ++i) {
					((MarkedPedestalBlockEntity)level.getBlockEntity(pedestals.get(i))).getItemHandler().
					setStack(0, pedestalInputs.get(i).copy());
				}
				setChanged();
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean isBusy() {
		return isWorking || !itemHandler.getStacks().subList(0, 2).stream().allMatch(ItemStack::isEmpty);
	}

	protected void tickProcess() {
		if(pedestals.stream().map(level::getBlockEntity).anyMatch(be->!(be instanceof MarkedPedestalBlockEntity) || be.isRemoved())) {
			endProcess();
		}
		else {
			try(Transaction transaction = Transaction.openRoot()) {
				int energy = energyStorage.extract((int)Math.min(energyUsage, remainingProgress), transaction);
				transaction.commit();
				remainingProgress -= energy;
			}
			if(!level.isClientSide()) {
				spawnParticles(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | level.getRandom().nextInt()), worldPosition, 1.15, 2);
				if(shouldSpawnItemParticles()) {
					for(BlockPos pedestalPos : pedestals) {
						ItemStack stack = ((MarkedPedestalBlockEntity)level.getBlockEntity(pedestalPos)).getItemHandler().getStack(0);
						if(!stack.isEmpty()) {
							spawnItemParticles(pedestalPos, ItemStackTemplate.fromNonEmptyStack(stack));
						}
					}
				}
			}
		}
	}

	protected void finishProcess() {
		if(currentRecipe == null) {
			endProcess();
			return;
		}
		if(pedestals.stream().map(level::getBlockEntity).anyMatch(be->!(be instanceof MarkedPedestalBlockEntity) || be.isRemoved())) {
			endProcess();
			return;
		}
		for(BlockPos pedestalPos : pedestals) {
			BaseItemResourceHandler<?> pedestalInv = ((MarkedPedestalBlockEntity)level.getBlockEntity(pedestalPos)).getItemHandler();
			pedestalInv.setStack(0, MiscHelper.INSTANCE.getContainerItem(pedestalInv.getStack(0)));
			spawnParticles(ParticleTypes.SMOKE, pedestalPos, 1.1, 20);
		}
		itemHandler.setStack(0, ItemStack.EMPTY);
		spawnParticles(ParticleTypes.END_ROD, worldPosition, 1.1, 50);
		itemHandler.setStack(1, currentRecipe.getOutput());
		endProcess();
	}

	public void endProcess() {
		energyReq = 0;
		remainingProgress = 0;
		energyUsage = 0;
		pedestals.stream().map(level::getBlockEntity).
		filter(be->be instanceof MarkedPedestalBlockEntity && !be.isRemoved()).
		forEach(be->((MarkedPedestalBlockEntity)be).ejectItem());
		pedestals.clear();
		isWorking = false;
		currentRecipe = null;
		setChanged();
	}

	protected List<BlockPos> getEmptyPedestals() {
		return BlockPos.betweenClosedStream(worldPosition.offset(-3, 0, -3), worldPosition.offset(3, 0, 3)).map(pos->{
			if(level.getBlockEntity(pos) instanceof MarkedPedestalBlockEntity pedestal && pedestal.getItemHandler().getStack(0).isEmpty()) {
				return pos.immutable();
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
		EnergyHandler itemEnergyStorage = ItemAccess.forHandlerIndex(itemHandler, 2).getCapability(Capabilities.Energy.ITEM);
		if(itemEnergyStorage != null) {
			EnergyHandlerUtil.move(itemEnergyStorage, energyStorage, energyStorage.getMaxInsert(), null);
		}
	}

	protected <T extends ParticleOptions> void spawnParticles(T particle, BlockPos pos, double yOffset, int count) {
		if(level == null || level.isClientSide()) {
			return;
		}
		ServerLevel level = (ServerLevel)this.level;
		double x = pos.getX()+0.5;
		double y = pos.getY()+yOffset;
		double z = pos.getZ()+0.5;
		level.sendParticles(particle, x, y, z, count, 0, 0, 0, 0.1);
	}

	protected void spawnItemParticles(BlockPos pedestalPos, ItemStackTemplate stack) {
		if(level == null || level.isClientSide()) {
			return;
		}
		ServerLevel level = (ServerLevel)this.level;
		double x = pedestalPos.getX() + level.getRandom().nextDouble()*0.2 + 0.4;
		double y = pedestalPos.getY() + level.getRandom().nextDouble()*0.2 + 1.4;
		double z = pedestalPos.getZ() + level.getRandom().nextDouble()*0.2 + 0.4;
		double velX = worldPosition.getX() - pedestalPos.getX();
		double velY = 0.25;
		double velZ = worldPosition.getZ() - pedestalPos.getZ();
		level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, stack), x, y, z, 0, velX, velY, velZ, 0.18);
	}

	protected boolean shouldSpawnItemParticles() {
		return remainingProgress < energyUsage*40;
	}

	@Override
	public int getComparatorSignal() {
		if(isWorking) {
			return 1;
		}
		if(!itemHandler.getStacks().subList(0, 2).stream().allMatch(ItemStack::isEmpty)) {
			return 15;
		}
		return 0;
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if(isWorking) {
			endProcess();
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		isWorking = input.getBooleanOr("working", false);
		remainingProgress = input.getLongOr("progress", 0);
		energyReq = input.getLongOr("energy_req", 0);
		energyUsage = input.getIntOr("energy_usage", 0);
		currentRecipe = input.read("recipe", IPackageRecipeInfo.CODEC).
				filter(ICombinationPackageRecipeInfo.class::isInstance).
				map(ICombinationPackageRecipeInfo.class::cast).
				orElse(null);
		if(currentRecipe != null) {
			pedestals.clear();
			pedestals.addAll(input.read("pedestals", BlockPos.CODEC.listOf()).orElse(List.of()));
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putBoolean("working", isWorking);
		output.putLong("progress", remainingProgress);
		output.putLong("energy_req", energyReq);
		output.putInt("energy_usage", energyUsage);
		if(currentRecipe != null) {
			output.store("recipe", IPackageRecipeInfo.CODEC, currentRecipe);
			output.store("pedestals", BlockPos.CODEC.listOf(), pedestals);
		}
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
		return (int)(scale * (energyReq-remainingProgress) / energyReq);
	}

	@Override
	public AbstractContainerMenu createMenu(int windowId, Inventory inventory, Player player) {
		sync(false);
		return new CombinationCrafterMenu(windowId, inventory, this);
	}
}
