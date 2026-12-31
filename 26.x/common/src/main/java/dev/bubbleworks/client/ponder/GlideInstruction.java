package dev.bubbleworks.client.ponder;

import net.createmod.ponder.api.client.element.ElementLink;
import net.createmod.ponder.api.client.element.EntityElement;
import net.createmod.ponder.api.client.scene.PonderScene;
import net.createmod.ponder.impl.client.instruction.TickingInstruction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Moves an entity in a straight line. Nothing in a scene is simulated by a server that could do it. */
class GlideInstruction extends TickingInstruction {

	private final ElementLink<EntityElement> link;
	private final Vec3 target;

	GlideInstruction(ElementLink<EntityElement> link, Vec3 target, int ticks) {
		super(false, ticks);
		this.link = link;
		this.target = target;
	}

	@Override
	public void tick(PonderScene scene) {
		int ticksLeft = remainingTicks;
		super.tick(scene);
		EntityElement element = scene.resolve(link);
		if (element != null)
			element.ifPresent(entity -> step(entity, ticksLeft));
	}

	private void step(Entity entity, int ticksLeft) {
		entity.setPos(entity.position()
			.lerp(target, 1.0 / ticksLeft));
	}
}
