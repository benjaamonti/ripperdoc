package com.benjaamonti.ripperdoc.machine;

import com.benjaamonti.ripperdoc.registry.ModBlockEntities;
import com.benjaamonti.ripperdoc.registry.ModBlocks;
//? if <26.3 {
import com.mojang.serialization.MapCodec;
//?}
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
//? if >=26.3 {
/*import net.minecraft.world.level.block.state.properties.EnumProperty;
*///?} else {
import net.minecraft.world.level.block.state.properties.DirectionProperty;
//?}
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import java.util.List;

/**
 * The Radio Kit sits on any solid block. The Radio Beacon only works on top of a radio tower:
 * a 3x3 base of Radio Tower Components four high with a single column going up to ten.
 * Either one stops broadcasting while it gets a redstone signal.
 */
public class RadioBlock extends BaseEntityBlock {
    //? if >=26.3 {
    /*public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    *///?} else {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    //?}
    public static final int TOWER_HEIGHT = 10;
    public static final int TOWER_BASE_HEIGHT = 4;

    private static final VoxelShape KIT = Block.box(3, 0, 3, 13, 9, 13);
    private static final VoxelShape LARGE = Block.box(1, 0, 1, 15, 14, 15);

    private final RadioBeacons.Tier tier;

    public RadioBlock(Properties properties, RadioBeacons.Tier tier) {
        super(properties);
        this.tier = tier;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public RadioBeacons.Tier tier() {
        return tier;
    }

    private boolean isLarge() {
        return tier == RadioBeacons.Tier.LARGE_RADIO;
    }

    //? if <26.3 {
    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(properties -> new RadioBlock(properties, tier));
    }
    //?}

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return isLarge() ? LARGE : KIT;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        BlockState under = level.getBlockState(below);
        return under.is(ModBlocks.RADIO_POST.get()) || under.isFaceSturdy(level, below, Direction.UP);
    }

    //? if >=26.3 {
    /*@Override
    protected BlockState updateShape(BlockState state, LevelReader level, net.minecraft.world.level.ScheduledTickAccess ticks,
                                     BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighbor,
                                     net.minecraft.util.RandomSource random) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, level, ticks, pos, direction, neighborPos, neighbor, random);
    }
    *///?} else {
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }
    //?}

    /** True if the tower under a Radio Beacon is complete. */
    public static boolean hasTower(BlockGetter level, BlockPos radio) {
        BlockPos base = radio.below(TOWER_HEIGHT);
        Block post = ModBlocks.RADIO_POST.get();
        for (int y = 0; y < TOWER_HEIGHT; y++) {
            int r = y < TOWER_BASE_HEIGHT ? 1 : 0;
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    if (!level.getBlockState(base.offset(x, y, z)).is(post)) return false;
                }
            }
        }
        return true;
    }

    public boolean isWorking(Level level, BlockPos pos) {
        if (level.hasNeighborSignal(pos)) return false;
        if (!isLarge()) return true;
        return hasTower(level, pos) && !level.hasNeighborSignal(pos.below(TOWER_HEIGHT));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RadioBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.RADIO.get(), (lvl, pos, st, be) -> be.serverTick());
    }
}
