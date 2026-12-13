package com.benjaamonti.ripperdoc.machine;

import com.benjaamonti.ripperdoc.fabrication.MachineBlock;
import com.benjaamonti.ripperdoc.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
//? if >=26.3 {
/*import net.minecraft.world.level.block.state.properties.EnumProperty;
*///?} else {
import net.minecraft.world.level.block.state.properties.DirectionProperty;
//?}

/**
 * Breaks implants down into scrap: broken chips, burnt circuits and damaged cores. Nothing else takes
 * scrap, but ripperdocs take nothing else. It faces whoever placed it and lights up while it works.
 */
public class ScrapperBlock extends MachineBlock {
    //? if >=26.3 {
    /*public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    *///?} else {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    //?}
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public ScrapperBlock(Properties properties) {
        super(properties, ModBlockEntities.SCRAPPER, true);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    //? if <26.3 {
    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(ScrapperBlock::new);
    }
    //?}

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    /** Sparks off the blades and a grinding sound while it works. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        Direction facing = state.getValue(FACING);
        double x = pos.getX() + 0.5 + facing.getStepX() * 0.52;
        double z = pos.getZ() + 0.5 + facing.getStepZ() * 0.52;
        if (random.nextDouble() < 0.15) {
            level.playLocalSound(x, pos.getY() + 0.5, z, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.4f, 0.8f + random.nextFloat() * 0.4f, false);
        }
        double side = random.nextDouble() * 0.5 - 0.25;
        double fx = x + (facing.getAxis() == Direction.Axis.Z ? side : 0);
        double fz = z + (facing.getAxis() == Direction.Axis.X ? side : 0);
        level.addParticle(ParticleTypes.ELECTRIC_SPARK, fx, pos.getY() + 0.45 + random.nextDouble() * 0.2, fz,
                facing.getStepX() * 0.05, 0.05, facing.getStepZ() * 0.05);
    }
}
