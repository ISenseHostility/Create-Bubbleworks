package dev.bubbleworks;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.level.Level;

/** An entity that glides between the positions which the server sends. Minecraft 26.3 changed how that is set up. */
public abstract class SmoothEntity extends Entity {

	private final InterpolationHandler interpolation = new InterpolationHandler(this);

	protected SmoothEntity(EntityType<?> type, Level level) {
		super(type, level);
	}

	@Override
	public InterpolationHandler getInterpolation() {
		return interpolation;
	}
}
