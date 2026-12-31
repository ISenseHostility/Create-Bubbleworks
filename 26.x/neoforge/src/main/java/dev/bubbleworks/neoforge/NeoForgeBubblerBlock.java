package dev.bubbleworks.neoforge;

import dev.bubbleworks.MechanicalBubblerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

class NeoForgeBubblerBlock extends MechanicalBubblerBlock {

	NeoForgeBubblerBlock(Properties properties) {
		super(properties);
	}

	@Override
	public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
		super.stepOn(level, pos, state, entity);
		onLanded(entity);
	}
}
