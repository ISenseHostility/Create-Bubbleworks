package dev.bubbleworks;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.level.Level;

/** An entity that glides between the positions which the server sends. Before 26.3, that was set up differently. */
public abstract class SmoothEntity extends Entity {

	protected SmoothEntity(EntityType<?> type, Level level) {
		super(type, level);
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this);
	}
}
