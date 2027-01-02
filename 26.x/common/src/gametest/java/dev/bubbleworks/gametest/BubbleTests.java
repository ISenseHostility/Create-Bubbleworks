package dev.bubbleworks.gametest;

import java.util.List;

import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltPart;

import dev.bubbleworks.BubbleCatcherBlock;
import dev.bubbleworks.BubbleCatcherBlockEntity;
import dev.bubbleworks.BubbleCatcherBlockEntity.Status;
import dev.bubbleworks.BubbleEntity;
import dev.bubbleworks.BubbleRegistry;
import dev.bubbleworks.MechanicalBubblerBlock;
import dev.bubbleworks.MechanicalBubblerBlockEntity;
import dev.bubbleworks.Platform;
import dev.bubbleworks.neoforge.gametest.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class BubbleTests {

	private static final String STRUCTURE = "bubbleworks:empty";
	private static final BlockPos BUBBLER = new BlockPos(4, 2, 4);

	// Helpers

	/** Places a Bubbler that is driven by a Creative Motor through one of its shaft sides. */
	private static MechanicalBubblerBlockEntity setUp(GameTestHelper helper, int rpm, int soap) {
		helper.setBlock(BUBBLER, BubbleRegistry.MECHANICAL_BUBBLER.get()
			.defaultBlockState()
			.setValue(MechanicalBubblerBlock.HORIZONTAL_AXIS, Direction.Axis.X));
		if (rpm != 0)
			motor(helper, BUBBLER.west(), Direction.EAST, rpm);
		MechanicalBubblerBlockEntity be = helper.getBlockEntity(BUBBLER, MechanicalBubblerBlockEntity.class);
		if (soap > 0)
			Platform.INSTANCE.addSoap(be.tank, soap);
		return be;
	}

	private static void motor(GameTestHelper helper, BlockPos pos, Direction facing, int rpm) {
		helper.setBlock(pos, create("creative_motor").defaultBlockState()
			.setValue(BlockStateProperties.FACING, facing));
		Automation.INSTANCE.setMotorSpeed(helper.getLevel(), helper.absolutePos(pos), rpm);
	}

	/** By name, as the lists of blocks and items in Create look different in every port. */
	private static Block create(String name) {
		return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("create", name));
	}

	private static ItemStack createItem(String name) {
		return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("create", name)));
	}

	private static List<BubbleEntity> bubbles(GameTestHelper helper) {
		return helper.getLevel()
			.getEntitiesOfClass(BubbleEntity.class, helper.getBounds());
	}

	private static int loose(GameTestHelper helper, Item item) {
		return helper.getLevel()
			.getEntitiesOfClass(ItemEntity.class, helper.getBounds(), e -> e.getItem()
				.is(item))
			.stream()
			.mapToInt(e -> e.getItem()
				.getCount())
			.sum();
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		helper.assertTrue(condition, message);
	}

	/** By name, as the constants for entity types are in another class since Minecraft 26.2. */
	@SuppressWarnings("unchecked")
	private static Mob mob(GameTestHelper helper, String name, BlockPos pos) {
		EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(name));
		return helper.spawnWithNoFreeWill((EntityType<Mob>) type, pos);
	}

	private static int fill(GameTestHelper helper, BlockPos pos, Fluid fluid, int amount) {
		return Automation.INSTANCE.fill(helper.getLevel(), helper.absolutePos(pos), fluid, amount);
	}

	private static int count(GameTestHelper helper, BlockPos pos, Fluid fluid) {
		return Automation.INSTANCE.count(helper.getLevel(), helper.absolutePos(pos), fluid);
	}

	private static int insert(GameTestHelper helper, BlockPos pos, ItemStack stack) {
		return Automation.INSTANCE.insert(helper.getLevel(), helper.absolutePos(pos), stack);
	}

	private static BubbleEntity spawnBubble(GameTestHelper helper, Vec3 relative, ItemStack stack) {
		BubbleEntity bubble =
			BubbleEntity.withItem(helper.getLevel(), helper.absoluteVec(relative), stack);
		helper.getLevel()
			.addFreshEntity(bubble);
		return bubble;
	}

	private static void ceiling(GameTestHelper helper, int y, Block block) {
		for (int x = 0; x < 9; x++)
			for (int z = 0; z < 9; z++)
				helper.setBlock(x, y, z, block);
	}

	// The machine

	@GameTest(structure = STRUCTURE, maxTicks = 100)
	public void wrapsWholeStackAndUsesSoap(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 64, 1000);
		be.inventory.setItem(new ItemStack(Items.DIAMOND, 37));
		helper.succeedWhen(() -> {
			List<BubbleEntity> bubbles = bubbles(helper);
			check(helper, bubbles.size() == 1, "expected 1 bubble, got " + bubbles.size());
			ItemStack carried = bubbles.get(0)
				.getItem();
			check(helper, carried.is(Items.DIAMOND) && carried.getCount() == 37, "wrong contents: " + carried);
			check(helper, be.inventory.getItem()
				.isEmpty(), "input was not consumed");
			int left = count(helper, BUBBLER, BubbleRegistry.SOAP.get());
			check(helper, left == 950, "expected 950 mB left, got " + left);
		});
	}

	@GameTest(structure = STRUCTURE, maxTicks = 100)
	public void fasterRotationMakesMoreBubbles(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 256, 2000);
		int[] made = { 0 };
		helper.onEachTick(() -> {
			if (be.inventory.getItem()
				.isEmpty()) {
				made[0]++;
				be.inventory.setItem(new ItemStack(Items.COBBLESTONE));
			}
		});
		// 5 ticks per bubble at 256 RPM; the bubbles overlap, which must not block new ones
		helper.runAfterDelay(80, () -> {
			check(helper, made[0] >= 13 && made[0] <= 18, "made " + made[0] + " bubbles in 80 ticks");
			helper.succeed();
		});
	}

	@GameTest(structure = STRUCTURE, maxTicks = 100)
	public void idleWithoutRotation(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 0, 1000);
		be.inventory.setItem(new ItemStack(Items.DIAMOND));
		helper.runAfterDelay(90, () -> {
			check(helper, bubbles(helper).isEmpty(), "blew a bubble without rotation");
			helper.succeed();
		});
	}

	@GameTest(structure = STRUCTURE, maxTicks = 100)
	public void idleWithoutSoap(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 256, 49);
		be.inventory.setItem(new ItemStack(Items.DIAMOND));
		helper.runAfterDelay(60, () -> {
			check(helper, bubbles(helper).isEmpty(), "blew a bubble without enough soap");
			check(helper, be.inventory.getItem()
				.getCount() == 1, "lost the item");
			helper.succeed();
		});
	}

	@GameTest(structure = STRUCTURE, maxTicks = 100)
	public void waitsWhileBlocked(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 256, 1000);
		helper.setBlock(BUBBLER.above(), Blocks.STONE);
		be.inventory.setItem(new ItemStack(Items.DIAMOND));
		helper.runAfterDelay(40, () -> {
			check(helper, bubbles(helper).isEmpty(), "blew a bubble into a solid block");
			helper.setBlock(BUBBLER.above(), Blocks.AIR);
		});
		helper.runAfterDelay(50, () -> {
			check(helper, bubbles(helper).size() == 1, "did not resume once unblocked");
			helper.succeed();
		});
	}

	@GameTest(structure = STRUCTURE, maxTicks = 200)
	public void gogglesTellWhatIsMissing(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 0, 0);
		check(helper, be.getMissing() == null, "misses something without items: " + be.getMissing());
		be.inventory.setItem(new ItemStack(Items.DIAMOND, 7));
		check(helper, "needs_rotation".equals(be.getMissing()), "standing still, it misses " + be.getMissing());
		List<Component> tooltip = be.describeNextBubble();
		check(helper, tooltip.size() == 3, "wrong lines: " + tooltip);
		check(helper, tooltip.get(1)
			.getString()
			.endsWith(" x7"), "wrong stack: " + tooltip.get(1));
		helper.setBlock(BUBBLER.above(), Blocks.STONE);
		motor(helper, BUBBLER.west(), Direction.EAST, 256);
		helper.startSequence()
			.thenWaitUntil(() -> check(helper, "needs_soap_for_items".equals(be.getMissing()), "without soap, it misses " + be.getMissing()))
			.thenExecute(() -> Platform.INSTANCE.addSoap(be.tank, 100))
			.thenIdle(10)
			.thenExecute(() -> check(helper, "needs_room".equals(be.getMissing()), "below a stone, it misses " + be.getMissing()))
			.thenExecute(() -> helper.setBlock(BUBBLER.above(), Blocks.AIR))
			.thenWaitUntil(() -> check(helper, bubbles(helper).size() == 1, "no bubble"))
			.thenExecute(() -> check(helper, be.getMissing() == null, "after the bubble, it misses " + be.getMissing()))
			.thenExecute(() -> mob(helper, "chicken", BUBBLER.above()))
			.thenWaitUntil(() -> check(helper, "needs_soap_for_mob".equals(be.getMissing()), "below a chicken, it misses " + be.getMissing()))
			.thenSucceed();
	}

	@GameTest(structure = STRUCTURE, maxTicks = 100)
	public void automationCanFillButNotExtract(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 0, 0);
		check(helper, insert(helper, BUBBLER, new ItemStack(Items.DIAMOND, 5)) == 5, "rejected items");
		check(helper, Automation.INSTANCE.extract(helper.getLevel(), helper.absolutePos(BUBBLER),
			new ItemStack(Items.DIAMOND, 5)) == 0,
			"let automation extract the input");
		check(helper, fill(helper, BUBBLER, Fluids.WATER, 100) == 0, "accepted water");
		check(helper, fill(helper, BUBBLER, BubbleRegistry.SOAP.get(), 100) == 100, "rejected soap");
		check(helper, be.inventory.getItem()
			.getCount() == 5, "wrong count");
		helper.succeed();
	}

	@GameTest(structure = STRUCTURE, maxTicks = 400)
	public void comparatorShowsTheSoap(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 256, 1000);
		BlockPos pos = BUBBLER.north();
		helper.setBlock(pos.below(), Blocks.STONE);
		helper.setBlock(pos, Blocks.COMPARATOR.defaultBlockState()
			.setValue(ComparatorBlock.FACING, Direction.SOUTH));
		helper.startSequence()
			.thenWaitUntil(() -> check(helper, comparator(helper, pos) == 8, "half a tank gives " + comparator(helper, pos)))
			.thenExecute(() -> helper.onEachTick(() -> {
				if (be.inventory.getItem()
					.isEmpty())
					be.inventory.setItem(new ItemStack(Items.COBBLESTONE));
			}))
			.thenWaitUntil(() -> check(helper, comparator(helper, pos) == 0, "still gives " + comparator(helper, pos)))
			.thenExecute(() -> check(helper, bubbles(helper).size() == 20, "ran out after " + bubbles(helper).size()))
			.thenSucceed();
	}

	private static int comparator(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, ComparatorBlockEntity.class)
			.getOutputSignal();
	}

	@GameTest(structure = STRUCTURE, maxTicks = 100)
	public void droppedItemsFallIntoTheMachine(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 0, 0);
		helper.spawnItem(Items.EMERALD, 4.5f, 4.5f, 4.5f);
		helper.succeedWhen(() -> {
			check(helper, be.inventory.getItem()
				.is(Items.EMERALD), "item was not collected");
			check(helper, loose(helper, Items.EMERALD) == 0, "item was duplicated");
		});
	}

	@GameTest(structure = STRUCTURE, maxTicks = 100)
	public void breakingDropsContentsAndBlock(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 0, 0);
		be.inventory.setItem(new ItemStack(Items.DIAMOND, 9));
		helper.getLevel()
			.destroyBlock(helper.absolutePos(BUBBLER), true);
		helper.succeedWhen(() -> {
			check(helper, loose(helper, Items.DIAMOND) == 9, "contents were lost");
			check(helper, loose(helper, BubbleRegistry.MECHANICAL_BUBBLER_ITEM.get()) == 1, "block was lost");
		});
	}

	@GameTest(structure = STRUCTURE, maxTicks = 100)
	public void itemsInHandGoInThroughTheTop(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 0, 2000);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		be.inventory.setItem(new ItemStack(Items.DIAMOND, 50));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND, 20));
		click(helper, player, Direction.NORTH);
		check(helper, player.getMainHandItem()
			.getCount() == 20, "items went in through the side");
		click(helper, player, Direction.UP);
		check(helper, be.inventory.getItem()
			.getCount() == 64, "holds " + be.inventory.getItem());
		check(helper, player.getMainHandItem()
			.getCount() == 6, "left with " + player.getMainHandItem());

		be.inventory.setItem(ItemStack.EMPTY);
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
		click(helper, player, Direction.UP);
		check(helper, be.inventory.getItem()
			.isEmpty(), "took the shield from the other hand");
		player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);

		// What works on the machine itself stays in the hand, and so does what doesn't fit
		be.inventory.setItem(ItemStack.EMPTY);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BubbleRegistry.SOAP_BUCKET.get()));
		click(helper, player, Direction.UP);
		player.setItemInHand(InteractionHand.MAIN_HAND, createItem("wrench"));
		click(helper, player, Direction.UP);
		check(helper, be.inventory.getItem()
			.isEmpty(), "took a tool: " + be.inventory.getItem());

		be.inventory.setItem(new ItemStack(Items.DIAMOND));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE, 3));
		click(helper, player, Direction.UP);
		check(helper, player.getMainHandItem()
			.getCount() == 3, "lost stone to a Bubbler with diamonds");
		check(helper, be.inventory.getItem()
			.is(Items.DIAMOND), "the diamond is gone");
		helper.succeed();
	}

	@GameTest(structure = STRUCTURE, maxTicks = 200)
	public void dyeColorsTheBubbles(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 256, 1000);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace("red_dye")), 3));
		click(helper, player, Direction.NORTH);
		check(helper, be.getColor() == DyeColor.RED, "not red, but " + be.getColor());
		click(helper, player, Direction.UP);
		check(helper, player.getMainHandItem()
			.getCount() == 2, "the same color again left " + player.getMainHandItem());
		check(helper, be.inventory.getItem()
			.isEmpty(), "the dye went in");
		check(helper, be.describeNextBubble()
			.size() == 2, "goggles tell " + be.describeNextBubble());

		be.inventory.setItem(new ItemStack(Items.DIAMOND, 5));
		helper.startSequence()
			.thenWaitUntil(() -> check(helper, bubbles(helper).size() == 1, "no bubble"))
			.thenExecute(() -> {
				BubbleEntity bubble = bubbles(helper).get(0);
				check(helper, bubble.getColor() == DyeColor.RED, "the bubble is " + bubble.getColor());
				bubble.discard();
				mob(helper, "chicken", BUBBLER.above());
			})
			.thenWaitUntil(() -> check(helper, bubbles(helper).size() == 1, "no bubble for the chicken"))
			.thenExecute(() -> {
				BubbleEntity bubble = bubbles(helper).get(0);
				check(helper, bubble.getColor() == DyeColor.RED, "the chicken's bubble is " + bubble.getColor());
				bubble.getPassengers()
					.forEach(Entity::discard);
				bubble.discard();

				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
				click(helper, player, Direction.NORTH);
				check(helper, be.getColor() == null, "water leaves it " + be.getColor());
				check(helper, player.getMainHandItem()
					.is(Items.WATER_BUCKET), "left with " + player.getMainHandItem());
				be.inventory.setItem(new ItemStack(Items.DIAMOND));
			})
			.thenWaitUntil(() -> check(helper, bubbles(helper).size() == 1, "no bubble after washing"))
			.thenExecute(() -> check(helper, bubbles(helper).get(0)
				.getColor() == null, "the bubble after washing is dyed"))
			.thenSucceed();
	}

	private static void click(GameTestHelper helper, Player player, Direction side) {
		BlockPos pos = helper.absolutePos(BUBBLER);
		helper.useBlock(BUBBLER, player, new BlockHitResult(Vec3.atCenterOf(pos)
			.relative(side, .5), side, pos, false));
	}

	// Mobs

	@GameTest(structure = STRUCTURE, maxTicks = 200)
	public void bubblesSmallMobsAndDropsThemAlive(GameTestHelper helper) {
		setUp(helper, 128, 1000);
		ceiling(helper, 7, Blocks.STONE);
		Mob sheep = mob(helper, "sheep", BUBBLER.above());
		boolean[] rode = { false };
		helper.onEachTick(() -> rode[0] |= sheep.getVehicle() instanceof BubbleEntity
			&& sheep.getY() > helper.absolutePos(BUBBLER)
				.getY() + 2);
		helper.succeedWhen(() -> {
			check(helper, rode[0], "sheep never floated up");
			check(helper, !sheep.isPassenger(), "sheep is still in the bubble");
			check(helper, sheep.isAlive(), "sheep died");
		});
	}

	@GameTest(structure = STRUCTURE, maxTicks = 100)
	public void leavesLargeMobsAlone(GameTestHelper helper) {
		setUp(helper, 256, 1000);
		Mob zombie = mob(helper, "husk", BUBBLER.above());
		helper.runAfterDelay(40, () -> {
			check(helper, !zombie.isPassenger() && bubbles(helper).isEmpty(), "bubbled a mob that is too tall");
			helper.succeed();
		});
	}

	@GameTest(structure = STRUCTURE, maxTicks = 60)
	public void emptyMobBubblePops(GameTestHelper helper) {
		setUp(helper, 256, 200);
		Mob chicken = mob(helper, "chicken", BUBBLER.above());
		helper.startSequence()
			.thenWaitUntil(() -> check(helper, chicken.isPassenger(), "chicken is not in a bubble"))
			.thenExecute(chicken::discard)
			.thenIdle(3)
			.thenExecute(() -> check(helper, bubbles(helper).isEmpty(), "bubble outlived its passenger"))
			.thenSucceed();
	}

	// Bubble behaviour

	@GameTest(structure = STRUCTURE, maxTicks = 200)
	public void popsOnStoneCeiling(GameTestHelper helper) {
		ceiling(helper, 6, Blocks.STONE);
		spawnBubble(helper, new Vec3(4.5, 2, 4.5), new ItemStack(Items.DIAMOND, 12));
		helper.succeedWhen(() -> {
			check(helper, bubbles(helper).isEmpty(), "still floating");
			check(helper, loose(helper, Items.DIAMOND) == 12, "expected 12 diamonds, got " + loose(helper, Items.DIAMOND));
		});
	}

	@GameTest(structure = STRUCTURE, maxTicks = 200)
	public void restsAgainstGlass(GameTestHelper helper) {
		ceiling(helper, 6, Blocks.GLASS);
		BubbleEntity bubble = spawnBubble(helper, new Vec3(4.5, 2, 4.5), new ItemStack(Items.DIAMOND));
		helper.runAfterDelay(150, () -> {
			check(helper, bubble.isAlive(), "popped on glass");
			double top = bubble.getBoundingBox().maxY - helper.absolutePos(new BlockPos(0, 6, 0))
				.getY();
			check(helper, Math.abs(top) < 0.01, "not touching the glass, off by " + top);
			helper.succeed();
		});
	}

	@GameTest(structure = STRUCTURE, maxTicks = 200)
	public void createsFramedGlassIsSafeToo(GameTestHelper helper) {
		ceiling(helper, 5, create("framed_glass"));
		BubbleEntity bubble = spawnBubble(helper, new Vec3(4.5, 2, 4.5), new ItemStack(Items.DIAMOND));
		helper.runAfterDelay(100, () -> {
			check(helper, bubble.isAlive(), "popped on Create's framed glass");
			helper.succeed();
		});
	}

	@GameTest(structure = STRUCTURE, maxTicks = 300)
	public void fanPushesBubbleThroughGlassTube(GameTestHelper helper) {
		// Bubbles rise against the glass roof and get blown along it, into a stone wall
		for (int x = 1; x < 8; x++)
			helper.setBlock(x, 4, 4, Blocks.GLASS);
		helper.setBlock(8, 3, 4, Blocks.STONE);
		helper.setBlock(1, 3, 4, create("encased_fan").defaultBlockState()
			.setValue(BlockStateProperties.FACING, Direction.EAST));
		motor(helper, new BlockPos(0, 3, 4), Direction.EAST, 64);
		BubbleEntity bubble = spawnBubble(helper, new Vec3(2.6, 3, 4.5), new ItemStack(Items.DIAMOND, 3));
		double[] furthest = { 0 };
		helper.onEachTick(() -> furthest[0] = Math.max(furthest[0], helper.relativeVec(bubble.position()).x));
		helper.succeedWhen(() -> {
			check(helper, !bubble.isAlive(), "bubble is still at x=" + furthest[0]);
			check(helper, furthest[0] > 7.5, "popped early at x=" + furthest[0]);
			check(helper, loose(helper, Items.DIAMOND) == 3, "lost items");
		});
	}

	@GameTest(structure = STRUCTURE, maxTicks = 100)
	public void hittingPopsWithoutDuplicating(GameTestHelper helper) {
		BubbleEntity bubble = spawnBubble(helper, new Vec3(4.5, 3, 4.5), new ItemStack(Items.DIAMOND, 7));
		var source = helper.getLevel()
			.damageSources()
			.generic();
		check(helper, bubble.hurtServer(helper.getLevel(), source, 1), "ignored the hit");
		check(helper, !bubble.hurtServer(helper.getLevel(), source, 1), "popped twice");
		helper.succeedWhen(() -> check(helper, loose(helper, Items.DIAMOND) == 7, "got " + loose(helper, Items.DIAMOND)));
	}

	@GameTest(structure = STRUCTURE, maxTicks = 100)
	public void survivesSaveAndReload(GameTestHelper helper) {
		BubbleEntity bubble = spawnBubble(helper, new Vec3(4.5, 3, 4.5), new ItemStack(Items.DIAMOND, 21));
		var registries = helper.getLevel()
			.registryAccess();
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
		bubble.saveWithoutId(output);
		Entity loaded = BubbleRegistry.BUBBLE.get().create(helper.getLevel(), EntitySpawnReason.LOAD);
		loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, registries, output.buildResult()));
		check(helper, loaded instanceof BubbleEntity copy && copy.getItem()
			.getCount() == 21 && copy.getBbWidth() == BubbleEntity.ITEM_BUBBLE_SIZE, "contents changed on reload");
		helper.succeed();
	}

	// Bubble Catchers

	private static final BlockPos CATCHER = new BlockPos(5, 3, 4);

	/** A Bubble Catcher that faces west, in front of a block. */
	private static BubbleCatcherBlockEntity catcher(GameTestHelper helper, BlockState target) {
		for (int x = 0; x < 9; x++)
			helper.setBlock(x, 4, 4, Blocks.GLASS);
		helper.setBlock(CATCHER.east(), target);
		helper.setBlock(CATCHER, BubbleRegistry.BUBBLE_CATCHER.get()
			.defaultBlockState()
			.setValue(BubbleCatcherBlock.FACING, Direction.WEST));
		return helper.getBlockEntity(CATCHER, BubbleCatcherBlockEntity.class);
	}

	/** A bubble on its way to that Bubble Catcher. */
	private static BubbleEntity throwBubble(GameTestHelper helper, ItemStack stack) {
		BubbleEntity bubble = spawnBubble(helper, new Vec3(3, 3, 4.5), stack);
		bubble.setDeltaMovement(.3, 0, 0);
		return bubble;
	}

	private static Container chest(GameTestHelper helper) {
		return helper.getBlockEntity(CATCHER.east(), ChestBlockEntity.class);
	}

	@GameTest(structure = STRUCTURE, maxTicks = 400)
	public void catcherFillsAChest(GameTestHelper helper) {
		BubbleCatcherBlockEntity be = catcher(helper, Blocks.CHEST.defaultBlockState());
		chest(helper).setItem(4, new ItemStack(Items.DIAMOND, 30));
		BubbleEntity bubble = throwBubble(helper, new ItemStack(Items.DIAMOND, 40));
		helper.succeedWhen(() -> {
			check(helper, !bubble.isAlive(), "the bubble is still there");
			check(helper, chest(helper).countItem(Items.DIAMOND) == 70, "the chest has " + chest(helper).countItem(Items.DIAMOND));
			check(helper, chest(helper).getItem(4)
				.getCount() == 64, "did not fill up the stack that was there");
			check(helper, loose(helper, Items.DIAMOND) == 0, "dropped something");
			check(helper, be.getStatus() == Status.FILLS, "goggles say " + be.getStatus());
		});
	}

	@GameTest(structure = STRUCTURE, maxTicks = 400)
	public void catcherHoldsOnWithoutSpace(GameTestHelper helper) {
		BubbleCatcherBlockEntity be = catcher(helper, Blocks.CHEST.defaultBlockState());
		Container chest = chest(helper);
		for (int slot = 0; slot < chest.getContainerSize(); slot++)
			chest.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
		chest.setItem(7, new ItemStack(Items.DIAMOND, 60));
		BubbleEntity bubble = throwBubble(helper, new ItemStack(Items.DIAMOND, 10));
		helper.startSequence()
			.thenWaitUntil(() -> check(helper, bubble.getItem()
				.getCount() == 6, "the bubble has " + bubble.getItem()))
			.thenIdle(60)
			.thenExecute(() -> {
				check(helper, bubble.isAlive() && bubble.getItem()
					.getCount() == 6, "did not wait");
				check(helper, Vec3.atCenterOf(helper.absolutePos(CATCHER))
					.distanceTo(bubble.getBoundingBox()
						.getCenter()) < .5, "floated away");
				check(helper, chest.countItem(Items.DIAMOND) == 64, "the chest has " + chest.countItem(Items.DIAMOND));
				check(helper, be.getStatus() == Status.NEEDS_SPACE, "goggles say " + be.getStatus());
				chest.setItem(0, ItemStack.EMPTY);
			})
			.thenWaitUntil(() -> check(helper, !bubble.isAlive(), "still waits"))
			.thenExecute(() -> check(helper, chest.countItem(Items.DIAMOND) == 70 && loose(helper, Items.DIAMOND) == 0,
				"the chest has " + chest.countItem(Items.DIAMOND)))
			.thenWaitUntil(() -> check(helper, be.getStatus() == Status.FILLS, "goggles say " + be.getStatus()))
			.thenSucceed();
	}

	@GameTest(structure = STRUCTURE, maxTicks = 400)
	public void catcherNeedsSomethingBehindIt(GameTestHelper helper) {
		BubbleCatcherBlockEntity be = catcher(helper, Blocks.STONE.defaultBlockState());
		BubbleEntity bubble = throwBubble(helper, new ItemStack(Items.DIAMOND, 10));
		helper.startSequence()
			.thenWaitUntil(() -> check(helper, be.getStatus() == Status.NEEDS_TARGET, "goggles say " + be.getStatus()))
			.thenIdle(60)
			.thenExecute(() -> check(helper, bubble.isAlive(), "did not wait"))
			.thenExecute(() -> helper.setBlock(CATCHER.east(), create("depot").defaultBlockState()))
			.thenWaitUntil(() -> check(helper, !bubble.isAlive(), "still waits"))
			.thenExecute(() -> check(helper, Automation.INSTANCE.extract(helper.getLevel(), helper.absolutePos(CATCHER.east()),
				new ItemStack(Items.DIAMOND, 64)) == 10, "the Depot has something else"))
			.thenExecute(() -> check(helper, loose(helper, Items.DIAMOND) == 0, "dropped something"))
			.thenSucceed();
	}

	@GameTest(structure = STRUCTURE, maxTicks = 400)
	public void catcherLoadsABelt(GameTestHelper helper) {
		catcher(helper, Blocks.AIR.defaultBlockState());
		BlockPos end = CATCHER.east()
			.south();
		// Away from the motor, so the belt drops the items at its end
		for (BlockPos pos : List.of(end.north(2), end.north(), end))
			helper.setBlock(pos, create("belt").defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
				.setValue(BeltBlock.PART, pos.equals(end) ? BeltPart.END : pos.equals(end.north()) ? BeltPart.MIDDLE : BeltPart.START));
		motor(helper, end.north(2)
			.east(), Direction.WEST, 64);
		throwBubble(helper, new ItemStack(Items.DIAMOND, 10));
		throwBubble(helper, new ItemStack(Items.EMERALD, 20));
		helper.succeedWhen(() -> {
			check(helper, bubbles(helper).isEmpty(), "a bubble still waits");
			check(helper, loose(helper, Items.DIAMOND) == 10 && loose(helper, Items.EMERALD) == 20,
				"the belt brought " + loose(helper, Items.DIAMOND) + " and " + loose(helper, Items.EMERALD));
		});
	}

	@GameTest(structure = STRUCTURE, maxTicks = 400)
	public void catcherAboveABubblerFillsTheChestAboveIt(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 256, 1000);
		helper.setBlock(BUBBLER.above(2), Blocks.HOPPER);
		helper.setBlock(BUBBLER.above(), BubbleRegistry.BUBBLE_CATCHER.get()
			.defaultBlockState()
			.setValue(BubbleCatcherBlock.FACING, Direction.DOWN));
		be.inventory.setItem(new ItemStack(Items.DIAMOND, 5));
		helper.succeedWhen(() -> check(helper, be.inventory.getItem()
			.isEmpty() && bubbles(helper).isEmpty() && helper.getBlockEntity(BUBBLER.above(2), HopperBlockEntity.class)
			.countItem(Items.DIAMOND) == 5, "not in the hopper yet"));
	}

	@GameTest(structure = STRUCTURE, maxTicks = 400)
	public void catcherLetsMobsOut(GameTestHelper helper) {
		catcher(helper, Blocks.CHEST.defaultBlockState());
		Mob chicken = mob(helper, "chicken", new BlockPos(1, 2, 1));
		BubbleEntity bubble = BubbleEntity.forMob(helper.getLevel(), helper.absoluteVec(new Vec3(3, 3, 4.5)), chicken);
		helper.getLevel()
			.addFreshEntity(bubble);
		chicken.startRiding(bubble, true, false);
		bubble.setDeltaMovement(.3, 0, 0);
		helper.succeedWhen(() -> {
			check(helper, !bubble.isAlive(), "the bubble is still there");
			check(helper, chicken.isAlive() && !chicken.isPassenger(), "the chicken did not get out");
			check(helper, helper.relativeVec(chicken.position()).x < 5.5, "the chicken is behind the net");
		});
	}

	@GameTest(structure = STRUCTURE, maxTicks = 100)
	public void catcherFillsAllSorts(GameTestHelper helper) {
		BlockPos pos = CATCHER.east();
		for (Block block : List.of(Blocks.BARREL, create("item_vault"), create("basin"),
			BubbleRegistry.MECHANICAL_BUBBLER.get())) {
			helper.setBlock(pos, block);
			ItemStack stack = new ItemStack(Items.DIAMOND, 5);
			check(helper, Platform.INSTANCE.takesItems(helper.getLevel(), helper.absolutePos(pos), Direction.WEST)
				&& Platform.INSTANCE.insertItems(helper.getLevel(), helper.absolutePos(pos), Direction.WEST, stack) == 5,
				block + " did not take everything");
			helper.setBlock(pos, Blocks.AIR);
		}
		helper.succeed();
	}

	@GameTest(structure = STRUCTURE, maxTicks = 100)
	public void breakingACatcherDropsIt(GameTestHelper helper) {
		catcher(helper, Blocks.CHEST.defaultBlockState());
		helper.getLevel()
			.destroyBlock(helper.absolutePos(CATCHER), true);
		helper.succeedWhen(
			() -> check(helper, loose(helper, BubbleRegistry.BUBBLE_CATCHER_ITEM.get()) == 1, "the Bubble Catcher was lost"));
	}

	// Soap

	@GameTest(structure = STRUCTURE, maxTicks = 600)
	public void fanThroughSoapWashesItems(GameTestHelper helper) {
		for (int x = 0; x < 9; x++) {
			helper.setBlock(x, 1, 4, Blocks.STONE);
			helper.setBlock(x, 2, 3, Blocks.GLASS);
			helper.setBlock(x, 2, 5, Blocks.GLASS);
		}
		// The sign keeps the Soap in its place, but lets the air through
		helper.setBlock(3, 2, 4, Blocks.OAK_WALL_SIGN.defaultBlockState()
			.setValue(WallSignBlock.FACING, Direction.SOUTH));
		helper.setBlock(2, 2, 4, BubbleRegistry.SOAP_BLOCK.get());
		helper.setBlock(6, 2, 4, Blocks.STONE);
		helper.setBlock(1, 2, 4, create("encased_fan").defaultBlockState()
			.setValue(BlockStateProperties.FACING, Direction.EAST));
		motor(helper, new BlockPos(0, 2, 4), Direction.EAST, 64);
		helper.spawnItem(Items.ICE, 4.5f, 2.2f, 4.5f);
		helper.succeedWhen(() -> check(helper, loose(helper, Items.PACKED_ICE) == 1, "the item was not washed"));
	}

	// Recipes

	/** What comes out of a crafting table for two rows of three items. */
	private static ItemStack craft(GameTestHelper helper, ItemStack... items) {
		CraftingInput input = CraftingInput.of(3, 2, List.of(items));
		return helper.getLevel()
			.recipeAccess()
			.getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
			.map(recipe -> recipe.value()
				.assemble(input))
			.orElse(ItemStack.EMPTY);
	}

	@GameTest(structure = STRUCTURE, maxTicks = 100)
	public void bubblerCanBeCrafted(GameTestHelper helper) {
		ItemStack sheet = createItem("copper_sheet");
		ItemStack result =
			craft(helper, ItemStack.EMPTY, createItem("shaft"), ItemStack.EMPTY, sheet, createItem("basin"), sheet);
		check(helper, result.is(BubbleRegistry.MECHANICAL_BUBBLER_ITEM.get()), "crafted " + result);
		helper.succeed();
	}

	@GameTest(structure = STRUCTURE, maxTicks = 100)
	public void catcherCanBeCrafted(GameTestHelper helper) {
		ItemStack string = new ItemStack(Items.STRING);
		ItemStack sheet = createItem("copper_sheet");
		ItemStack result = craft(helper, string, string, string, sheet, createItem("andesite_funnel"), sheet);
		check(helper, result.is(BubbleRegistry.BUBBLE_CATCHER_ITEM.get()) && result.getCount() == 1, "crafted " + result);
		helper.succeed();
	}

	@GameTest(structure = STRUCTURE, maxTicks = 400)
	public void mixerMakesSoap(GameTestHelper helper) {
		BlockPos basinPos = new BlockPos(4, 1, 4);
		helper.setBlock(basinPos, create("basin").defaultBlockState());
		helper.setBlock(basinPos.above(2), create("mechanical_mixer").defaultBlockState());
		helper.setBlock(basinPos.above(2)
			.east(), create("cogwheel").defaultBlockState());
		motor(helper, basinPos.above()
			.east(), Direction.UP, 128);

		check(helper, fill(helper, basinPos, Fluids.WATER, 1000) == 1000, "no water in the basin");
		check(helper, insert(helper, basinPos, new ItemStack(Items.SLIME_BALL)) == 1, "no slime in the basin");
		check(helper, insert(helper, basinPos, new ItemStack(Items.BONE_MEAL)) == 1, "no bone meal in the basin");

		helper.succeedWhen(() -> {
			int soap = count(helper, basinPos, BubbleRegistry.SOAP.get());
			check(helper, soap == 1000, "basin holds " + soap + " mB of soap");
		});
	}

	/** Create Fly keeps its own list of items that hold fluids, which the bucket has to be on. */
	@GameTest(structure = STRUCTURE, maxTicks = 100)
	public void bucketsFillAndDrainTheTank(GameTestHelper helper) {
		setUp(helper, 0, 0);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BubbleRegistry.SOAP_BUCKET.get()));
		helper.useBlock(BUBBLER, player);
		check(helper, count(helper, BUBBLER, BubbleRegistry.SOAP.get()) == 1000, "bucket did not fill the tank");
		check(helper, player.getMainHandItem()
			.is(Items.BUCKET), "left with " + player.getMainHandItem());
		helper.useBlock(BUBBLER, player);
		check(helper, count(helper, BUBBLER, BubbleRegistry.SOAP.get()) == 0, "bucket did not drain the tank");
		check(helper, player.getInventory()
			.contains(new ItemStack(BubbleRegistry.SOAP_BUCKET.get())), "did not get the full bucket");
		helper.succeed();
	}
}
