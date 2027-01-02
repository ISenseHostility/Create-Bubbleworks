package dev.bubbleworks.client.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import dev.bubbleworks.BubbleEntity;
import dev.bubbleworks.BubbleRegistry;
import dev.bubbleworks.MechanicalBubblerBlockEntity;
import dev.bubbleworks.Platform;
import net.createmod.catnip.api.math.Pointing;
import net.createmod.ponder.api.client.element.ElementLink;
import net.createmod.ponder.api.client.element.EntityElement;
import net.createmod.ponder.api.client.scene.SceneBuilder;
import net.createmod.ponder.api.client.scene.SceneBuildingUtil;
import net.createmod.ponder.api.client.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.item.DyeColor;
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
			.withItem(new ItemStack(BubbleRegistry.SOAP_BUCKET.get()));
		scene.idle(7);
		scene.world()
			.modifyBlockEntity(bubbler, MechanicalBubblerBlockEntity.class, be -> Platform.INSTANCE.addSoap(be.tank, 1500));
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
		scene.idle(100);

		// Colors

		scene.overlay()
			.showControls(util.vector()
				.topOf(bubbler), Pointing.DOWN, 35)
			.rightClick()
			.withItem(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace("lime_dye"))));
		scene.idle(7);
		scene.world()
			.modifyBlockEntity(bubbler, MechanicalBubblerBlockEntity.class, be -> be.setColor(DyeColor.LIME));
		scene.overlay()
			.showText(90)
			.attachKeyFrame()
			.pointAt(util.vector()
				.blockSurface(bubbler, Direction.WEST))
			.placeNearTarget()
			.text("Use a dye to color the bubbles, and a Water Bucket to wash the color off again");
		scene.idle(30);
		dropOntoBubbler(scene, start, apple);
		bubble = blow(scene, start, apple);
		scene.world()
			.modifyEntity(bubble, entity -> ((BubbleEntity) entity).setColor(DyeColor.LIME));
		glide(scene, bubble, start.add(0, 12, 0), 200);
		scene.idle(50);
		scene.markAsFinished();
		scene.idle(40);
	}

	public static void bubbleCatcher(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("bubble_catcher", "Emptying Bubbles with a Bubble Catcher");
		scene.configureBasePlate(1, 0, 7);
		scene.scaleSceneView(.9f);
		scene.setSceneOffsetY(-1);
		scene.showBasePlate();

		BlockPos bubbler = util.grid()
			.at(2, 1, 3);
		BlockPos catcher = util.grid()
			.at(6, 4, 3);
		Selection fan = util.select()
			.fromTo(0, 1, 3, 1, 4, 3);
		Selection roof = util.select()
			.fromTo(2, 5, 3, 6, 5, 3);
		Selection chest = util.select()
			.fromTo(7, 1, 3, 7, 4, 3);

		scene.world()
			.setKineticSpeed(util.select()
				.everywhere(), 0);
		scene.world()
			.modifyBlockEntity(bubbler, MechanicalBubblerBlockEntity.class, be -> Platform.INSTANCE.addSoap(be.tank, 1500));
		scene.idle(10);

		// The net

		scene.world()
			.showSection(chest, Direction.DOWN);
		scene.idle(10);
		scene.world()
			.showSection(util.select()
				.position(catcher), Direction.EAST);
		scene.idle(10);
		scene.overlay()
			.showText(80)
			.attachKeyFrame()
			.pointAt(util.vector()
				.blockSurface(catcher, Direction.DOWN))
			.placeNearTarget()
			.text("Bubble Catchers go on the side of a chest, a belt, a Depot or anything else that takes items");
		scene.idle(90);

		// A bubble that gets emptied

		scene.world()
			.showSection(util.select()
				.fromTo(2, 1, 3, 2, 1, 7), Direction.NORTH);
		scene.world()
			.showSection(fan, Direction.EAST);
		scene.idle(5);
		scene.world()
			.showSection(roof, Direction.DOWN);
		scene.idle(15);
		scene.world()
			.setKineticSpeed(util.select()
				.fromTo(2, 1, 3, 2, 1, 7), 32);
		scene.world()
			.setKineticSpeed(fan, 64);

		Vec3 start = util.vector()
			.topOf(bubbler);
		// The net is 4 pixels in front of the chest
		Vec3 atNet = new Vec3(7 - .25 - BubbleEntity.ITEM_BUBBLE_SIZE / 2, 5 - BubbleEntity.ITEM_BUBBLE_SIZE, 3.5);
		ItemStack diamonds = new ItemStack(Items.DIAMOND);
		dropOntoBubbler(scene, start, diamonds);
		ElementLink<EntityElement> bubble = flyTo(scene, start, atNet, diamonds);
		scene.overlay()
			.showText(70)
			.attachKeyFrame()
			.pointAt(util.vector()
				.blockSurface(catcher, Direction.WEST))
			.placeNearTarget()
			.text("A bubble that touches the net puts its items into the block behind it");
		scene.idle(5);
		burst(scene, bubble, atNet.add(0, BubbleEntity.ITEM_BUBBLE_SIZE / 2, 0));
		scene.idle(80);

		// A bubble that has to wait

		ItemStack apple = new ItemStack(Items.APPLE);
		dropOntoBubbler(scene, start, apple);
		bubble = flyTo(scene, start, atNet, apple);
		scene.overlay()
			.showText(80)
			.attachKeyFrame()
			.pointAt(util.vector()
				.blockSurface(catcher, Direction.WEST))
			.placeNearTarget()
			.text("Without space for the items, the net holds on to the bubble until there is some");
		scene.idle(90);
		scene.overlay()
			.showControls(util.vector()
				.blockSurface(catcher, Direction.DOWN), Pointing.UP, 70)
			.withItem(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("create", "goggles"))));
		scene.overlay()
			.showText(70)
			.attachKeyFrame()
			.pointAt(util.vector()
				.blockSurface(catcher, Direction.WEST))
			.placeNearTarget()
			.text("Look at its frame with Engineer's Goggles on to see what it is waiting for");
		scene.idle(80);
		burst(scene, bubble, atNet.add(0, BubbleEntity.ITEM_BUBBLE_SIZE / 2, 0));
		scene.markAsFinished();
		scene.idle(20);
	}

	/** Blows a bubble, which a fan then pushes along a roof. Takes until it gets there. */
	private static ElementLink<EntityElement> flyTo(CreateSceneBuilder scene, Vec3 start, Vec3 end, ItemStack stack) {
		ElementLink<EntityElement> bubble = blow(scene, start, stack);
		glide(scene, bubble, start.add(.1, 1.8, 0), 30);
		scene.idle(30);
		glide(scene, bubble, new Vec3(start.x + 1.2, end.y, end.z), 15);
		scene.idle(15);
		glide(scene, bubble, end, 45);
		scene.idle(45);
		return bubble;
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
		burst(scene, bubble, center);
		return scene.world()
			.createItemEntity(center.subtract(0, .125, 0), Vec3.ZERO, stack);
	}

	private static void burst(CreateSceneBuilder scene, ElementLink<EntityElement> bubble, Vec3 center) {
		scene.world()
			.modifyEntity(bubble, Entity::discard);
		scene.effects()
			.emitParticles(center, scene.effects()
				.simpleParticleEmitter(ParticleTypes.BUBBLE_POP, Vec3.ZERO), 6, 1);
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
