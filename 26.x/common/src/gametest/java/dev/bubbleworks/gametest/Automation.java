package dev.bubbleworks.gametest;

import java.util.ServiceLoader;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

/** What funnels and pipes do on each loader. Everything returns how much was moved, with fluids in millibuckets. */
public interface Automation {

	Automation INSTANCE = ServiceLoader.load(Automation.class, Automation.class.getClassLoader())
		.findFirst()
		.orElseThrow();

	int insert(Level level, BlockPos pos, ItemStack stack);

	int extract(Level level, BlockPos pos, ItemStack stack);

	int fill(Level level, BlockPos pos, Fluid fluid, int amount);

	int count(Level level, BlockPos pos, Fluid fluid);

	/** The setting on the side of a Creative Motor. */
	void setMotorSpeed(Level level, BlockPos pos, int rpm);
}
