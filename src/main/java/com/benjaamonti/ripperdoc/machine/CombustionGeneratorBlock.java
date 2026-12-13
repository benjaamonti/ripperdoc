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
 * Burns furnace fuel, lava included, into Forge Energy and hands it to the blocks around it, so a
 * Cyberware Charger works without any other mod. It faces whoever placed it and glows while it burns.
 */
public class CombustionGeneratorBlock extends MachineBlock {
    //? if >=26.3 {
    /*public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    *///?} else {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    //?}
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public CombustionGeneratorBlock(Properties properties) {
        super(properties, ModBlockEntities.COMBUSTION_GENERATOR, true);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    //? if <26.3 {
    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(CombustionGeneratorBlock::new);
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

    /** A little smoke and a crackle out of the grille while it burns, like a furnace. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 1.02;
        double z = pos.getZ() + 0.5;
        if (random.nextDouble() < 0.1) {
            level.playLocalSound(x, pos.getY(), z, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.8f, 0.9f, false);
        }
        level.addParticle(ParticleTypes.SMOKE, x + (random.nextDouble() - 0.5) * 0.3, y, z + (random.nextDouble() - 0.5) * 0.3, 0, 0.04, 0);
        Direction facing = state.getValue(FACING);
        double side = random.nextDouble() * 0.5 - 0.25;
        double fx = x + facing.getStepX() * 0.52 + (facing.getAxis() == Direction.Axis.Z ? side : 0);
        double fz = z + facing.getStepZ() * 0.52 + (facing.getAxis() == Direction.Axis.X ? side : 0);
        level.addParticle(ParticleTypes.FLAME, fx, pos.getY() + 0.2 + random.nextDouble() * 0.15, fz, 0, 0, 0);
    }
}
