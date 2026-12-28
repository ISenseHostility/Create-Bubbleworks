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
import dev.bubbleworks.Bubbleworks;
import dev.bubbleworks.MechanicalBubblerBlock;
import dev.bubbleworks.MechanicalBubblerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

@GameTestHolder(Bubbleworks.ID)
@PrefixGameTestTemplate(false)
public class BubbleTests {

	private static final String TEMPLATE = "empty";
	private static final BlockPos BUBBLER = new BlockPos(4, 2, 4);

	// Helpers

	/** Places a Bubbler that is driven by a Creative Motor through one of its shaft sides. */
	private static MechanicalBubblerBlockEntity setUp(GameTestHelper helper, int rpm, int soap) {
		helper.setBlock(BUBBLER, BubbleRegistry.MECHANICAL_BUBBLER.get()
			.defaultBlockState()
			.setValue(MechanicalBubblerBlock.HORIZONTAL_AXIS, Direction.Axis.X));
		if (rpm != 0)
			motor(helper, BUBBLER.west(), Direction.EAST, rpm);
		MechanicalBubblerBlockEntity be = helper.getBlockEntity(BUBBLER);
		if (soap > 0)
			be.tank.getPrimaryHandler()
				.fill(new FluidStack(BubbleRegistry.SOAP.get(), soap), FluidAction.EXECUTE);
		return be;
	}

	private static void motor(GameTestHelper helper, BlockPos pos, Direction facing, int rpm) {
		helper.setBlock(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, facing));
		CreativeMotorBlockEntity motor = helper.getBlockEntity(pos);
		motor.getBehaviour(ScrollValueBehaviour.TYPE)
			.setValue(rpm);
	}

	private static AABB testArea(GameTestHelper helper) {
		return helper.getBounds();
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
		be.inventory.setStackInSlot(0, new ItemStack(Items.DIAMOND, 37));
		helper.succeedWhen(() -> {
			List<BubbleEntity> bubbles = bubbles(helper);
			check(bubbles.size() == 1, "expected 1 bubble, got " + bubbles.size());
			ItemStack carried = bubbles.get(0)
				.getItem();
			check(carried.is(Items.DIAMOND) && carried.getCount() == 37, "wrong contents: " + carried);
			check(be.inventory.getStackInSlot(0)
				.isEmpty(), "input was not consumed");
			int left = be.tank.getPrimaryHandler()
				.getFluidAmount();
			check(left == 950, "expected 950 mB left, got " + left);
		});
	}

	@GameTest(template = TEMPLATE)
	public static void fasterRotationMakesMoreBubbles(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 256, 2000);
		int[] made = { 0 };
		helper.onEachTick(() -> {
			if (be.inventory.getStackInSlot(0)
				.isEmpty()) {
				made[0]++;
				be.inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE));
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
		be.inventory.setStackInSlot(0, new ItemStack(Items.DIAMOND));
		helper.runAfterDelay(90, () -> {
			check(bubbles(helper).isEmpty(), "blew a bubble without rotation");
			helper.succeed();
		});
	}

	@GameTest(template = TEMPLATE)
	public static void idleWithoutSoap(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 256, 49);
		be.inventory.setStackInSlot(0, new ItemStack(Items.DIAMOND));
		helper.runAfterDelay(60, () -> {
			check(bubbles(helper).isEmpty(), "blew a bubble without enough soap");
			check(be.inventory.getStackInSlot(0)
				.getCount() == 1, "lost the item");
			helper.succeed();
		});
	}

	@GameTest(template = TEMPLATE)
	public static void waitsWhileBlocked(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 256, 1000);
		helper.setBlock(BUBBLER.above(), Blocks.STONE);
		be.inventory.setStackInSlot(0, new ItemStack(Items.DIAMOND));
		helper.runAfterDelay(40, () -> {
			check(bubbles(helper).isEmpty(), "blew a bubble into a solid block");
			helper.setBlock(BUBBLER.above(), Blocks.AIR);
		});
		helper.runAfterDelay(50, () -> {
			check(bubbles(helper).size() == 1, "did not resume once unblocked");
			helper.succeed();
		});
	}

	@GameTest(template = TEMPLATE)
	public static void automationCanFillButNotExtract(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 0, 0);
		BlockPos pos = helper.absolutePos(BUBBLER);
		IItemHandler items = helper.getLevel()
			.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.NORTH);
		IFluidHandler fluids = helper.getLevel()
			.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.NORTH);
		check(items != null && fluids != null, "missing capabilities");
		check(items.insertItem(0, new ItemStack(Items.DIAMOND, 5), false)
			.isEmpty(), "rejected items");
		check(items.extractItem(0, 64, false)
			.isEmpty(), "let automation extract the input");
		check(fluids.fill(new FluidStack(Fluids.WATER, 100), FluidAction.EXECUTE) == 0, "accepted water");
		check(fluids.fill(new FluidStack(BubbleRegistry.SOAP.get(), 100), FluidAction.EXECUTE) == 100,
			"rejected soap");
		check(be.inventory.getStackInSlot(0)
			.getCount() == 5, "wrong count");
		helper.succeed();
	}

	@GameTest(template = TEMPLATE)
	public static void droppedItemsFallIntoTheMachine(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 0, 0);
		helper.spawnItem(Items.EMERALD, 4.5f, 4.5f, 4.5f);
		helper.succeedWhen(() -> {
			check(be.inventory.getStackInSlot(0)
				.is(Items.EMERALD), "item was not collected");
			check(loose(helper, Items.EMERALD) == 0, "item was duplicated");
		});
	}

	@GameTest(template = TEMPLATE)
	public static void breakingDropsContentsAndBlock(GameTestHelper helper) {
		MechanicalBubblerBlockEntity be = setUp(helper, 0, 0);
		be.inventory.setStackInSlot(0, new ItemStack(Items.DIAMOND, 9));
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

	// Recipes

	@GameTest(template = TEMPLATE)
	public static void bubblerCanBeCrafted(GameTestHelper helper) {
		ItemStack sheet = AllItems.COPPER_SHEET.asStack();
		CraftingInput input = CraftingInput.of(3, 2, List.of(ItemStack.EMPTY, AllBlocks.SHAFT.asStack(),
			ItemStack.EMPTY, sheet, AllBlocks.BASIN.asStack(), sheet));
		ItemStack result = helper.getLevel()
			.getRecipeManager()
			.getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
			.map(recipe -> recipe.value()
				.assemble(input, helper.getLevel()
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
		IFluidHandler fluids = helper.getLevel()
			.getCapability(Capabilities.FluidHandler.BLOCK, pos, null);
		IItemHandler items = helper.getLevel()
			.getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
		fluids.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE);
		ItemHandlerHelper.insertItem(items, new ItemStack(Items.SLIME_BALL), false);
		ItemHandlerHelper.insertItem(items, new ItemStack(Items.BONE_MEAL), false);

		helper.succeedWhen(() -> {
			int soap = 0;
			for (int tank = 0; tank < fluids.getTanks(); tank++)
				if (fluids.getFluidInTank(tank)
					.is(BubbleRegistry.SOAP.get()))
					soap += fluids.getFluidInTank(tank)
						.getAmount();
			check(soap == 1000, "basin holds " + soap + " mB of soap");
		});
	}
}
