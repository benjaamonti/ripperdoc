package com.benjaamonti.ripperdoc.world;

import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What the ruin over a bunker's stairs is built from, so it looks like it belongs where it stands:
 * sandstone in the desert, mud brick in a swamp, snow over the stones up north.
 */
public enum BunkerStyle {
    PLAIN(blocks(Blocks.MOSSY_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.MOSSY_COBBLESTONE),
            blocks(Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.GRAVEL, Blocks.COARSE_DIRT, Blocks.MOSS_BLOCK),
            Blocks.STRIPPED_DARK_OAK_LOG, leaves(Blocks.OAK_LEAVES, Blocks.AZALEA_LEAVES), Blocks.MOSS_CARPET, Blocks.MOSS_BLOCK, Blocks.FERN),
    TAIGA(blocks(Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS),
            blocks(Blocks.PODZOL, Blocks.COBBLESTONE, Blocks.GRAVEL, Blocks.COARSE_DIRT),
            Blocks.SPRUCE_LOG, leaves(Blocks.SPRUCE_LEAVES), Blocks.MOSS_CARPET, Blocks.PODZOL, Blocks.FERN),
    SNOWY(blocks(Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.COBBLESTONE, Blocks.PACKED_ICE),
            blocks(Blocks.SNOW_BLOCK, Blocks.STONE_BRICKS, Blocks.GRAVEL, Blocks.SNOW_BLOCK),
            Blocks.STRIPPED_SPRUCE_LOG, leaves(Blocks.SPRUCE_LEAVES), Blocks.SNOW, Blocks.SNOW_BLOCK, null),
    DESERT(blocks(Blocks.SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.CHISELED_SANDSTONE),
            blocks(Blocks.SAND, Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.SAND),
            Blocks.STRIPPED_BIRCH_LOG, blocks(Blocks.SAND), null, Blocks.SAND, Blocks.DEAD_BUSH),
    BADLANDS(blocks(Blocks.RED_SANDSTONE, Blocks.CUT_RED_SANDSTONE, Blocks.TERRACOTTA, Blocks.SMOOTH_RED_SANDSTONE),
            blocks(Blocks.RED_SAND, Blocks.RED_SANDSTONE, Blocks.COARSE_DIRT, Blocks.TERRACOTTA),
            Blocks.STRIPPED_DARK_OAK_LOG, blocks(Blocks.RED_SAND), null, Blocks.RED_SAND, Blocks.DEAD_BUSH),
    JUNGLE(blocks(Blocks.MOSSY_STONE_BRICKS, Blocks.MOSSY_COBBLESTONE, Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS),
            blocks(Blocks.MOSS_BLOCK, Blocks.MOSSY_COBBLESTONE, Blocks.COARSE_DIRT, Blocks.MOSS_BLOCK),
            Blocks.JUNGLE_LOG, leaves(Blocks.JUNGLE_LEAVES, Blocks.OAK_LEAVES), Blocks.MOSS_CARPET, Blocks.MOSS_BLOCK, Blocks.FERN),
    SAVANNA(blocks(Blocks.MUD_BRICKS, Blocks.PACKED_MUD, Blocks.TERRACOTTA, Blocks.COBBLESTONE),
            blocks(Blocks.COARSE_DIRT, Blocks.PACKED_MUD, Blocks.MUD_BRICKS, Blocks.COARSE_DIRT),
            Blocks.ACACIA_LOG, leaves(Blocks.ACACIA_LEAVES), null, Blocks.COARSE_DIRT, null),
    SWAMP(blocks(Blocks.MUD_BRICKS, Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_STONE_BRICKS, Blocks.PACKED_MUD),
            blocks(Blocks.MUD, Blocks.MOSS_BLOCK, Blocks.MUD_BRICKS, Blocks.MUD),
            Blocks.MANGROVE_LOG, leaves(Blocks.MANGROVE_LEAVES, Blocks.OAK_LEAVES), Blocks.MOSS_CARPET, Blocks.MOSS_BLOCK, null);

    /** What the broken walls are made of. */
    public final BlockState[] walls;
    /** What lies on the old floor. */
    public final BlockState[] floor;
    /** The roof beam that came down. */
    public final BlockState beam;
    /** Bushes or drifts that hide the walls. */
    public final BlockState[] cover;
    /** A thin layer on top of things, if any. */
    public final BlockState carpet;
    /** The ground the walls sink into. */
    public final BlockState patch;
    /** A small plant growing on that ground, if any. */
    public final BlockState plant;

    BunkerStyle(BlockState[] walls, BlockState[] floor, Block beam, BlockState[] cover, Block carpet, Block patch, Block plant) {
        this.walls = walls;
        this.floor = floor;
        this.beam = beam.defaultBlockState();
        this.cover = cover;
        this.carpet = carpet == null ? null : carpet.defaultBlockState();
        this.patch = patch.defaultBlockState();
        this.plant = plant == null ? null : plant.defaultBlockState();
    }

    private static BlockState[] blocks(Block... blocks) {
        BlockState[] states = new BlockState[blocks.length];
        for (int i = 0; i < blocks.length; i++) states[i] = blocks[i].defaultBlockState();
        return states;
    }

    private static BlockState[] leaves(Block... blocks) {
        BlockState[] states = new BlockState[blocks.length];
        for (int i = 0; i < blocks.length; i++) states[i] = blocks[i].defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        return states;
    }

    /** The style for the biome the stairs come up in. */
    public static BunkerStyle of(Holder<Biome> biome) {
        if (biome.is(BiomeTags.HAS_IGLOO) || biome.is(BiomeTags.SPAWNS_SNOW_FOXES)) return SNOWY;
        if (biome.is(BiomeTags.IS_BADLANDS)) return BADLANDS;
        if (biome.is(BiomeTags.HAS_DESERT_PYRAMID) || biome.is(BiomeTags.IS_BEACH)) return DESERT;
        if (biome.is(BiomeTags.HAS_SWAMP_HUT) || biome.is(BiomeTags.HAS_RUINED_PORTAL_SWAMP)) return SWAMP;
        if (biome.is(BiomeTags.IS_JUNGLE)) return JUNGLE;
        if (biome.is(BiomeTags.IS_SAVANNA)) return SAVANNA;
        if (biome.is(BiomeTags.IS_TAIGA)) return TAIGA;
        return PLAIN;
    }

    public static BunkerStyle byId(int id) {
        BunkerStyle[] all = values();
        return id >= 0 && id < all.length ? all[id] : PLAIN;
    }
}
