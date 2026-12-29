package dev.bubbleworks;

import com.zurrtum.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.zurrtum.create.foundation.block.EntityControlBlock;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** A kinetic block that wants to know what lands on it. Before Minecraft 26.2, vanilla had a method for this. */
public abstract class LandingBlock extends HorizontalAxisKineticBlock implements EntityControlBlock {

	protected LandingBlock(Properties properties) {
		super(properties);
	}

	@Override
	public void onEntityMovement(Level level, Entity entity) {
		onLanded(entity);
	}

	protected abstract void onLanded(Entity entity);
}
