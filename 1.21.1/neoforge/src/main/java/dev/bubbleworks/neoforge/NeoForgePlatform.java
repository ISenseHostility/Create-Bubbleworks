package dev.bubbleworks.neoforge;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.simibubi.create.foundation.fluid.FluidHelper;

import dev.bubbleworks.BubbleRegistry;
import dev.bubbleworks.BubbleTags;
import dev.bubbleworks.Bubbleworks;
import dev.bubbleworks.MechanicalBubblerBlockEntity;
import dev.bubbleworks.Platform;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public class NeoForgePlatform implements Platform {

	private static final Map<Registry<?>, DeferredRegister<?>> REGISTERS = new HashMap<>();
	private static final DeferredRegister<FluidType> FLUID_TYPES =
		DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Bubbleworks.ID);

	static final Supplier<FluidType> SOAP_TYPE = FLUID_TYPES.register("soap", () -> new FluidType(
		FluidType.Properties.create()
			.density(1050)
			.viscosity(1400)
			.canSwim(true)
			.canDrown(true)
			.canExtinguish(true)
			.supportsBoating(true)
			.fallDistanceModifier(0)
			.sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
			.sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));

	/** Everything has to go through {@link #register} before this. */
	static void init(IEventBus modBus) {
		REGISTERS.values()
			.forEach(register -> register.register(modBus));
		FLUID_TYPES.register(modBus);
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T> Supplier<T> register(Registry<? super T> registry, String name, Supplier<T> factory) {
		DeferredRegister<T> register = (DeferredRegister<T>) REGISTERS.computeIfAbsent(registry,
			key -> DeferredRegister.create(key.key(), Bubbleworks.ID));
		return register.register(name, factory);
	}

	private static BaseFlowingFluid.Properties soapProperties() {
		return new BaseFlowingFluid.Properties(SOAP_TYPE, BubbleRegistry.SOAP, BubbleRegistry.FLOWING_SOAP)
			.bucket(BubbleRegistry.SOAP_BUCKET)
			.block(BubbleRegistry.SOAP_BLOCK);
	}

	@Override
	public FlowingFluid createSoap(boolean source) {
		return source ? new BaseFlowingFluid.Source(soapProperties()) : new BaseFlowingFluid.Flowing(soapProperties());
	}

	@Override
	public LiquidBlock createSoapBlock(BlockBehaviour.Properties properties) {
		return new LiquidBlock(BubbleRegistry.SOAP.get(), properties);
	}

	@Override
	public MechanicalBubblerBlockEntity createBubbler(BlockPos pos, BlockState state) {
		return new NeoForgeBubblerBlockEntity(pos, state);
	}

	@Override
	public SmartFluidTankBehaviour createSoapTank(SmartBlockEntity be, int capacity) {
		SmartFluidTankBehaviour tank = SmartFluidTankBehaviour.single(be, capacity);
		tank.getPrimaryHandler()
			.setValidator(fluid -> fluid.getFluid()
				.is(BubbleTags.SOAP));
		return tank;
	}

	@Override
	public int getSoap(SmartFluidTankBehaviour tank) {
		return tank.getPrimaryHandler()
			.getFluidAmount();
	}

	@Override
	public void addSoap(SmartFluidTankBehaviour tank, int amount) {
		if (amount > 0)
			tank.getPrimaryHandler()
				.fill(new FluidStack(BubbleRegistry.SOAP.get(), amount), FluidAction.EXECUTE);
		else
			tank.getPrimaryHandler()
				.drain(-amount, FluidAction.EXECUTE);
	}

	@Override
	public boolean exchangeFluid(Level level, Player player, InteractionHand hand, ItemStack stack,
		SmartBlockEntity be) {
		return FluidHelper.tryEmptyItemIntoBE(level, player, hand, stack, be)
			|| FluidHelper.tryFillItemFromBE(level, player, hand, stack, be);
	}

	@Override
	public boolean takesItems(Level level, BlockPos pos, Direction side) {
		return findInventory(level, pos, side) != null;
	}

	@Override
	public int insertItems(Level level, BlockPos pos, Direction side, ItemStack stack) {
		IItemHandler inventory = findInventory(level, pos, side);
		int count = stack.getCount();
		return inventory == null ? 0
			: count - ItemHandlerHelper.insertItemStacked(inventory, stack, false)
				.getCount();
	}

	private static @Nullable IItemHandler findInventory(Level level, BlockPos pos, Direction side) {
		return level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
	}
}
