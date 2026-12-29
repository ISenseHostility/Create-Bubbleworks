package dev.bubbleworks.client.ponder;

import com.zurrtum.create.catnip.math.Pointing;
import com.zurrtum.create.client.foundation.ponder.CreateSceneBuilder;
import com.zurrtum.create.client.ponder.api.element.ElementLink;
import com.zurrtum.create.client.ponder.api.element.EntityElement;
import com.zurrtum.create.client.ponder.api.scene.SceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuildingUtil;
import com.zurrtum.create.client.ponder.api.scene.Selection;
import com.zurrtum.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour.TankSegment;
import com.zurrtum.create.infrastructure.fluids.FluidStack;

import dev.bubbleworks.BubbleEntity;
import dev.bubbleworks.BubbleRegistry;
import dev.bubbleworks.MechanicalBubblerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The texts in here have to match the {@code bubbleworks.ponder} entries of the language file. */
public class BubbleScenes {

	public static void mechanicalBubbler(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("mechanical_bubbler", "Moving Items and Mobs in Bubbles");
		scene.configureBasePlate(1, 0, 7);
		scene.scaleSceneView(.9f);
		scene.setSceneOffsetY(-1);
		scene.showBasePlate();

		BlockPos bubbler = util.grid()
			.at(2, 1, 3);
		BlockPos depot = util.grid()
			.at(6, 1, 3);
		Selection bubblerDrive = util.select()
			.fromTo(2, 1, 3, 2, 1, 7);
		Selection fan = util.select()
			.position(1, 4, 3);
		Selection fanDrive = util.select()
			.fromTo(0, 1, 3, 0, 4, 3);
		Selection roof = util.select()
			.fromTo(2, 5, 3, 6, 5, 3);
		Selection wall = util.select()
			.fromTo(7, 1, 3, 7, 5, 3);

		scene.world()
			.setKineticSpeed(util.select()
				.everywhere(), 0);
		scene.idle(10);

		// The machine

		scene.world()
			.showSection(util.select()
				.fromTo(2, 1, 4, 2, 1, 7), Direction.NORTH);
		scene.idle(5);
		scene.world()
			.showSection(util.select()
				.position(bubbler), Direction.DOWN);
		scene.idle(15);
		scene.world()
			.setKineticSpeed(bubblerDrive, 32);
		scene.effects()
			.rotationSpeedIndicator(bubbler.south());

		scene.overlay()
			.showText(70)
			.attachKeyFrame()
			.pointAt(util.vector()
				.blockSurface(bubbler, Direction.WEST))
			.placeNearTarget()
			.text("Mechanical Bubblers need Rotational Force and Soap");
		scene.idle(25);
		scene.overlay()
			.showControls(util.vector()
				.topOf(bubbler), Pointing.DOWN, 35)
			.rightClick()
			.withItem(new ItemStack(BubbleRegistry.SOAP_BUCKET));
		scene.idle(7);
		scene.world()
			.modifyBlockEntity(bubbler, MechanicalBubblerBlockEntity.class, be -> {
				TankSegment tank = be.tank.getPrimaryHandler();
				tank.setFluid(new FluidStack(BubbleRegistry.SOAP, MechanicalBubblerBlockEntity.TANK_CAPACITY * 3 / 4));
				tank.markDirty();
			});
		scene.idle(55);

		// A bubble that floats away

		ItemStack diamonds = new ItemStack(Items.DIAMOND);
		Vec3 start = util.vector()
			.topOf(bubbler);
		dropOntoBubbler(scene, start, diamonds);
		ElementLink<EntityElement> bubble = blow(scene, start, diamonds);
		glide(scene, bubble, start.add(0, 12, 0), 200);
		scene.overlay()
			.showText(70)
			.attachKeyFrame()
			.pointAt(start.add(0, 1.4, 0))
			.placeNearTarget()
			.text("They wrap each stack of items in a bubble, which then floats up");
		scene.idle(90);

		// Steering

		scene.world()
			.showSection(fanDrive, Direction.EAST);
		scene.idle(5);
		scene.world()
			.showSection(fan, Direction.EAST);
		scene.idle(5);
		scene.world()
			.showSection(wall, Direction.DOWN);
		scene.world()
			.showSection(util.select()
				.position(depot), Direction.DOWN);
		scene.idle(5);
		scene.world()
			.showSection(roof, Direction.DOWN);
		scene.idle(15);
		scene.world()
			.setKineticSpeed(fan.add(fanDrive), 64);
		scene.idle(5);

		ItemStack apple = new ItemStack(Items.APPLE);
		dropOntoBubbler(scene, start, apple);
		bubble = blow(scene, start, apple);
		glide(scene, bubble, start.add(.1, 1.8, 0), 40);
		scene.idle(40);
		Vec3 underRoof = start.add(1.2, 3 - BubbleEntity.ITEM_BUBBLE_SIZE, 0);
		glide(scene, bubble, underRoof, 20);
		scene.overlay()
			.showText(80)
			.attachKeyFrame()
			.pointAt(util.vector()
				.blockSurface(util.grid()
					.at(1, 4, 3), Direction.WEST))
			.placeNearTarget()
			.text("Encased Fans push bubbles along, and glass guides them without popping them");
		scene.idle(20);
		Vec3 atWall = new Vec3(7 - BubbleEntity.ITEM_BUBBLE_SIZE / 2, underRoof.y, underRoof.z);
		glide(scene, bubble, atWall, 60);
		scene.idle(60);
		ElementLink<EntityElement> drop = pop(scene, bubble, atWall, BubbleEntity.ITEM_BUBBLE_SIZE, apple);
		scene.idle(12);
		scene.world()
			.modifyEntity(drop, Entity::discard);
		scene.world()
			.createItemOnBeltLike(depot, Direction.UP, apple);
		scene.overlay()
			.showText(70)
			.attachKeyFrame()
			.pointAt(util.vector()
				.blockSurface(util.grid()
					.at(7, 3, 3), Direction.WEST))
			.placeNearTarget()
			.text("Any other block pops the bubble, and its contents drop");
		scene.idle(85);

		// Mobs

		scene.world()
			.hideSection(roof, Direction.UP);
		scene.world()
			.hideSection(fan.add(fanDrive), Direction.WEST);
		scene.idle(20);
		ElementLink<EntityElement> sheep = scene.world()
			.createEntity(level -> {
				Sheep entity = sheep(level);
				place(entity, start.add(0, 1.5, 0));
				entity.setYRot(135);
				entity.yRotO = 135;
				entity.yBodyRot = entity.yBodyRotO = 135;
				entity.yHeadRot = entity.yHeadRotO = 135;
				return entity;
			});
		glide(scene, sheep, start, 6);
		scene.idle(20);
		ElementLink<EntityElement> sheepBubble = scene.world()
			.createEntity(level -> {
				BubbleEntity entity = BubbleEntity.forMob(level, start, sheep(level));
				place(entity, start);
				return entity;
			});
		glide(scene, sheepBubble, start.add(0, 12, 0), 200);
		glide(scene, sheep, start.add(0, 12.17, 0), 200);
		scene.overlay()
			.showText(80)
			.attachKeyFrame()
			.pointAt(start.add(-.6, 1.6, 0))
			.placeNearTarget()
			.text("Small mobs get a bubble too when they stand on top");
		scene.idle(60);
		scene.markAsFinished();
		scene.idle(40);
	}

	private static void dropOntoBubbler(CreateSceneBuilder scene, Vec3 top, ItemStack stack) {
		ElementLink<EntityElement> item = scene.world()
			.createItemEntity(top.add(0, 2, 0), Vec3.ZERO, stack);
		scene.idle(11);
		scene.world()
			.modifyEntity(item, Entity::discard);
		scene.idle(10);
	}

	private static ElementLink<EntityElement> blow(CreateSceneBuilder scene, Vec3 pos, ItemStack stack) {
		return scene.world()
			.createEntity(level -> {
				BubbleEntity bubble = BubbleEntity.withItem(level, pos, stack.copy());
				place(bubble, pos);
				return bubble;
			});
	}

	private static ElementLink<EntityElement> pop(CreateSceneBuilder scene, ElementLink<EntityElement> bubble,
		Vec3 pos, float size, ItemStack stack) {
		Vec3 center = pos.add(0, size / 2, 0);
		scene.world()
			.modifyEntity(bubble, Entity::discard);
		scene.effects()
			.emitParticles(center, scene.effects()
				.simpleParticleEmitter(ParticleTypes.BUBBLE_POP, Vec3.ZERO), 6, 1);
		return scene.world()
			.createItemEntity(center.subtract(0, .125, 0), Vec3.ZERO, stack);
	}

	private static void glide(CreateSceneBuilder scene, ElementLink<EntityElement> link, Vec3 to, int ticks) {
		scene.addInstruction(new GlideInstruction(link, to, ticks));
	}

	/** By name, as the constants for entity types are in another class since Minecraft 26.2. */
	private static Sheep sheep(Level level) {
		return (Sheep) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("sheep"))
			.create(level, EntitySpawnReason.LOAD);
	}

	private static void place(Entity entity, Vec3 pos) {
		entity.setPos(pos);
		entity.setOldPosAndRot();
	}
}
