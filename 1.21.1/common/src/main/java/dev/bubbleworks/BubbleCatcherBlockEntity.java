package dev.bubbleworks;

import java.util.List;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.utility.CreateLang;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Holds no items itself. */
public class BubbleCatcherBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {

	/** How long goggles still tell that there is no space after the last bubble that had to wait. */
	private static final int REMEMBER_TICKS = 20;

	/** What goggles show. Only the server knows, as it depends on what is inside the block behind the net. */
	public enum Status {
		FILLS, NEEDS_TARGET, NEEDS_SPACE
	}

	private Status status = Status.FILLS;
	private long noSpaceUntil;

	public BubbleCatcherBlockEntity(BlockPos pos, BlockState state) {
		super(BubbleRegistry.BUBBLE_CATCHER_BE.get(), pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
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
		if (!level.isClientSide)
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

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		List<Component> lines = describe();
		for (int line = 0; line < lines.size(); line++)
			CreateLang.builder()
				.add(lines.get(line))
				.forGoggles(tooltip, line == 0 ? 0 : 1);
		return true;
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.putString("Status", status.name());
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		status = tag.contains("Status") ? Status.valueOf(tag.getString("Status")) : Status.FILLS;
	}
}
