package dev.bubbleworks.fabric;

import java.util.function.Supplier;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.simibubi.create.foundation.fluid.FluidHelper;
import com.tterrag.registrate.fabric.SimpleFlowableFluid;

import dev.bubbleworks.BubbleRegistry;
import dev.bubbleworks.BubbleTags;
import dev.bubbleworks.Bubbleworks;
import dev.bubbleworks.MechanicalBubblerBlockEntity;
import dev.bubbleworks.Platform;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

/** Fabric counts fluids in droplets, of which 81 make up a millibucket. */
public class FabricPlatform implements Platform {

	private static final long DROPLETS = FluidConstants.BUCKET / 1000;

	@Override
	public <T> Supplier<T> register(Registry<? super T> registry, String name, Supplier<T> factory) {
		T value = Registry.register(registry, Bubbleworks.asResource(name), factory.get());
		return () -> value;
	}

	private static SimpleFlowableFluid.Properties soapProperties() {
		return new SimpleFlowableFluid.Properties(() -> BubbleRegistry.SOAP.get(), () -> BubbleRegistry.FLOWING_SOAP.get())
			.bucket(() -> BubbleRegistry.SOAP_BUCKET.get())
			.block(() -> BubbleRegistry.SOAP_BLOCK.get())
			.blastResistance(100);
	}

	@Override
	public FlowingFluid createSoap(boolean source) {
		return source ? new SimpleFlowableFluid.Source(soapProperties())
			: new SimpleFlowableFluid.Flowing(soapProperties());
	}

	@Override
	public LiquidBlock createSoapBlock(BlockBehaviour.Properties properties) {
		return new LiquidBlock(BubbleRegistry.SOAP.get(), properties);
	}

	@Override
	public MechanicalBubblerBlockEntity createBubbler(BlockPos pos, BlockState state) {
		return new FabricBubblerBlockEntity(pos, state);
	}

	@Override
	public SmartFluidTankBehaviour createSoapTank(SmartBlockEntity be, int capacity) {
		SmartFluidTankBehaviour tank = SmartFluidTankBehaviour.single(be, capacity * DROPLETS);
		tank.getPrimaryHandler()
			.setValidator(fluid -> fluid.getFluid()
				.is(BubbleTags.SOAP));
		return tank;
	}

	@Override
	public int getSoap(SmartFluidTankBehaviour tank) {
		return (int) (tank.getPrimaryHandler()
			.getFluidAmount() / DROPLETS);
	}

	@Override
	public void addSoap(SmartFluidTankBehaviour tank, int amount) {
		var handler = tank.getPrimaryHandler();
		try (Transaction transaction = Transaction.openOuter()) {
			if (amount > 0)
				handler.insert(FluidVariant.of(BubbleRegistry.SOAP.get()), amount * DROPLETS, transaction);
			else
				handler.extract(handler.getResource(), -amount * DROPLETS, transaction);
			transaction.commit();
		}
	}

	@Override
	public boolean exchangeFluid(Level level, Player player, InteractionHand hand, ItemStack stack,
		SmartBlockEntity be) {
		return FluidHelper.tryEmptyItemIntoBE(level, player, hand, stack, be, Direction.NORTH)
			|| FluidHelper.tryFillItemFromBE(level, player, hand, stack, be, Direction.NORTH);
	}

	@Override
	public boolean takesItems(Level level, BlockPos pos, Direction side) {
		Storage<ItemVariant> inventory = ItemStorage.SIDED.find(level, pos, side);
		return inventory != null && inventory.supportsInsertion();
	}

	@Override
	public int insertItems(Level level, BlockPos pos, Direction side, ItemStack stack) {
		Storage<ItemVariant> inventory = ItemStorage.SIDED.find(level, pos, side);
		try (Transaction transaction = Transaction.openOuter()) {
			long moved =
				StorageUtil.tryInsertStacking(inventory, ItemVariant.of(stack), stack.getCount(), transaction);
			transaction.commit();
			return (int) moved;
		}
	}
}
