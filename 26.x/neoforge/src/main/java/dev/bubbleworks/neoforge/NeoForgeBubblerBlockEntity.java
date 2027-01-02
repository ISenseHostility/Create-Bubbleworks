package dev.bubbleworks.neoforge;

import java.util.List;

import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankResourceHandler;
import com.simibubi.create.foundation.utility.CreateLang;

import dev.bubbleworks.MechanicalBubblerBlockEntity;
import dev.bubbleworks.Platform;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;

class NeoForgeBubblerBlockEntity extends MechanicalBubblerBlockEntity {

	/** Items can only be put in, on every side. The inventory itself takes care of that. */
	final ResourceHandler<ItemResource> itemInput = new WorldlyContainerWrapper(inventory, Direction.UP);
	final ResourceHandler<FluidResource> soapTank = new SmartFluidTankResourceHandler(tank);

	NeoForgeBubblerBlockEntity(BlockPos pos, BlockState state) {
		super(pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		behaviours.add(new DirectBeltInputBehaviour(this));
		tank = Platform.INSTANCE.createSoapTank(this, TANK_CAPACITY);
		behaviours.add(tank);
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		boolean addedStress = super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		boolean addedSoap = containedFluidTooltip(tooltip, isPlayerSneaking, tank.getCapability());
		List<Component> bubble = describeNextBubble();
		for (int line = 0; line < bubble.size(); line++)
			CreateLang.builder()
				.add(bubble.get(line))
				.forGoggles(tooltip, line == 0 ? 0 : 1);
		return addedStress || addedSoap || !bubble.isEmpty();
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.store("Item", ItemStack.OPTIONAL_CODEC, registries.createSerializationContext(NbtOps.INSTANCE),
			inventory.getItem());
		tag.putFloat("Work", work);
		tag.storeNullable("Color", DyeColor.CODEC, color);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		inventory.load(tag.read("Item", ItemStack.OPTIONAL_CODEC, registries.createSerializationContext(NbtOps.INSTANCE))
			.orElse(ItemStack.EMPTY));
		work = tag.getFloatOr("Work", 0);
		color = tag.read("Color", DyeColor.CODEC)
			.orElse(null);
	}
}
