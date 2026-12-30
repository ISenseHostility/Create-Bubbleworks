package dev.bubbleworks;

import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.foundation.fluid.FluidHelper;
import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidInventoryProvider;
import com.zurrtum.create.infrastructure.items.ItemInventoryProvider;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;

public class MechanicalBubblerBlock extends LandingBlock implements IBE<MechanicalBubblerBlockEntity>,
	ItemInventoryProvider<MechanicalBubblerBlockEntity>, FluidInventoryProvider<MechanicalBubblerBlockEntity> {

	public MechanicalBubblerBlock(Properties properties) {
		super(properties);
	}

	/** Buckets and other fluid containers fill or drain the soap tank. */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hit) {
		if (stack.isEmpty())
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		return onBlockEntityUseItemOn(level, pos, be -> {
			boolean exchanged = FluidHelper.tryEmptyItemIntoBE(level, player, hand, stack, be)
				|| FluidHelper.tryFillItemFromBE(level, player, hand, stack, be);
			return exchanged ? InteractionResult.SUCCESS : InteractionResult.TRY_WITH_EMPTY_HAND;
		});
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
	@Override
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
	public Container getInventory(LevelAccessor level, BlockPos pos, BlockState state, MechanicalBubblerBlockEntity be,
		Direction side) {
		return be.inventory;
	}

	@Override
	public FluidInventory getFluidInventory(LevelAccessor level, BlockPos pos, BlockState state,
		MechanicalBubblerBlockEntity be, Direction side) {
		return be.tank.getCapability();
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
		return BubbleRegistry.MECHANICAL_BUBBLER_BE;
	}
}
