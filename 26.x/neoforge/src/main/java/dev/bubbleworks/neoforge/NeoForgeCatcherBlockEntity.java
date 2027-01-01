package dev.bubbleworks.neoforge;

import java.util.List;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.utility.CreateLang;

import dev.bubbleworks.BubbleCatcherBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

class NeoForgeCatcherBlockEntity extends BubbleCatcherBlockEntity implements IHaveGoggleInformation {

	NeoForgeCatcherBlockEntity(BlockPos pos, BlockState state) {
		super(pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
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
		status = Status.valueOf(tag.getStringOr("Status", Status.FILLS.name()));
	}
}
