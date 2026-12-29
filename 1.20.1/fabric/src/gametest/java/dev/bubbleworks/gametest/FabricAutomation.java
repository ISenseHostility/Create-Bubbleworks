package dev.bubbleworks.gametest;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

public class FabricAutomation implements Automation {

	private static final int DROPLETS = 81;

	@Override
	public int insert(Level level, BlockPos pos, ItemStack stack) {
		try (Transaction transaction = Transaction.openOuter()) {
			long moved = ItemStorage.SIDED.find(level, pos, Direction.NORTH)
				.insert(ItemVariant.of(stack), stack.getCount(), transaction);
			transaction.commit();
			return (int) moved;
		}
	}

	@Override
	public int extract(Level level, BlockPos pos, ItemStack stack) {
		try (Transaction transaction = Transaction.openOuter()) {
			long moved = ItemStorage.SIDED.find(level, pos, Direction.NORTH)
				.extract(ItemVariant.of(stack), stack.getCount(), transaction);
			transaction.commit();
			return (int) moved;
		}
	}

	@Override
	public int fill(Level level, BlockPos pos, Fluid fluid, int amount) {
		try (Transaction transaction = Transaction.openOuter()) {
			long moved = FluidStorage.SIDED.find(level, pos, Direction.NORTH)
				.insert(FluidVariant.of(fluid), (long) amount * DROPLETS, transaction);
			transaction.commit();
			return (int) (moved / DROPLETS);
		}
	}

	@Override
	public int count(Level level, BlockPos pos, Fluid fluid) {
		long amount = 0;
		for (StorageView<FluidVariant> view : FluidStorage.SIDED.find(level, pos, Direction.NORTH))
			if (view.getResource()
				.isOf(fluid))
				amount += view.getAmount();
		return (int) (amount / DROPLETS);
	}
}
