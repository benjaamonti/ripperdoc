package com.benjaamonti.ripperdoc.surgery;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Two blocks tall, with a door on the front. Step inside and close the door, and the Robosurgeon
 * on top carries out the planned operation.
 */
public class SurgeryChamberBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<SurgeryChamberBlock> CODEC = simpleCodec(SurgeryChamberBlock::new);
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    private static final Map<Direction, VoxelShape> WALLS = new EnumMap<>(Direction.class);
    private static final VoxelShape FLOOR = Block.box(0, 0, 0, 16, 1, 16);
    private static final VoxelShape ROOF = Block.box(0, 15, 0, 16, 16, 16);

    static {
        WALLS.put(Direction.NORTH, Block.box(0, 0, 0, 16, 16, 2));
        WALLS.put(Direction.SOUTH, Block.box(0, 0, 14, 16, 16, 16));
        WALLS.put(Direction.WEST, Block.box(0, 0, 0, 2, 16, 16));
        WALLS.put(Direction.EAST, Block.box(14, 0, 0, 16, 16, 16));
    }

    public SurgeryChamberBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(HALF, DoubleBlockHalf.LOWER)
                .setValue(OPEN, true));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF, OPEN);
    }

    // ---- Shape ----

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction front = state.getValue(FACING);
        VoxelShape shape = state.getValue(HALF) == DoubleBlockHalf.LOWER ? FLOOR : ROOF;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (side == front && state.getValue(OPEN)) continue;
            shape = Shapes.or(shape, WALLS.get(side));
        }
        return shape;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    // ---- Placing and breaking, like a door ----

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        if (pos.getY() >= level.getMaxBuildHeight() - 1 || !level.getBlockState(pos.above()).canBeReplaced(context)) return null;
        return defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(HALF, DoubleBlockHalf.LOWER)
                .setValue(OPEN, true);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (state.getValue(HALF) == DoubleBlockHalf.LOWER) return true;
        BlockState below = level.getBlockState(pos.below());
        return below.is(this) && below.getValue(HALF) == DoubleBlockHalf.LOWER;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        DoubleBlockHalf half = state.getValue(HALF);
        if (direction.getAxis() == Direction.Axis.Y && (half == DoubleBlockHalf.LOWER) == (direction == Direction.UP)) {
            if (!neighbor.is(this) || neighbor.getValue(HALF) == half) return Blocks.AIR.defaultBlockState();
            return state.setValue(OPEN, neighbor.getValue(OPEN)).setValue(FACING, neighbor.getValue(FACING));
        }
        return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // In creative, breaking the top half shouldn't make the bottom half drop an item.
        if (!level.isClientSide && player.isCreative() && state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockPos below = pos.below();
            BlockState belowState = level.getBlockState(below);
            if (belowState.is(this) && belowState.getValue(HALF) == DoubleBlockHalf.LOWER) {
                level.setBlock(below, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                level.levelEvent(player, 2001, below, Block.getId(belowState));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    // ---- The door ----

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos lower = lowerPos(state, pos);
        RobosurgeonBlockEntity surgeon = robosurgeon(level, lower);
        if (surgeon != null && surgeon.isOperating()) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("ripperdoc.surgery.in_progress"), true);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        boolean open = !state.getValue(OPEN);
        setOpen(level, lower, open);
        if (!open && !level.isClientSide && surgeon != null) {
            surgeon.onDoorClosed(lower, player instanceof ServerPlayer serverPlayer ? serverPlayer : null);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Opens or closes the door, given the position of the bottom half. */
    public static void setOpen(Level level, BlockPos lower, boolean open) {
        BlockState state = level.getBlockState(lower);
        if (!(state.getBlock() instanceof SurgeryChamberBlock) || state.getValue(OPEN) == open) return;
        level.setBlock(lower, state.setValue(OPEN, open), Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
        BlockState upper = level.getBlockState(lower.above());
        if (upper.getBlock() instanceof SurgeryChamberBlock) {
            level.setBlock(lower.above(), upper.setValue(OPEN, open), Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
        }
        level.playSound(null, lower, open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    public static BlockPos lowerPos(BlockState state, BlockPos pos) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
    }

    /** The Robosurgeon sits right on top of the chamber. */
    @Nullable
    public static RobosurgeonBlockEntity robosurgeon(Level level, BlockPos lower) {
        return level.getBlockEntity(lower.above(2)) instanceof RobosurgeonBlockEntity surgeon ? surgeon : null;
    }
}
