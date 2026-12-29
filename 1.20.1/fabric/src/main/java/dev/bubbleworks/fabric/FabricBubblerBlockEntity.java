package dev.bubbleworks.fabric;

import java.util.List;

import dev.bubbleworks.MechanicalBubblerBlockEntity;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SidedStorageBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

class FabricBubblerBlockEntity extends MechanicalBubblerBlockEntity implements SidedStorageBlockEntity {

	/** Items can only be put in. The way out is a bubble. */
	private final Storage<ItemVariant> itemInput =
		FilteringStorage.insertOnlyOf(InventoryStorage.of(inventory, null));

	FabricBubblerBlockEntity(BlockPos pos, BlockState state) {
		super(pos, state);
	}

	@Override
	public Storage<ItemVariant> getItemStorage(Direction side) {
		return itemInput;
	}

	@Override
	public Storage<FluidVariant> getFluidStorage(Direction side) {
		return tank.getCapability();
	}

	@Override
	protected boolean addSoapTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		return containedFluidTooltip(tooltip, isPlayerSneaking, tank.getCapability());
	}
}
