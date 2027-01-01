package dev.bubbleworks.fabric;

import java.util.List;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;

import dev.bubbleworks.BubbleCatcherBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

class FabricCatcherBlockEntity extends BubbleCatcherBlockEntity {

	FabricCatcherBlockEntity(BlockPos pos, BlockState state) {
		super(pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
	}

	@Override
	protected void write(ValueOutput output, boolean clientPacket) {
		super.write(output, clientPacket);
		output.putString("Status", status.name());
	}

	@Override
	protected void read(ValueInput input, boolean clientPacket) {
		super.read(input, clientPacket);
		status = Status.valueOf(input.getStringOr("Status", Status.FILLS.name()));
	}
}
