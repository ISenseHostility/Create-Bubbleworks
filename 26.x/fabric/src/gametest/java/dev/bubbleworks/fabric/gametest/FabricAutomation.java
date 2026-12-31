package dev.bubbleworks.fabric.gametest;

import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.scrollValue.ServerScrollValueBehaviour;
import com.zurrtum.create.foundation.fluid.FluidHelper;
import com.zurrtum.create.foundation.item.ItemHelper;
import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidStack;

import dev.bubbleworks.gametest.Automation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

public class FabricAutomation implements Automation {

	private static final int DROPLETS = 81;

	private static Container items(Level level, BlockPos pos) {
		return ItemHelper.getInventory(level, pos, null, null, Direction.NORTH);
	}

	private static FluidInventory fluids(Level level, BlockPos pos) {
		return FluidHelper.getFluidInventory(level, pos, null, null, Direction.NORTH);
	}

	@Override
	public int insert(Level level, BlockPos pos, ItemStack stack) {
		return items(level, pos).insert(stack, Direction.NORTH);
	}

	@Override
	public int extract(Level level, BlockPos pos, ItemStack stack) {
		return items(level, pos).extract(stack, Direction.NORTH);
	}

	@Override
	public int fill(Level level, BlockPos pos, Fluid fluid, int amount) {
		return fluids(level, pos).insert(new FluidStack(fluid, amount * DROPLETS), Direction.NORTH) / DROPLETS;
	}

	@Override
	public int count(Level level, BlockPos pos, Fluid fluid) {
		return fluids(level, pos).count(new FluidStack(fluid, Integer.MAX_VALUE)) / DROPLETS;
	}

	@Override
	public void setMotorSpeed(Level level, BlockPos pos, int rpm) {
		((CreativeMotorBlockEntity) level.getBlockEntity(pos)).getBehaviour(ServerScrollValueBehaviour.TYPE)
			.setValue(rpm);
	}
}
