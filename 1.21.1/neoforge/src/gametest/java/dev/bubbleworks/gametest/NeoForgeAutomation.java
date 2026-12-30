package dev.bubbleworks.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

public class NeoForgeAutomation implements Automation {

	private static IItemHandler items(Level level, BlockPos pos) {
		return level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.NORTH);
	}

	private static IFluidHandler fluids(Level level, BlockPos pos) {
		return level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.NORTH);
	}

	@Override
	public int insert(Level level, BlockPos pos, ItemStack stack) {
		return stack.getCount() - ItemHandlerHelper.insertItem(items(level, pos), stack, false)
			.getCount();
	}

	@Override
	public int extract(Level level, BlockPos pos, ItemStack stack) {
		IItemHandler items = items(level, pos);
		int extracted = 0;
		for (int slot = 0; slot < items.getSlots(); slot++)
			extracted += items.extractItem(slot, stack.getCount(), false)
				.getCount();
		return extracted;
	}

	@Override
	public int fill(Level level, BlockPos pos, Fluid fluid, int amount) {
		return fluids(level, pos).fill(new FluidStack(fluid, amount), FluidAction.EXECUTE);
	}

	@Override
	public int count(Level level, BlockPos pos, Fluid fluid) {
		IFluidHandler fluids = fluids(level, pos);
		int amount = 0;
		for (int tank = 0; tank < fluids.getTanks(); tank++)
			if (fluids.getFluidInTank(tank)
				.is(fluid))
				amount += fluids.getFluidInTank(tank)
					.getAmount();
		return amount;
	}
}
