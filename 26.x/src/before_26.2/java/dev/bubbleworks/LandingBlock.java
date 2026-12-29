package dev.bubbleworks;

import com.zurrtum.create.content.kinetics.base.HorizontalAxisKineticBlock;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;

/** A kinetic block that wants to know what lands on it. Minecraft 26.2 took away the vanilla way to do this. */
public abstract class LandingBlock extends HorizontalAxisKineticBlock {

	protected LandingBlock(Properties properties) {
		super(properties);
	}

	@Override
	public void updateEntityMovementAfterFallOn(BlockGetter level, Entity entity) {
		super.updateEntityMovementAfterFallOn(level, entity);
		onLanded(entity);
	}

	protected abstract void onLanded(Entity entity);
}
