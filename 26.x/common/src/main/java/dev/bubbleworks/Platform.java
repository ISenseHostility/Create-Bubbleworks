package dev.bubbleworks;

import java.util.ServiceLoader;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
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

/** What works differently on NeoForge and Fabric. Amounts of fluid are always in millibuckets here. */
public interface Platform {

	Platform INSTANCE = ServiceLoader.load(Platform.class, Platform.class.getClassLoader())
		.findFirst()
		.orElseThrow();

	/** Registers something under this mod's ID. The result can't be used until registration is done. */
	<R, T extends R> Supplier<T> register(Registry<R> registry, String name, Function<ResourceKey<R>, T> factory);

	FlowingFluid createSoap(boolean source);

	LiquidBlock createSoapBlock(BlockBehaviour.Properties properties);

	/** The machine, with what only this loader needs to connect it to pipes and funnels. */
	MechanicalBubblerBlock createBubblerBlock(BlockBehaviour.Properties properties);

	MechanicalBubblerBlockEntity createBubbler(BlockPos pos, BlockState state);

	BubbleCatcherBlockEntity createCatcher(BlockPos pos, BlockState state);

	<T extends BlockEntity> BlockEntityType<T> createType(BiFunction<BlockPos, BlockState, T> factory, Block block);

	/** A tank which only takes soap. */
	SmartFluidTankBehaviour createSoapTank(SmartBlockEntity be, int capacity);

	int getSoap(SmartFluidTankBehaviour tank);

	/** Changes the amount of soap in the tank by this much. Negative amounts take soap out. */
	void addSoap(SmartFluidTankBehaviour tank, int amount);

	/** Uses the item on the tank, for example to empty a bucket into it. */
	boolean exchangeFluid(Level level, Player player, InteractionHand hand, ItemStack stack, SmartBlockEntity be);

	/** Whether the block at this position has an inventory that items can go into from this side. */
	boolean takesItems(Level level, BlockPos pos, Direction side);

	/** Puts as much of a stack as possible into a block, and returns how many items that were. May change the stack. */
	int insertItems(Level level, BlockPos pos, Direction side, ItemStack stack);
}
