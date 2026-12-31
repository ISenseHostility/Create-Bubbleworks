package dev.bubbleworks.fabric;

import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidInventoryProvider;
import com.zurrtum.create.infrastructure.items.ItemInventoryProvider;

import dev.bubbleworks.MechanicalBubblerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

class FabricBubblerBlock extends LandingBlock implements ItemInventoryProvider<MechanicalBubblerBlockEntity>,
	FluidInventoryProvider<MechanicalBubblerBlockEntity> {

	FabricBubblerBlock(Properties properties) {
		super(properties);
	}

	@Override
	public Container getInventory(LevelAccessor level, BlockPos pos, BlockState state, MechanicalBubblerBlockEntity be,
		Direction side) {
		return be.inventory;
	}

	@Override
	public FluidInventory getFluidInventory(LevelAccessor level, BlockPos pos, BlockState state,
		MechanicalBubblerBlockEntity be, Direction side) {
		return be.tank.getCapability();
	}
}
