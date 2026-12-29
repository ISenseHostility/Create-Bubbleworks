package dev.bubbleworks.forge;

import java.util.List;

import dev.bubbleworks.MechanicalBubblerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;

class ForgeBubblerBlockEntity extends MechanicalBubblerBlockEntity {

	/** Items can only be put in. The way out is a bubble. */
	private LazyOptional<IItemHandler> itemInput = createItemInput();

	ForgeBubblerBlockEntity(BlockPos pos, BlockState state) {
		super(pos, state);
	}

	private LazyOptional<IItemHandler> createItemInput() {
		return LazyOptional.of(() -> new InvWrapper(inventory) {
			@Override
			public ItemStack extractItem(int slot, int amount, boolean simulate) {
				return ItemStack.EMPTY;
			}
		});
	}

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
		if (capability == ForgeCapabilities.ITEM_HANDLER)
			return itemInput.cast();
		if (capability == ForgeCapabilities.FLUID_HANDLER)
			return tank.getCapability()
				.cast();
		return super.getCapability(capability, side);
	}

	@Override
	protected boolean addSoapTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		return containedFluidTooltip(tooltip, isPlayerSneaking, tank.getCapability()
			.cast());
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		itemInput.invalidate();
	}

	@Override
	public void reviveCaps() {
		super.reviveCaps();
		itemInput = createItemInput();
	}
}
