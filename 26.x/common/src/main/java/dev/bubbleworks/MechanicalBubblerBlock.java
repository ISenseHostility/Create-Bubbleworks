package dev.bubbleworks;

import com.simibubi.create.content.equipment.wrench.WrenchItem;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;

/** Each loader has its own version of this, which tells what lands on it, and connects it to pipes and funnels. */
public abstract class MechanicalBubblerBlock extends HorizontalAxisKineticBlock
	implements IBE<MechanicalBubblerBlockEntity> {

	public MechanicalBubblerBlock(Properties properties) {
		super(properties);
	}

	/** Buckets and other fluid containers fill or drain the soap tank, dyes color the bubbles, other items go in. */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hit) {
		if (stack.isEmpty())
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		return getBlockEntityOptional(level, pos)
			.filter(be -> Platform.INSTANCE.exchangeFluid(level, player, hand, stack, be)
				|| dye(level, pos, player, stack, be) || putIn(level, pos, hand, hit.getDirection(), stack, be))
			.<InteractionResult>map(be -> InteractionResult.SUCCESS)
			.orElse(InteractionResult.TRY_WITH_EMPTY_HAND);
	}

	/** A dye colors the bubbles that come next. A Water Bucket, which stays full, washes that off again. */
	private static boolean dye(Level level, BlockPos pos, Player player, ItemStack stack,
		MechanicalBubblerBlockEntity be) {
		DyeColor color = stack.get(DataComponents.DYE);
		if (color == null && !(stack.is(Items.WATER_BUCKET) && be.getColor() != null))
			return false;
		if (level.isClientSide() || color == be.getColor())
			return true;
		be.setColor(color);
		if (color != null)
			stack.consume(1, player);
		level.playSound(null, pos, color == null ? SoundEvents.GENERIC_SPLASH : SoundEvents.DYE_USE,
			SoundSource.BLOCKS, .5f, 1);
		return true;
	}

	/** Items go in through the grate, as on a Depot. On the sides, blocks can still be placed against the machine. */
	private static boolean putIn(Level level, BlockPos pos, InteractionHand hand, Direction side, ItemStack stack,
		MechanicalBubblerBlockEntity be) {
		Item item = stack.getItem();
		// These have something else to do with the machine
		if (item instanceof BucketItem || item instanceof SpawnEggItem || item instanceof WrenchItem)
			return false;
		if (side != Direction.UP || hand != InteractionHand.MAIN_HAND)
			return false;
		if (level.isClientSide())
			return true;
		int stored = stack.getCount() - be.inventory.addItem(stack)
			.getCount();
		if (stored > 0) {
			stack.shrink(stored);
			level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, .2f,
				1f + level.getRandom()
					.nextFloat());
		}
		return true;
	}

	/** An empty hand takes out the waiting items. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
		BlockHitResult hit) {
		return onBlockEntityUse(level, pos, be -> {
			ItemStack waiting = be.inventory.getItem();
			if (waiting.isEmpty() || !player.getMainHandItem()
				.isEmpty())
				return InteractionResult.PASS;
			if (!level.isClientSide()) {
				be.inventory.setItem(ItemStack.EMPTY);
				VersionSpecific.give(player, waiting);
				level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, .2f,
					1f + level.getRandom()
						.nextFloat());
			}
			return InteractionResult.SUCCESS;
		});
	}

	/** Items dropped onto the grate fall into the machine. */
	protected void onLanded(Entity entity) {
		if (entity.level()
			.isClientSide() || !(entity instanceof ItemEntity itemEntity) || !entity.isAlive())
			return;
		BlockPos pos = BlockPos.containing(entity.getX(), entity.getY() - 0.2, entity.getZ());
		withBlockEntityDo(entity.level(), pos, be -> {
			ItemStack remainder = be.inventory.addItem(itemEntity.getItem());
			if (remainder.isEmpty())
				itemEntity.discard();
			else if (remainder.getCount() != itemEntity.getItem()
				.getCount())
				itemEntity.setItem(remainder);
		});
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	/** Shows how much soap is left. */
	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction side) {
		return getBlockEntityOptional(level, pos).map(MechanicalBubblerBlockEntity::getComparatorSignal)
			.orElse(0);
	}

	@Override
	public Class<MechanicalBubblerBlockEntity> getBlockEntityClass() {
		return MechanicalBubblerBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends MechanicalBubblerBlockEntity> getBlockEntityType() {
		return BubbleRegistry.MECHANICAL_BUBBLER_BE.get();
	}
}
