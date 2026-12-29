package dev.bubbleworks.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

public class ForgeAutomation implements Automation {

	private static <T> T find(Level level, BlockPos pos, Capability<T> capability) {
		return level.getBlockEntity(pos)
			.getCapability(capability, Direction.NORTH)
			.orElseThrow(() -> new IllegalStateException("missing capability"));
	}

	@Override
	public int insert(Level level, BlockPos pos, ItemStack stack) {
		IItemHandler items = find(level, pos, ForgeCapabilities.ITEM_HANDLER);
		return stack.getCount() - ItemHandlerHelper.insertItem(items, stack, false)
			.getCount();
	}

	@Override
	public int extract(Level level, BlockPos pos, ItemStack stack) {
		IItemHandler items = find(level, pos, ForgeCapabilities.ITEM_HANDLER);
		int extracted = 0;
		for (int slot = 0; slot < items.getSlots(); slot++)
			extracted += items.extractItem(slot, stack.getCount(), false)
				.getCount();
		return extracted;
	}

	@Override
	public int fill(Level level, BlockPos pos, Fluid fluid, int amount) {
		return find(level, pos, ForgeCapabilities.FLUID_HANDLER).fill(new FluidStack(fluid, amount), FluidAction.EXECUTE);
	}

	@Override
	public int count(Level level, BlockPos pos, Fluid fluid) {
		IFluidHandler fluids = find(level, pos, ForgeCapabilities.FLUID_HANDLER);
		int amount = 0;
		for (int tank = 0; tank < fluids.getTanks(); tank++)
			if (fluids.getFluidInTank(tank)
				.getFluid() == fluid)
				amount += fluids.getFluidInTank(tank)
					.getAmount();
		return amount;
	}
}
