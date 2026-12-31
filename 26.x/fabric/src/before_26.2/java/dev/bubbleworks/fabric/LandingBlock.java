package dev.bubbleworks.fabric;

import dev.bubbleworks.MechanicalBubblerBlock;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;

/** Tells the machine what lands on it. Minecraft 26.2 took away the vanilla way to do this. */
abstract class LandingBlock extends MechanicalBubblerBlock {

	protected LandingBlock(Properties properties) {
		super(properties);
	}

	@Override
	public void updateEntityMovementAfterFallOn(BlockGetter level, Entity entity) {
		super.updateEntityMovementAfterFallOn(level, entity);
		onLanded(entity);
	}
}
