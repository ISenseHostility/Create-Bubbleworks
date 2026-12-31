package dev.bubbleworks.fabric;

import com.zurrtum.create.foundation.block.EntityControlBlock;

import dev.bubbleworks.MechanicalBubblerBlock;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** Tells the machine what lands on it. Before Minecraft 26.2, vanilla had a method for this. */
abstract class LandingBlock extends MechanicalBubblerBlock implements EntityControlBlock {

	protected LandingBlock(Properties properties) {
		super(properties);
	}

	@Override
	public void onEntityMovement(Level level, Entity entity) {
		onLanded(entity);
	}
}
