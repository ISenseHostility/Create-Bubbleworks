package dev.bubbleworks;

import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.fluid.FluidHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;

public class MechanicalBubblerBlock extends HorizontalAxisKineticBlock implements IBE<MechanicalBubblerBlockEntity> {

	public MechanicalBubblerBlock(Properties properties) {
		super(properties);
	}

	/** Buckets and other fluid containers fill or drain the soap tank. */
	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
		Player player, InteractionHand hand, BlockHitResult hit) {
		return onBlockEntityUseItemOn(level, pos, be -> {
			if (FluidHelper.tryEmptyItemIntoBE(level, player, hand, stack, be)
				|| FluidHelper.tryFillItemFromBE(level, player, hand, stack, be))
				return ItemInteractionResult.SUCCESS;
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		});
	}

	/** An empty hand takes the waiting items back out. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
		BlockHitResult hit) {
		if (!player.getMainHandItem()
			.isEmpty())
			return InteractionResult.PASS;
		return onBlockEntityUse(level, pos, be -> {
			ItemStack waiting = be.inventory.getStackInSlot(0);
			if (waiting.isEmpty())
				return InteractionResult.PASS;
			if (!level.isClientSide) {
				be.inventory.setStackInSlot(0, ItemStack.EMPTY);
				player.getInventory()
					.placeItemBackInInventory(waiting);
				level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, .2f,
					1f + level.random.nextFloat());
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		});
	}

	/** Items dropped onto the grate fall into the machine. */
	@Override
	public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
		super.updateEntityAfterFallOn(level, entity);
		if (entity.level().isClientSide || !(entity instanceof ItemEntity itemEntity) || !entity.isAlive())
			return;
		BlockPos pos = BlockPos.containing(entity.getX(), entity.getY() - 0.2, entity.getZ());
		withBlockEntityDo(level, pos, be -> {
			ItemStack remainder = be.inventory.insertItem(0, itemEntity.getItem()
				.copy(), false);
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
	public Class<MechanicalBubblerBlockEntity> getBlockEntityClass() {
		return MechanicalBubblerBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends MechanicalBubblerBlockEntity> getBlockEntityType() {
		return BubbleRegistry.MECHANICAL_BUBBLER_BE.get();
	}
}
