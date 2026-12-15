package com.benjaamonti.ripperdoc.surgery;

import com.benjaamonti.ripperdoc.registry.ModBlockEntities;
//? if <26.3 {
import com.mojang.serialization.MapCodec;
//?}
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A robotic operating room, three blocks wide, high and long. The surgery is planned on the
 * screens of the monitor tower, and the robot arms over the table carry it out once the patient
 * lies down. The plan and the operation live in a {@link SurgeryChamberBlockEntity} on the foot
 * of the table, the machine's core part; the other parts have none.
 *
 * <p>Every block of the machine is a part, numbered by {@link #PART_X} across (left to right,
 * seen from the foot), {@link #PART_Y} up and {@link #PART_Z} along the table, from the foot
 * to the head. {@link #FACING} points from the foot to the head.
 */
public class SurgeryChamberBlock extends HorizontalDirectionalBlock implements EntityBlock {
    //? if <26.3 {
    public static final MapCodec<SurgeryChamberBlock> CODEC = simpleCodec(SurgeryChamberBlock::new);
    //?}
    public static final IntegerProperty PART_X = IntegerProperty.create("part_x", 0, 2);
    public static final IntegerProperty PART_Y = IntegerProperty.create("part_y", 0, 2);
    public static final IntegerProperty PART_Z = IntegerProperty.create("part_z", 0, 2);
    /** How high the top of the table is in its blocks, where the patient lies. */
    public static final double TABLE_TOP = 12.0 / 16.0;

    /** Shapes of each part, by facing (2D data value) and part index. */
    private static final VoxelShape[][] SHAPES = new VoxelShape[4][27];

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (int x = 0; x < 3; x++) {
                for (int y = 0; y < 3; y++) {
                    for (int z = 0; z < 3; z++) {
                        VoxelShape shape = Shapes.empty();
                        for (int[] box : SurgeryChamberShapes.boxes(x, y, z)) shape = Shapes.or(shape, rotated(box, facing));
                        SHAPES[facing.get2DDataValue()][index(x, y, z)] = shape.optimize();
                    }
                }
            }
        }
    }

    public SurgeryChamberBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.SOUTH)
                .setValue(PART_X, 1)
                .setValue(PART_Y, 0)
                .setValue(PART_Z, 0));
    }

    //? if <26.3 {
    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }
    //?}

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART_X, PART_Y, PART_Z);
    }

    /** The state of one part of a machine facing this way. */
    public BlockState part(Direction facing, int x, int y, int z) {
        return defaultBlockState().setValue(FACING, facing).setValue(PART_X, x).setValue(PART_Y, y).setValue(PART_Z, z);
    }

    // ---- Shape ----

    private static int index(int x, int y, int z) {
        return (x * 3 + y) * 3 + z;
    }

    /** Turns a box drawn for the machine facing south to face the given way. */
    private static VoxelShape rotated(int[] b, Direction facing) {
        return switch (facing) {
            case WEST -> Block.box(16 - b[5], b[1], b[0], 16 - b[2], b[4], b[3]);
            case NORTH -> Block.box(16 - b[3], b[1], 16 - b[5], 16 - b[0], b[4], 16 - b[2]);
            case EAST -> Block.box(b[2], b[1], 16 - b[3], b[5], b[4], 16 - b[0]);
            default -> Block.box(b[0], b[1], b[2], b[3], b[4], b[5]);
        };
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(FACING).get2DDataValue()][index(state.getValue(PART_X), state.getValue(PART_Y), state.getValue(PART_Z))];
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        // A mirror swaps the left and right of the machine, whichever way it lies.
        if (mirror == Mirror.NONE) return state;
        return super.mirror(state, mirror).setValue(PART_X, 2 - state.getValue(PART_X));
    }

    // ---- The machine as a whole ----

    /** Where a machine stands: the foot of its table, and the way it points. */
    public record Machine(BlockPos foot, Direction facing) {
        /** The position of a part. */
        public BlockPos part(int x, int y, int z) {
            return foot.relative(facing.getCounterClockWise(), x - 1).above(y).relative(facing, z);
        }

        /** The head of the table, where the patient lies. */
        public BlockPos bed() {
            return part(1, 0, 2);
        }

        /** Where the patient steps out: just past the foot of the table. */
        public BlockPos exit() {
            return foot.relative(facing.getOpposite());
        }

        /** The whole machine. */
        public AABB box() {
            return AABB.encapsulatingFullBlocks(part(0, 0, 0), part(2, 2, 2));
        }

        /** The space over the table, where a patient stands or lies. */
        public AABB table() {
            return AABB.encapsulatingFullBlocks(part(1, 0, 0), part(1, 2, 2));
        }

        boolean belongs(BlockState state, int x, int y, int z) {
            return state.getBlock() instanceof SurgeryChamberBlock && state.getValue(FACING) == facing
                    && state.getValue(PART_X) == x && state.getValue(PART_Y) == y && state.getValue(PART_Z) == z;
        }

        /** The block entity that runs the machine, made if it's missing. */
        @Nullable
        public SurgeryChamberBlockEntity core(Level level) {
            return level.getBlockEntity(foot) instanceof SurgeryChamberBlockEntity core ? core : null;
        }
    }

    /** The machine this part belongs to. */
    public static Machine machine(BlockState state, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockPos foot = pos.relative(facing.getCounterClockWise(), 1 - state.getValue(PART_X))
                .below(state.getValue(PART_Y))
                .relative(facing, -state.getValue(PART_Z));
        return new Machine(foot.immutable(), facing);
    }

    /** True for the part that holds the machine's block entity: the foot of the table. */
    public static boolean isCore(BlockState state) {
        return state.getValue(PART_X) == 1 && state.getValue(PART_Y) == 0 && state.getValue(PART_Z) == 0;
    }

    /** True for the parts of the monitor tower, whose screens plan the surgery. */
    public static boolean isScreen(BlockState state) {
        return state.getValue(PART_X) == 2 && state.getValue(PART_Z) == 0;
    }

    // ---- Block entity ----

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return isCore(state) ? new SurgeryChamberBlockEntity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || !isCore(state) || type != ModBlockEntities.SURGERY_CHAMBER.get()) return null;
        return (lvl, pos, st, be) -> SurgeryChamberBlockEntity.serverTick(lvl, pos, st, (SurgeryChamberBlockEntity) be);
    }

    // ---- Placing and breaking ----

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        Direction facing = context.getHorizontalDirection();
        Machine machine = new Machine(context.getClickedPos(), facing);
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                for (int z = 0; z < 3; z++) {
                    BlockPos pos = machine.part(x, y, z);
                    if (pos.getY() >= level.getMaxBuildHeight() || !level.getBlockState(pos).canBeReplaced(context)
                            || !level.isUnobstructed(part(facing, x, y, z), pos, CollisionContext.empty())) {
                        if (!level.isClientSide() && context.getPlayer() != null) {
                            context.getPlayer().displayClientMessage(Component.translatable("ripperdoc.surgery.no_room"), true);
                        }
                        return null;
                    }
                }
            }
        }
        return part(facing, 1, 0, 0);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        Machine machine = machine(state, pos);
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                for (int z = 0; z < 3; z++) {
                    BlockPos part = machine.part(x, y, z);
                    if (!part.equals(pos)) level.setBlock(part, part(machine.facing(), x, y, z), Block.UPDATE_ALL);
                }
            }
        }
    }

    //? if >=26.3 {
    /*@Override
    protected void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, boolean movedByPiston) {
        removeWholeMachine(state, level, pos);
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }
    *///?} else {
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) removeWholeMachine(state, level, pos);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
    //?}

    /** One part gone takes the whole machine with it; only the broken part drops the item. */
    private static void removeWholeMachine(BlockState state, Level level, BlockPos pos) {
        Machine machine = machine(state, pos);
        if (!level.isClientSide() && level.getBlockEntity(machine.foot()) instanceof SurgeryChamberBlockEntity core) {
            core.dropContents();
        }
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                for (int z = 0; z < 3; z++) {
                    BlockPos part = machine.part(x, y, z);
                    if (!part.equals(pos) && machine.belongs(level.getBlockState(part), x, y, z)) {
                        level.setBlock(part, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                    }
                }
            }
        }
    }

    // ---- The table ----

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) return InteractionResult.SUCCESS;
        SurgeryChamberBlockEntity core = machine(state, pos).core(level);
        if (core == null) return InteractionResult.CONSUME;
        // The screens plan the surgery; anywhere else on the machine, you lie down for it.
        if (isScreen(state)) {
            core.open(serverPlayer);
        } else {
            core.onPatientLay(serverPlayer);
        }
        return InteractionResult.CONSUME;
    }

    //? if <26.3 {
    @Override
    public boolean isBed(BlockState state, BlockGetter level, BlockPos pos, @Nullable LivingEntity sleeper) {
        return state.getValue(PART_X) == 1 && state.getValue(PART_Y) == 0 && state.getValue(PART_Z) == 2;
    }

    @Override
    public Direction getBedDirection(BlockState state, LevelReader level, BlockPos pos) {
        return state.getValue(FACING);
    }

    @Override
    public void setBedOccupied(BlockState state, Level level, BlockPos pos, LivingEntity sleeper, boolean occupied) {
        // Nothing to show: the chamber keeps track of who is on the table.
    }
    //?}
}
