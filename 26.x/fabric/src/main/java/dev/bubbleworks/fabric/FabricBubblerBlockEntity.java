package dev.bubbleworks.fabric;

import java.util.List;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;

import dev.bubbleworks.MechanicalBubblerBlockEntity;
import dev.bubbleworks.Platform;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

class FabricBubblerBlockEntity extends MechanicalBubblerBlockEntity {

	FabricBubblerBlockEntity(BlockPos pos, BlockState state) {
		super(pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
		super.addBehaviours(behaviours);
		behaviours.add(new DirectBeltInputBehaviour(this));
		tank = Platform.INSTANCE.createSoapTank(this, TANK_CAPACITY);
		behaviours.add(tank);
	}

	@Override
	protected void write(ValueOutput output, boolean clientPacket) {
		super.write(output, clientPacket);
		output.store("Item", ItemStack.OPTIONAL_CODEC, inventory.getItem());
		output.putFloat("Work", work);
		output.storeNullable("Color", DyeColor.CODEC, color);
	}

	@Override
	protected void read(ValueInput input, boolean clientPacket) {
		super.read(input, clientPacket);
		inventory.load(input.read("Item", ItemStack.OPTIONAL_CODEC)
			.orElse(ItemStack.EMPTY));
		work = input.getFloatOr("Work", 0);
		color = input.read("Color", DyeColor.CODEC)
			.orElse(null);
	}
}
