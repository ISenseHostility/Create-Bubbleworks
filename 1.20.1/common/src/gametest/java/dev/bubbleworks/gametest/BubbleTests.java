package dev.bubbleworks.gametest;

import java.util.List;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.decoration.palettes.AllPaletteBlocks;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltPart;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import dev.bubbleworks.BubbleCatcherBlock;
import dev.bubbleworks.BubbleCatcherBlockEntity;
import dev.bubbleworks.BubbleCatcherBlockEntity.Status;
import dev.bubbleworks.BubbleEntity;
import dev.bubbleworks.BubbleRegistry;
import dev.bubbleworks.MechanicalBubblerBlock;
import dev.bubbleworks.MechanicalBubblerBlockEntity;
import dev.bubbleworks.Platform;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Fabric runs these as they are, and Forge through its own ForgeTests class. */
public class BubbleTests {

	private static final String TEMPLATE = "bubbleworks:empty";
	private static final BlockPos BUBBLER = new BlockPos(4, 2, 4);

	// Helpers

	/** Places a Bubbler that is driven by a Creative Motor through one of its shaft sides. */
	private static MechanicalBubblerBlockEntity setUp(GameTestHelper helper, int rpm, int soap) {
		helper.setBlock(BUBBLER, BubbleRegistry.MECHANICAL_BUBBLER.get()
			.defaultBlockState()
			.setValue(MechanicalBubblerBlock.HORIZONTAL_AXIS, Direction.Axis.X));
		if (rpm != 0)
			motor(helper, BUBBLER.west(), Direction.EAST, rpm);
		MechanicalBubblerBlockEntity be = (MechanicalBubblerBlockEntity) helper.getBlockEntity(BUBBLER);
		if (soap > 0)
			Platform.INSTANCE.addSoap(be.tank, soap);
		return be;
	}

	private static void motor(GameTestHelper helper, BlockPos pos, Direction facing, int rpm) {
		helper.setBlock(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, facing));
		CreativeMotorBlockEntity motor = (CreativeMotorBlockEntity) helper.getBlockEntity(pos);
		motor.getBehaviour(ScrollValueBehaviour.TYPE)
			.setValue(rpm);
	}

	private static AABB testArea(GameTestHelper helper) {
		return AABB.of(BoundingBox.fromCorners(helper.absolutePos(BlockPos.ZERO), helper.absolutePos(new BlockPos(8, 8, 8))));
	}

	private static List<BubbleEntity> bubbles(GameTestHelper helper) {
		return helper.getLevel()
			.getEntitiesOfClass(BubbleEntity.class, testArea(helper));
	}

	private static int loose(GameTestHelper helper, Item item) {
		return helper.getLevel()
			.getEntitiesOfClass(ItemEntity.class, testArea(helper), e -> e.getItem()
				.is(item))
			.stream()
			.mapToInt(e -> e.getItem()
				.getCount())
			.sum();
	}

	private static void check(boolean condition, String message) {
		if (!condition)
			throw new GameTestAssertException(message);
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

	@GameTest(template = TEMPLATE)
	public static void wrapsWholeStackAndUsesSoap(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 64, 1000);
		be.inventory.setItem(new ItemStack(Items.DIAMOND, 37));
		helper.succeedWhen(() -> {
			List<BubbleEntity> bubbles = bubbles(helper);
			check(bubbles.size() == 1, "expected 1 bubble, got " + bubbles.size());
			ItemStack carried = bubbles.get(0)
				.getItem();
			check(carried.is(Items.DIAMOND) && carried.getCount() == 37, "wrong contents: " + carried);
			check(be.inventory.getItem()
				.isEmpty(), "input was not consumed");
			int left = Platform.INSTANCE.getSoap(be.tank);
			check(left == 950, "expected 950 mB left, got " + left);
		});
	}

	@GameTest(template = TEMPLATE)
	public static void fasterRotationMakesMoreBubbles(GameTestHelper helper) {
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
			check(made[0] >= 13 && made[0] <= 18, "made " + made[0] + " bubbles in 80 ticks");
			helper.succeed();
		});
	}

	@GameTest(template = TEMPLATE)
	public static void idleWithoutRotation(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 0, 1000);
		be.inventory.setItem(new ItemStack(Items.DIAMOND));
		helper.runAfterDelay(90, () -> {
			check(bubbles(helper).isEmpty(), "blew a bubble without rotation");
			helper.succeed();
		});
	}

	@GameTest(template = TEMPLATE)
	public static void idleWithoutSoap(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 256, 49);
		be.inventory.setItem(new ItemStack(Items.DIAMOND));
		helper.runAfterDelay(60, () -> {
			check(bubbles(helper).isEmpty(), "blew a bubble without enough soap");
			check(be.inventory.getItem()
				.getCount() == 1, "lost the item");
			helper.succeed();
		});
	}

	@GameTest(template = TEMPLATE)
	public static void waitsWhileBlocked(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 256, 1000);
		helper.setBlock(BUBBLER.above(), Blocks.STONE);
		be.inventory.setItem(new ItemStack(Items.DIAMOND));
		helper.runAfterDelay(40, () -> {
			check(bubbles(helper).isEmpty(), "blew a bubble into a solid block");
			helper.setBlock(BUBBLER.above(), Blocks.AIR);
		});
		helper.runAfterDelay(50, () -> {
			check(bubbles(helper).size() == 1, "did not resume once unblocked");
			helper.succeed();
		});
	}

	@GameTest(template = TEMPLATE, timeoutTicks = 200)
	public static void gogglesTellWhatIsMissing(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 0, 0);
		check(be.getMissing() == null, "misses something without items: " + be.getMissing());
		be.inventory.setItem(new ItemStack(Items.DIAMOND, 7));
		check("needs_rotation".equals(be.getMissing()), "standing still, it misses " + be.getMissing());
		List<Component> tooltip = be.describeNextBubble();
		check(tooltip.size() == 3, "wrong lines: " + tooltip);
		check(tooltip.get(1)
			.getString()
			.endsWith(" x7"), "wrong stack: " + tooltip.get(1));
		helper.setBlock(BUBBLER.above(), Blocks.STONE);
		motor(helper, BUBBLER.west(), Direction.EAST, 256);
		helper.startSequence()
			.thenWaitUntil(() -> check("needs_soap_for_items".equals(be.getMissing()), "without soap, it misses " + be.getMissing()))
			.thenExecute(() -> Platform.INSTANCE.addSoap(be.tank, 100))
			.thenIdle(10)
			.thenExecute(() -> check("needs_room".equals(be.getMissing()), "below a stone, it misses " + be.getMissing()))
			.thenExecute(() -> helper.setBlock(BUBBLER.above(), Blocks.AIR))
			.thenWaitUntil(() -> check(bubbles(helper).size() == 1, "no bubble"))
			.thenExecute(() -> check(be.getMissing() == null, "after the bubble, it misses " + be.getMissing()))
			.thenExecute(() -> helper.spawnWithNoFreeWill(EntityType.CHICKEN, BUBBLER.above()))
			.thenWaitUntil(() -> check("needs_soap_for_mob".equals(be.getMissing()), "below a chicken, it misses " + be.getMissing()))
			.thenSucceed();
	}

	@GameTest(template = TEMPLATE)
	public static void automationCanFillButNotExtract(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 0, 0);
		BlockPos pos = helper.absolutePos(BUBBLER);
		Automation automation = Automation.INSTANCE;
		check(automation.insert(helper.getLevel(), pos, new ItemStack(Items.DIAMOND, 5)) == 5, "rejected items");
		check(automation.extract(helper.getLevel(), pos, new ItemStack(Items.DIAMOND, 5)) == 0,
			"let automation extract the input");
		check(automation.fill(helper.getLevel(), pos, Fluids.WATER, 100) == 0, "accepted water");
		check(automation.fill(helper.getLevel(), pos, BubbleRegistry.SOAP.get(), 100) == 100, "rejected soap");
		check(be.inventory.getItem()
			.getCount() == 5, "wrong count");
		helper.succeed();
	}

	@GameTest(template = TEMPLATE, timeoutTicks = 400)
	public static void comparatorShowsTheSoap(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 256, 1000);
		BlockPos pos = BUBBLER.north();
		helper.setBlock(pos.below(), Blocks.STONE);
		helper.setBlock(pos, Blocks.COMPARATOR.defaultBlockState()
			.setValue(ComparatorBlock.FACING, Direction.SOUTH));
		helper.startSequence()
			.thenWaitUntil(() -> check(comparator(helper, pos) == 8, "half a tank gives " + comparator(helper, pos)))
			.thenExecute(() -> helper.onEachTick(() -> {
				if (be.inventory.getItem()
					.isEmpty())
					be.inventory.setItem(new ItemStack(Items.COBBLESTONE));
			}))
			.thenWaitUntil(() -> check(comparator(helper, pos) == 0, "still gives " + comparator(helper, pos)))
			.thenExecute(() -> check(bubbles(helper).size() == 20, "ran out after " + bubbles(helper).size()))
			.thenSucceed();
	}

	private static int comparator(GameTestHelper helper, BlockPos pos) {
		return ((ComparatorBlockEntity) helper.getBlockEntity(pos)).getOutputSignal();
	}

	@GameTest(template = TEMPLATE)
	public static void droppedItemsFallIntoTheMachine(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 0, 0);
		helper.spawnItem(Items.EMERALD, 4.5f, 4.5f, 4.5f);
		helper.succeedWhen(() -> {
			check(be.inventory.getItem()
				.is(Items.EMERALD), "item was not collected");
			check(loose(helper, Items.EMERALD) == 0, "item was duplicated");
		});
	}

	@GameTest(template = TEMPLATE)
	public static void breakingDropsContentsAndBlock(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 0, 0);
		be.inventory.setItem(new ItemStack(Items.DIAMOND, 9));
		helper.getLevel()
			.destroyBlock(helper.absolutePos(BUBBLER), true);
		helper.succeedWhen(() -> {
			check(loose(helper, Items.DIAMOND) == 9, "contents were lost");
			check(loose(helper, BubbleRegistry.MECHANICAL_BUBBLER_ITEM.get()) == 1, "block was lost");
		});
	}

	@GameTest(template = TEMPLATE)
	public static void itemsInHandGoInThroughTheTop(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 0, 2000);
		Player player = helper.makeMockSurvivalPlayer();
		be.inventory.setItem(new ItemStack(Items.DIAMOND, 50));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND, 20));
		click(helper, player, Direction.NORTH);
		check(player.getMainHandItem()
			.getCount() == 20, "items went in through the side");
		click(helper, player, Direction.UP);
		check(be.inventory.getItem()
			.getCount() == 64, "holds " + be.inventory.getItem());
		check(player.getMainHandItem()
			.getCount() == 6, "left with " + player.getMainHandItem());

		be.inventory.setItem(ItemStack.EMPTY);
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
		click(helper, player, Direction.UP);
		check(be.inventory.getItem()
			.isEmpty(), "took the shield from the other hand");
		player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);

		// What works on the machine itself stays in the hand, and so does what doesn't fit
		be.inventory.setItem(ItemStack.EMPTY);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BubbleRegistry.SOAP_BUCKET.get()));
		click(helper, player, Direction.UP);
		player.setItemInHand(InteractionHand.MAIN_HAND, AllItems.WRENCH.asStack());
		click(helper, player, Direction.UP);
		check(be.inventory.getItem()
			.isEmpty(), "took a tool: " + be.inventory.getItem());

		be.inventory.setItem(new ItemStack(Items.DIAMOND));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE, 3));
		click(helper, player, Direction.UP);
		check(player.getMainHandItem()
			.getCount() == 3, "lost stone to a Bubbler with diamonds");
		check(be.inventory.getItem()
			.is(Items.DIAMOND), "the diamond is gone");
		helper.succeed();
	}

	@GameTest(template = TEMPLATE, timeoutTicks = 200)
	public static void dyeColorsTheBubbles(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 256, 1000);
		Player player = helper.makeMockSurvivalPlayer();
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.RED_DYE, 3));
		click(helper, player, Direction.NORTH);
		check(be.getColor() == DyeColor.RED, "not red, but " + be.getColor());
		click(helper, player, Direction.UP);
		check(player.getMainHandItem()
			.getCount() == 2, "the same color again left " + player.getMainHandItem());
		check(be.inventory.getItem()
			.isEmpty(), "the dye went in");
		check(be.describeNextBubble()
			.size() == 2, "goggles tell " + be.describeNextBubble());

		be.inventory.setItem(new ItemStack(Items.DIAMOND, 5));
		helper.startSequence()
			.thenWaitUntil(() -> check(bubbles(helper).size() == 1, "no bubble"))
			.thenExecute(() -> {
				BubbleEntity bubble = bubbles(helper).get(0);
				check(bubble.getColor() == DyeColor.RED, "the bubble is " + bubble.getColor());
				bubble.discard();
				helper.spawnWithNoFreeWill(EntityType.CHICKEN, BUBBLER.above());
			})
			.thenWaitUntil(() -> check(bubbles(helper).size() == 1, "no bubble for the chicken"))
			.thenExecute(() -> {
				BubbleEntity bubble = bubbles(helper).get(0);
				check(bubble.getColor() == DyeColor.RED, "the chicken's bubble is " + bubble.getColor());
				bubble.getPassengers()
					.forEach(Entity::discard);
				bubble.discard();

				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
				click(helper, player, Direction.NORTH);
				check(be.getColor() == null, "water leaves it " + be.getColor());
				check(player.getMainHandItem()
					.is(Items.WATER_BUCKET), "left with " + player.getMainHandItem());
				be.inventory.setItem(new ItemStack(Items.DIAMOND));
			})
			.thenWaitUntil(() -> check(bubbles(helper).size() == 1, "no bubble after washing"))
			.thenExecute(() -> check(bubbles(helper).get(0)
				.getColor() == null, "the bubble after washing is dyed"))
			.thenSucceed();
	}

	private static void click(GameTestHelper helper, Player player, Direction side) {
		BlockPos pos = helper.absolutePos(BUBBLER);
		helper.useBlock(BUBBLER, player, new BlockHitResult(Vec3.atCenterOf(pos)
			.relative(side, .5), side, pos, false));
	}

	// Mobs

	@GameTest(template = TEMPLATE, timeoutTicks = 200)
	public static void bubblesSmallMobsAndDropsThemAlive(GameTestHelper helper) {
		setUp(helper, 128, 1000);
		ceiling(helper, 7, Blocks.STONE);
		Mob sheep = helper.spawnWithNoFreeWill(EntityType.SHEEP, BUBBLER.above());
		boolean[] rode = { false };
		helper.onEachTick(() -> rode[0] |= sheep.getVehicle() instanceof BubbleEntity
			&& sheep.getY() > helper.absolutePos(BUBBLER)
				.getY() + 2);
		helper.succeedWhen(() -> {
			check(rode[0], "sheep never floated up");
			check(!sheep.isPassenger(), "sheep is still in the bubble");
			check(sheep.isAlive(), "sheep died");
		});
	}

	@GameTest(template = TEMPLATE)
	public static void leavesLargeMobsAlone(GameTestHelper helper) {
		setUp(helper, 256, 1000);
		Mob zombie = helper.spawnWithNoFreeWill(EntityType.HUSK, BUBBLER.above());
		helper.runAfterDelay(40, () -> {
			check(!zombie.isPassenger() && bubbles(helper).isEmpty(), "bubbled a mob that is too tall");
			helper.succeed();
		});
	}

	@GameTest(template = TEMPLATE, timeoutTicks = 60)
	public static void emptyMobBubblePops(GameTestHelper helper) {
		setUp(helper, 256, 200);
		Mob chicken = helper.spawnWithNoFreeWill(EntityType.CHICKEN, BUBBLER.above());
		helper.startSequence()
			.thenWaitUntil(() -> check(chicken.isPassenger(), "chicken is not in a bubble"))
			.thenExecute(chicken::discard)
			.thenIdle(3)
			.thenExecute(() -> check(bubbles(helper).isEmpty(), "bubble outlived its passenger"))
			.thenSucceed();
	}

	// Bubble behaviour

	@GameTest(template = TEMPLATE, timeoutTicks = 200)
	public static void popsOnStoneCeiling(GameTestHelper helper) {
		ceiling(helper, 6, Blocks.STONE);
		spawnBubble(helper, new Vec3(4.5, 2, 4.5), new ItemStack(Items.DIAMOND, 12));
		helper.succeedWhen(() -> {
			check(bubbles(helper).isEmpty(), "still floating");
			check(loose(helper, Items.DIAMOND) == 12, "expected 12 diamonds, got " + loose(helper, Items.DIAMOND));
		});
	}

	@GameTest(template = TEMPLATE, timeoutTicks = 200)
	public static void restsAgainstGlass(GameTestHelper helper) {
		ceiling(helper, 6, Blocks.GLASS);
		BubbleEntity bubble = spawnBubble(helper, new Vec3(4.5, 2, 4.5), new ItemStack(Items.DIAMOND));
		helper.runAfterDelay(150, () -> {
			check(bubble.isAlive(), "popped on glass");
			double top = bubble.getBoundingBox().maxY - helper.absolutePos(new BlockPos(0, 6, 0))
				.getY();
			check(Math.abs(top) < 0.01, "not touching the glass, off by " + top);
			helper.succeed();
		});
	}

	@GameTest(template = TEMPLATE, timeoutTicks = 200)
	public static void createsFramedGlassIsSafeToo(GameTestHelper helper) {
		ceiling(helper, 5, AllPaletteBlocks.FRAMED_GLASS.get());
		BubbleEntity bubble = spawnBubble(helper, new Vec3(4.5, 2, 4.5), new ItemStack(Items.DIAMOND));
		helper.runAfterDelay(100, () -> {
			check(bubble.isAlive(), "popped on Create's framed glass");
			helper.succeed();
		});
	}

	@GameTest(template = TEMPLATE, timeoutTicks = 300)
	public static void fanPushesBubbleThroughGlassTube(GameTestHelper helper) {
		// Bubbles rise against the glass roof and get blown along it, into a stone wall
		for (int x = 1; x < 8; x++)
			helper.setBlock(x, 4, 4, Blocks.GLASS);
		helper.setBlock(8, 3, 4, Blocks.STONE);
		helper.setBlock(1, 3, 4, AllBlocks.ENCASED_FAN.getDefaultState()
			.setValue(EncasedFanBlock.FACING, Direction.EAST));
		motor(helper, new BlockPos(0, 3, 4), Direction.EAST, 64);
		BubbleEntity bubble = spawnBubble(helper, new Vec3(2.6, 3, 4.5), new ItemStack(Items.DIAMOND, 3));
		double[] furthest = { 0 };
		helper.onEachTick(() -> furthest[0] = Math.max(furthest[0], helper.relativeVec(bubble.position()).x));
		helper.succeedWhen(() -> {
			check(!bubble.isAlive(), "bubble is still at x=" + furthest[0]);
			check(furthest[0] > 7.5, "popped early at x=" + furthest[0]);
			check(loose(helper, Items.DIAMOND) == 3, "lost items");
		});
	}

	@GameTest(template = TEMPLATE)
	public static void hittingPopsWithoutDuplicating(GameTestHelper helper) {
		BubbleEntity bubble = spawnBubble(helper, new Vec3(4.5, 3, 4.5), new ItemStack(Items.DIAMOND, 7));
		var source = helper.getLevel()
			.damageSources()
			.generic();
		check(bubble.hurt(source, 1), "ignored the hit");
		check(!bubble.hurt(source, 1), "popped twice");
		helper.succeedWhen(() -> check(loose(helper, Items.DIAMOND) == 7, "got " + loose(helper, Items.DIAMOND)));
	}

	@GameTest(template = TEMPLATE)
	public static void survivesSaveAndReload(GameTestHelper helper) {
		BubbleEntity bubble = spawnBubble(helper, new Vec3(4.5, 3, 4.5), new ItemStack(Items.DIAMOND, 21));
		CompoundTag tag = new CompoundTag();
		check(bubble.save(tag), "not saved");
		Entity loaded = EntityType.create(tag, helper.getLevel())
			.orElseThrow();
		check(loaded instanceof BubbleEntity copy && copy.getItem()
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
		return (BubbleCatcherBlockEntity) helper.getBlockEntity(CATCHER);
	}

	/** A bubble on its way to that Bubble Catcher. */
	private static BubbleEntity throwBubble(GameTestHelper helper, ItemStack stack) {
		BubbleEntity bubble = spawnBubble(helper, new Vec3(3, 3, 4.5), stack);
		bubble.setDeltaMovement(.3, 0, 0);
		return bubble;
	}

	private static Container chest(GameTestHelper helper) {
		return (Container) helper.getBlockEntity(CATCHER.east());
	}

	@GameTest(template = TEMPLATE, timeoutTicks = 400)
	public static void catcherFillsAChest(GameTestHelper helper) {
		BubbleCatcherBlockEntity be = catcher(helper, Blocks.CHEST.defaultBlockState());
		chest(helper).setItem(4, new ItemStack(Items.DIAMOND, 30));
		BubbleEntity bubble = throwBubble(helper, new ItemStack(Items.DIAMOND, 40));
		helper.succeedWhen(() -> {
			check(!bubble.isAlive(), "the bubble is still there");
			check(chest(helper).countItem(Items.DIAMOND) == 70, "the chest has " + chest(helper).countItem(Items.DIAMOND));
			check(chest(helper).getItem(4)
				.getCount() == 64, "did not fill up the stack that was there");
			check(loose(helper, Items.DIAMOND) == 0, "dropped something");
			check(be.getStatus() == Status.FILLS, "goggles say " + be.getStatus());
		});
	}

	@GameTest(template = TEMPLATE, timeoutTicks = 400)
	public static void catcherHoldsOnWithoutSpace(GameTestHelper helper) {
		BubbleCatcherBlockEntity be = catcher(helper, Blocks.CHEST.defaultBlockState());
		Container chest = chest(helper);
		for (int slot = 0; slot < chest.getContainerSize(); slot++)
			chest.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
		chest.setItem(7, new ItemStack(Items.DIAMOND, 60));
		BubbleEntity bubble = throwBubble(helper, new ItemStack(Items.DIAMOND, 10));
		helper.startSequence()
			.thenWaitUntil(() -> check(bubble.getItem()
				.getCount() == 6, "the bubble has " + bubble.getItem()))
			.thenIdle(60)
			.thenExecute(() -> {
				check(bubble.isAlive() && bubble.getItem()
					.getCount() == 6, "did not wait");
				check(Vec3.atCenterOf(helper.absolutePos(CATCHER))
					.distanceTo(bubble.getBoundingBox()
						.getCenter()) < .5, "floated away");
				check(chest.countItem(Items.DIAMOND) == 64, "the chest has " + chest.countItem(Items.DIAMOND));
				check(be.getStatus() == Status.NEEDS_SPACE, "goggles say " + be.getStatus());
				chest.setItem(0, ItemStack.EMPTY);
			})
			.thenWaitUntil(() -> check(!bubble.isAlive(), "still waits"))
			.thenExecute(() -> check(chest.countItem(Items.DIAMOND) == 70 && loose(helper, Items.DIAMOND) == 0,
				"the chest has " + chest.countItem(Items.DIAMOND)))
			.thenWaitUntil(() -> check(be.getStatus() == Status.FILLS, "goggles say " + be.getStatus()))
			.thenSucceed();
	}

	@GameTest(template = TEMPLATE, timeoutTicks = 400)
	public static void catcherNeedsSomethingBehindIt(GameTestHelper helper) {
		BubbleCatcherBlockEntity be = catcher(helper, Blocks.STONE.defaultBlockState());
		BubbleEntity bubble = throwBubble(helper, new ItemStack(Items.DIAMOND, 10));
		helper.startSequence()
			.thenWaitUntil(() -> check(be.getStatus() == Status.NEEDS_TARGET, "goggles say " + be.getStatus()))
			.thenIdle(60)
			.thenExecute(() -> check(bubble.isAlive(), "did not wait"))
			.thenExecute(() -> helper.setBlock(CATCHER.east(), AllBlocks.DEPOT.getDefaultState()))
			.thenWaitUntil(() -> check(!bubble.isAlive(), "still waits"))
			.thenExecute(() -> check(Automation.INSTANCE.extract(helper.getLevel(), helper.absolutePos(CATCHER.east()),
				new ItemStack(Items.DIAMOND, 64)) == 10, "the Depot has something else"))
			.thenExecute(() -> check(loose(helper, Items.DIAMOND) == 0, "dropped something"))
			.thenSucceed();
	}

	@GameTest(template = TEMPLATE, timeoutTicks = 400)
	public static void catcherLoadsABelt(GameTestHelper helper) {
		catcher(helper, Blocks.AIR.defaultBlockState());
		BlockPos end = CATCHER.east()
			.south();
		// Away from the motor, so the belt drops the items at its end
		for (BlockPos pos : List.of(end.north(2), end.north(), end))
			helper.setBlock(pos, AllBlocks.BELT.getDefaultState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
				.setValue(BeltBlock.PART, pos.equals(end) ? BeltPart.END : pos.equals(end.north()) ? BeltPart.MIDDLE : BeltPart.START));
		motor(helper, end.north(2)
			.east(), Direction.WEST, 64);
		throwBubble(helper, new ItemStack(Items.DIAMOND, 10));
		throwBubble(helper, new ItemStack(Items.EMERALD, 20));
		helper.succeedWhen(() -> {
			check(bubbles(helper).isEmpty(), "a bubble still waits");
			check(loose(helper, Items.DIAMOND) == 10 && loose(helper, Items.EMERALD) == 20,
				"the belt brought " + loose(helper, Items.DIAMOND) + " and " + loose(helper, Items.EMERALD));
		});
	}

	@GameTest(template = TEMPLATE, timeoutTicks = 400)
	public static void catcherAboveABubblerFillsTheChestAboveIt(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 256, 1000);
		helper.setBlock(BUBBLER.above(2), Blocks.HOPPER);
		helper.setBlock(BUBBLER.above(), BubbleRegistry.BUBBLE_CATCHER.get()
			.defaultBlockState()
			.setValue(BubbleCatcherBlock.FACING, Direction.DOWN));
		be.inventory.setItem(new ItemStack(Items.DIAMOND, 5));
		helper.succeedWhen(() -> check(be.inventory.getItem()
			.isEmpty() && bubbles(helper).isEmpty() && ((Container) helper.getBlockEntity(BUBBLER.above(2)))
			.countItem(Items.DIAMOND) == 5, "not in the hopper yet"));
	}

	@GameTest(template = TEMPLATE, timeoutTicks = 400)
	public static void catcherLetsMobsOut(GameTestHelper helper) {
		catcher(helper, Blocks.CHEST.defaultBlockState());
		Mob chicken = helper.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(1, 2, 1));
		BubbleEntity bubble = BubbleEntity.forMob(helper.getLevel(), helper.absoluteVec(new Vec3(3, 3, 4.5)), chicken);
		helper.getLevel()
			.addFreshEntity(bubble);
		chicken.startRiding(bubble, true);
		bubble.setDeltaMovement(.3, 0, 0);
		helper.succeedWhen(() -> {
			check(!bubble.isAlive(), "the bubble is still there");
			check(chicken.isAlive() && !chicken.isPassenger(), "the chicken did not get out");
			check(helper.relativeVec(chicken.position()).x < 5.5, "the chicken is behind the net");
		});
	}

	@GameTest(template = TEMPLATE)
	public static void catcherFillsAllSorts(GameTestHelper helper) {
		BlockPos pos = CATCHER.east();
		for (Block block : List.of(Blocks.BARREL, AllBlocks.ITEM_VAULT.get(), AllBlocks.BASIN.get(),
			BubbleRegistry.MECHANICAL_BUBBLER.get())) {
			helper.setBlock(pos, block);
			ItemStack stack = new ItemStack(Items.DIAMOND, 5);
			check(Platform.INSTANCE.takesItems(helper.getLevel(), helper.absolutePos(pos), Direction.WEST)
				&& Platform.INSTANCE.insertItems(helper.getLevel(), helper.absolutePos(pos), Direction.WEST, stack) == 5,
				block + " did not take everything");
			helper.setBlock(pos, Blocks.AIR);
		}
		helper.succeed();
	}

	@GameTest(template = TEMPLATE)
	public static void breakingACatcherDropsIt(GameTestHelper helper) {
		catcher(helper, Blocks.CHEST.defaultBlockState());
		helper.getLevel()
			.destroyBlock(helper.absolutePos(CATCHER), true);
		helper.succeedWhen(
			() -> check(loose(helper, BubbleRegistry.BUBBLE_CATCHER_ITEM.get()) == 1, "the Bubble Catcher was lost"));
	}

	// Soap

	@GameTest(template = TEMPLATE, timeoutTicks = 600)
	public static void fanThroughSoapWashesItems(GameTestHelper helper) {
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
		helper.setBlock(1, 2, 4, AllBlocks.ENCASED_FAN.getDefaultState()
			.setValue(EncasedFanBlock.FACING, Direction.EAST));
		motor(helper, new BlockPos(0, 2, 4), Direction.EAST, 64);
		helper.spawnItem(Items.ICE, 4.5f, 2.2f, 4.5f);
		helper.succeedWhen(() -> check(loose(helper, Items.PACKED_ICE) == 1, "the item was not washed"));
	}

	// Recipes

	/** What comes out of a crafting table for two rows of three items. */
	private static ItemStack craft(GameTestHelper helper, ItemStack... items) {
		CraftingContainer input = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
			@Override
			public ItemStack quickMoveStack(Player player, int slot) {
				return ItemStack.EMPTY;
			}

			@Override
			public boolean stillValid(Player player) {
				return true;
			}
		}, 3, 2);
		for (int slot = 0; slot < 6; slot++)
			input.setItem(slot, items[slot]);
		return helper.getLevel()
			.getRecipeManager()
			.getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
			.map(recipe -> recipe.assemble(input, helper.getLevel()
				.registryAccess()))
			.orElse(ItemStack.EMPTY);
	}

	@GameTest(template = TEMPLATE)
	public static void bubblerCanBeCrafted(GameTestHelper helper) {
		ItemStack sheet = AllItems.COPPER_SHEET.asStack();
		ItemStack result =
			craft(helper, ItemStack.EMPTY, AllBlocks.SHAFT.asStack(), ItemStack.EMPTY, sheet, AllBlocks.BASIN.asStack(), sheet);
		check(result.is(BubbleRegistry.MECHANICAL_BUBBLER_ITEM.get()), "crafted " + result);
		helper.succeed();
	}

	@GameTest(template = TEMPLATE)
	public static void catcherCanBeCrafted(GameTestHelper helper) {
		ItemStack string = new ItemStack(Items.STRING);
		ItemStack sheet = AllItems.COPPER_SHEET.asStack();
		ItemStack result = craft(helper, string, string, string, sheet, AllBlocks.ANDESITE_FUNNEL.asStack(), sheet);
		check(result.is(BubbleRegistry.BUBBLE_CATCHER_ITEM.get()) && result.getCount() == 1, "crafted " + result);
		helper.succeed();
	}

	@GameTest(template = TEMPLATE, timeoutTicks = 400)
	public static void mixerMakesSoap(GameTestHelper helper) {
		BlockPos basinPos = new BlockPos(4, 1, 4);
		helper.setBlock(basinPos, AllBlocks.BASIN.getDefaultState());
		helper.setBlock(basinPos.above(2), AllBlocks.MECHANICAL_MIXER.getDefaultState());
		helper.setBlock(basinPos.above(2)
			.east(), AllBlocks.COGWHEEL.getDefaultState());
		motor(helper, basinPos.above()
			.east(), Direction.UP, 128);

		BlockPos pos = helper.absolutePos(basinPos);
		Automation automation = Automation.INSTANCE;
		check(automation.fill(helper.getLevel(), pos, Fluids.WATER, 1000) == 1000, "no water in the basin");
		check(automation.insert(helper.getLevel(), pos, new ItemStack(Items.SLIME_BALL)) == 1, "no slime in the basin");
		check(automation.insert(helper.getLevel(), pos, new ItemStack(Items.BONE_MEAL)) == 1, "no bone meal in the basin");

		helper.succeedWhen(() -> {
			int soap = automation.count(helper.getLevel(), pos, BubbleRegistry.SOAP.get());
			check(soap == 1000, "basin holds " + soap + " mB of soap");
		});
	}
}
