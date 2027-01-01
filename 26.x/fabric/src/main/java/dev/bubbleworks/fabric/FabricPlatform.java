package dev.bubbleworks.fabric;

import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.zurrtum.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour.InternalFluidHandler;
import com.zurrtum.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour.TankSegment;
import com.zurrtum.create.foundation.fluid.FluidHelper;
import com.zurrtum.create.foundation.item.ItemHelper;
import com.zurrtum.create.infrastructure.fluids.FluidBlock;
import com.zurrtum.create.infrastructure.fluids.FluidEntry;
import com.zurrtum.create.infrastructure.fluids.FluidStack;

import dev.bubbleworks.BubbleCatcherBlockEntity;
import dev.bubbleworks.BubbleRegistry;
import dev.bubbleworks.BubbleTags;
import dev.bubbleworks.Bubbleworks;
import dev.bubbleworks.MechanicalBubblerBlock;
import dev.bubbleworks.MechanicalBubblerBlockEntity;
import dev.bubbleworks.Platform;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

/** Create Fly counts fluids in droplets, of which 81 make up a millibucket. */
public class FabricPlatform implements Platform {

	private static final int DROPLETS = 81;

	/** Create Fly's own class for its fluids ties together the parts, which all need to know each other. */
	private static final FluidEntry SOAP_PARTS = SoapParts.create();

	@Override
	public <R, T extends R> Supplier<T> register(Registry<R> registry, String name,
		Function<ResourceKey<R>, T> factory) {
		@SuppressWarnings("unchecked")
		ResourceKey<R> key = ResourceKey.create((ResourceKey<? extends Registry<R>>) registry.key(),
			Bubbleworks.asResource(name));
		T value = Registry.register(registry, key, factory.apply(key));
		if (value instanceof BucketItem bucket)
			SOAP_PARTS.bucket = bucket;
		return () -> value;
	}

	@Override
	public FlowingFluid createSoap(boolean source) {
		return source ? SOAP_PARTS.still : SOAP_PARTS.flowing;
	}

	@Override
	public LiquidBlock createSoapBlock(BlockBehaviour.Properties properties) {
		return SOAP_PARTS.block = new FluidBlock(SOAP_PARTS.still, properties);
	}

	@Override
	public MechanicalBubblerBlock createBubblerBlock(BlockBehaviour.Properties properties) {
		return new FabricBubblerBlock(properties);
	}

	@Override
	public MechanicalBubblerBlockEntity createBubbler(BlockPos pos, BlockState state) {
		return new FabricBubblerBlockEntity(pos, state);
	}

	@Override
	public BubbleCatcherBlockEntity createCatcher(BlockPos pos, BlockState state) {
		return new FabricCatcherBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityType<T> createType(BiFunction<BlockPos, BlockState, T> factory,
		Block block) {
		return FabricBlockEntityTypeBuilder.create(factory::apply, block)
			.build();
	}

	@Override
	public SmartFluidTankBehaviour createSoapTank(SmartBlockEntity be, int capacity) {
		return SmartFluidTankBehaviour.single(be, capacity * DROPLETS,
			(tank, enforceVariety, amount) -> new InternalFluidHandler(tank, enforceVariety, amount) {
				@Override
				public boolean canInsert(int slot, FluidStack stack, Direction side) {
					return stack.isIn(BubbleTags.SOAP) && super.canInsert(slot, stack, side);
				}
			});
	}

	@Override
	public int getSoap(SmartFluidTankBehaviour tank) {
		return tank.getPrimaryHandler()
			.getFluid()
			.getAmount() / DROPLETS;
	}

	@Override
	public void addSoap(SmartFluidTankBehaviour tank, int amount) {
		TankSegment segment = tank.getPrimaryHandler();
		FluidStack soap = segment.getFluid();
		int left = soap.getAmount() + amount * DROPLETS;
		if (left <= 0)
			segment.setFluid(FluidStack.EMPTY);
		else
			segment.setFluid(soap.isEmpty() ? new FluidStack(BubbleRegistry.SOAP.get(), left)
				: soap.copyWithAmount(left));
		segment.markDirty();
	}

	@Override
	public boolean exchangeFluid(Level level, Player player, InteractionHand hand, ItemStack stack,
		SmartBlockEntity be) {
		return FluidHelper.tryEmptyItemIntoBE(level, player, hand, stack, be)
			|| FluidHelper.tryFillItemFromBE(level, player, hand, stack, be);
	}

	@Override
	public boolean takesItems(Level level, BlockPos pos, Direction side) {
		return ItemHelper.getInventory(level, pos, side) != null;
	}

	@Override
	public int insertItems(Level level, BlockPos pos, Direction side, ItemStack stack) {
		Container inventory = ItemHelper.getInventory(level, pos, side);
		return inventory == null ? 0 : inventory.insertExist(stack, side);
	}
}
