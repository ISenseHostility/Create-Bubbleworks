package dev.bubbleworks;

import java.util.EnumMap;
import java.util.Map;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A net that empties bubbles into the block behind it. It faces away from that block, like a funnel. */
public class BubbleCatcherBlock extends Block implements IBE<BubbleCatcherBlockEntity>, IWrenchable {

	public static final DirectionProperty FACING = BlockStateProperties.FACING;

	/** The frame sticks out further than the net inside it, which is what stops a bubble. */
	private static final Map<Direction, VoxelShape> FRAME = slabs(6);
	private static final Map<Direction, VoxelShape> NET = slabs(4);

	public BubbleCatcherBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP));
	}

	/** A slab against the back of the block, for every way that it can face. */
	private static Map<Direction, VoxelShape> slabs(int thickness) {
		Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
		shapes.put(Direction.UP, Block.box(0, 0, 0, 16, thickness, 16));
		shapes.put(Direction.DOWN, Block.box(0, 16 - thickness, 0, 16, 16, 16));
		shapes.put(Direction.SOUTH, Block.box(0, 0, 0, 16, 16, thickness));
		shapes.put(Direction.NORTH, Block.box(0, 0, 16 - thickness, 16, 16, 16));
		shapes.put(Direction.EAST, Block.box(0, 0, 0, thickness, 16, 16));
		shapes.put(Direction.WEST, Block.box(16 - thickness, 0, 0, 16, 16, 16));
		return shapes;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING));
	}

	/** Goes on the block that was clicked. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getClickedFace());
	}

	@Override
	public BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	public BlockState mirror(BlockState state, Mirror mirror) {
		return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return FRAME.get(state.getValue(FACING));
	}

	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
		CollisionContext context) {
		return NET.get(state.getValue(FACING));
	}

	@Override
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	@Override
	public Class<BubbleCatcherBlockEntity> getBlockEntityClass() {
		return BubbleCatcherBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends BubbleCatcherBlockEntity> getBlockEntityType() {
		return BubbleRegistry.BUBBLE_CATCHER_BE.get();
	}
}
