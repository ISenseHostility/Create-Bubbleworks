package dev.bubbleworks;

import java.util.List;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Holds no items itself. Each loader has its own version of this, because the ports of Create save it differently. */
public abstract class BubbleCatcherBlockEntity extends SmartBlockEntity {

	/** How long goggles still tell that there is no space after the last bubble that had to wait. */
	private static final int REMEMBER_TICKS = 20;

	/** What goggles show. Only the server knows, as it depends on what is inside the block behind the net. */
	public enum Status {
		FILLS, NEEDS_TARGET, NEEDS_SPACE
	}

	protected Status status = Status.FILLS;
	private long noSpaceUntil;

	public BubbleCatcherBlockEntity(BlockPos pos, BlockState state) {
		super(BubbleRegistry.BUBBLE_CATCHER_BE.get(), pos, state);
	}

	/** Puts as much of a stack as possible into the block behind the net, and returns how many items that were. */
	int store(ItemStack stack) {
		int stored = Platform.INSTANCE.insertItems(level, getTarget(), getFacing(), stack.copy());
		noSpaceUntil = stored < stack.getCount() ? level.getGameTime() + REMEMBER_TICKS : 0;
		updateStatus();
		return stored;
	}

	@Override
	public void lazyTick() {
		super.lazyTick();
		if (!level.isClientSide())
			updateStatus();
	}

	private void updateStatus() {
		Status now = !Platform.INSTANCE.takesItems(level, getTarget(), getFacing()) ? Status.NEEDS_TARGET
			: level.getGameTime() < noSpaceUntil ? Status.NEEDS_SPACE : Status.FILLS;
		if (now == status)
			return;
		status = now;
		notifyUpdate();
	}

	public Status getStatus() {
		return status;
	}

	private Direction getFacing() {
		return getBlockState().getValue(BubbleCatcherBlock.FACING);
	}

	private BlockPos getTarget() {
		return worldPosition.relative(getFacing().getOpposite());
	}

	/** What goggles tell: a title, and where the items go or why they can't. */
	public List<Component> describe() {
		MutableComponent target = level.getBlockState(getTarget())
			.getBlock()
			.getName();
		return List.of(Component.translatable("bubbleworks.gui.goggles.bubble_catcher"), switch (status) {
			case FILLS -> Component.translatable("bubbleworks.gui.goggles.catcher_fills",
				target.withStyle(ChatFormatting.GREEN))
				.withStyle(ChatFormatting.GRAY);
			case NEEDS_TARGET -> Component.translatable("bubbleworks.gui.goggles.catcher_needs_target")
				.withStyle(ChatFormatting.GOLD);
			case NEEDS_SPACE -> Component.translatable("bubbleworks.gui.goggles.catcher_needs_space", target)
				.withStyle(ChatFormatting.GOLD);
		});
	}
}
