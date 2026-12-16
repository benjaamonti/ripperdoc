package com.benjaamonti.ripperdoc.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Glass panes, iron bars, fences and walls placed by a structure piece keep their bare shape until
 * something next to them changes. Vanilla fixes this for bars and some fences, not for panes or
 * walls, so the pieces mark every such block to join up with what's beside it once its chunk is done.
 */
final class Connecting {
    private Connecting() {}

    static void mark(WorldGenLevel level, BlockState state, BlockPos pos, BoundingBox box) {
        Block block = state.getBlock();
        if (!(block instanceof CrossCollisionBlock || block instanceof WallBlock)) return;
        if (!box.isInside(pos) || !level.getBlockState(pos).is(block)) return;
        //? if >=26.3 {
        /*level.getChunk(pos).markPosForPostProcessing(pos);
        *///?} else {
        level.getChunk(pos).markPosForPostprocessing(pos);
        //?}
    }
}
