package dev.bubbleworks.neoforge;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.simibubi.create.foundation.fluid.FluidHelper;
import com.simibubi.create.foundation.fluid.SmartFluidTank;

import dev.bubbleworks.BubbleCatcherBlockEntity;
import dev.bubbleworks.BubbleRegistry;
import dev.bubbleworks.BubbleTags;
import dev.bubbleworks.Bubbleworks;
import dev.bubbleworks.MechanicalBubblerBlock;
import dev.bubbleworks.MechanicalBubblerBlockEntity;
import dev.bubbleworks.Platform;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public class NeoForgePlatform implements Platform {

	private static final Map<Registry<?>, DeferredRegister<?>> REGISTERS = new HashMap<>();
	private static final DeferredRegister<FluidType> FLUID_TYPES =
		DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Bubbleworks.ID);

	private static final Supplier<FluidType> SOAP_TYPE = FLUID_TYPES.register("soap", () -> new FluidType(
		FluidType.Properties.create()
			.density(1050)
			.viscosity(1400)
			.isWaterLike(true)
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
	public <R, T extends R> Supplier<T> register(Registry<R> registry, String name,
		Function<ResourceKey<R>, T> factory) {
		DeferredRegister<R> register = (DeferredRegister<R>) REGISTERS.computeIfAbsent(registry,
			key -> DeferredRegister.create(key.key(), Bubbleworks.ID));
		ResourceKey<R> key = ResourceKey.create((ResourceKey<? extends Registry<R>>) registry.key(),
			Bubbleworks.asResource(name));
		return register.register(name, () -> factory.apply(key));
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
	public MechanicalBubblerBlock createBubblerBlock(BlockBehaviour.Properties properties) {
		return new NeoForgeBubblerBlock(properties);
	}

	@Override
	public MechanicalBubblerBlockEntity createBubbler(BlockPos pos, BlockState state) {
		return new NeoForgeBubblerBlockEntity(pos, state);
	}

	@Override
	public BubbleCatcherBlockEntity createCatcher(BlockPos pos, BlockState state) {
		return new NeoForgeCatcherBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityType<T> createType(BiFunction<BlockPos, BlockState, T> factory,
		Block block) {
		return new BlockEntityType<>(factory::apply, block);
	}

	@Override
	public SmartFluidTankBehaviour createSoapTank(SmartBlockEntity be, int capacity) {
		SmartFluidTankBehaviour tank = SmartFluidTankBehaviour.single(be, capacity);
		tank.getPrimaryHandler()
			.setValidator(fluid -> fluid.is(BubbleTags.SOAP));
		return tank;
	}

	@Override
	public int getSoap(SmartFluidTankBehaviour tank) {
		return tank.getPrimaryHandler()
			.getFluidAmount();
	}

	@Override
	public void addSoap(SmartFluidTankBehaviour tank, int amount) {
		SmartFluidTank handler = tank.getPrimaryHandler();
		FluidStack soap = handler.getFluid();
		int left = soap.getAmount() + amount;
		if (left <= 0)
			handler.setFluid(FluidStack.EMPTY);
		else
			handler.setFluid(soap.isEmpty() ? new FluidStack(BubbleRegistry.SOAP.get(), left)
				: soap.copyWithAmount(left));
	}

	@Override
	public boolean exchangeFluid(Level level, Player player, InteractionHand hand, ItemStack stack,
		SmartBlockEntity be) {
		return FluidHelper.tryEmptyItemIntoBE(level, player, hand, stack, be)
			|| FluidHelper.tryFillItemFromBE(level, player, hand, stack, be);
	}

	@Override
	public boolean takesItems(Level level, BlockPos pos, Direction side) {
		return level.getCapability(Capabilities.Item.BLOCK, pos, side) != null;
	}

	@Override
	public int insertItems(Level level, BlockPos pos, Direction side, ItemStack stack) {
		ResourceHandler<ItemResource> inventory = level.getCapability(Capabilities.Item.BLOCK, pos, side);
		if (inventory == null)
			return 0;
		try (Transaction transaction = Transaction.openRoot()) {
			int moved =
				ResourceHandlerUtil.insertStacking(inventory, ItemResource.of(stack), stack.getCount(), transaction);
			transaction.commit();
			return moved;
		}
	}
}
