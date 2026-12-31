package dev.bubbleworks.gametest;

import java.util.List;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.decoration.palettes.AllPaletteBlocks;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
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

	@GameTest(template = TEMPLATE)
	public static void bubblerCanBeCrafted(GameTestHelper helper) {
		ItemStack sheet = AllItems.COPPER_SHEET.asStack();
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
		input.setItem(1, AllBlocks.SHAFT.asStack());
		input.setItem(3, sheet);
		input.setItem(4, AllBlocks.BASIN.asStack());
		input.setItem(5, sheet);
		ItemStack result = helper.getLevel()
			.getRecipeManager()
			.getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
			.map(recipe -> recipe.assemble(input, helper.getLevel()
				.registryAccess()))
			.orElse(ItemStack.EMPTY);
		check(result.is(BubbleRegistry.MECHANICAL_BUBBLER_ITEM.get()), "crafted " + result);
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
