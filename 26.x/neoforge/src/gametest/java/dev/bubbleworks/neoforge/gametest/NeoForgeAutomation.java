package dev.bubbleworks.neoforge.gametest;

import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import dev.bubbleworks.gametest.Automation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public class NeoForgeAutomation implements Automation {

	private static ResourceHandler<ItemResource> items(Level level, BlockPos pos) {
		return level.getCapability(Capabilities.Item.BLOCK, pos, Direction.NORTH);
	}

	private static ResourceHandler<FluidResource> fluids(Level level, BlockPos pos) {
		return level.getCapability(Capabilities.Fluid.BLOCK, pos, Direction.NORTH);
	}

	@Override
	public int insert(Level level, BlockPos pos, ItemStack stack) {
		try (Transaction transaction = Transaction.openRoot()) {
			int moved = items(level, pos).insert(ItemResource.of(stack), stack.getCount(), transaction);
			transaction.commit();
			return moved;
		}
	}

	@Override
	public int extract(Level level, BlockPos pos, ItemStack stack) {
		try (Transaction transaction = Transaction.openRoot()) {
			int moved = items(level, pos).extract(ItemResource.of(stack), stack.getCount(), transaction);
			transaction.commit();
			return moved;
		}
	}

	@Override
	public int fill(Level level, BlockPos pos, Fluid fluid, int amount) {
		try (Transaction transaction = Transaction.openRoot()) {
			int moved = fluids(level, pos).insert(FluidResource.of(fluid), amount, transaction);
			transaction.commit();
			return moved;
		}
	}

	@Override
	public int count(Level level, BlockPos pos, Fluid fluid) {
		ResourceHandler<FluidResource> fluids = fluids(level, pos);
		int amount = 0;
		for (int tank = 0; tank < fluids.size(); tank++)
			if (fluids.getResource(tank)
				.is(fluid))
				amount += fluids.getAmountAsInt(tank);
		return amount;
	}

	@Override
	public void setMotorSpeed(Level level, BlockPos pos, int rpm) {
		((CreativeMotorBlockEntity) level.getBlockEntity(pos)).getBehaviour(ScrollValueBehaviour.TYPE)
			.setValue(rpm);
	}
}
