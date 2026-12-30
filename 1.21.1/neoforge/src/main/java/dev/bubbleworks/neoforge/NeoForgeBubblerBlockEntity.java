package dev.bubbleworks.neoforge;

import java.util.List;

import dev.bubbleworks.MechanicalBubblerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

class NeoForgeBubblerBlockEntity extends MechanicalBubblerBlockEntity {

	/** Items can only be put in. The way out is a bubble. */
	final IItemHandler itemInput = new InvWrapper(inventory) {
		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			return ItemStack.EMPTY;
		}
	};

	NeoForgeBubblerBlockEntity(BlockPos pos, BlockState state) {
		super(pos, state);
	}

	@Override
	protected boolean addSoapTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		return containedFluidTooltip(tooltip, isPlayerSneaking, tank.getCapability());
	}

	@Override
	public void invalidate() {
		super.invalidate();
		invalidateCapabilities();
	}
}
