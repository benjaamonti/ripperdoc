package com.benjaamonti.ripperdoc.world;

import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What the abandoned house over a bunker's stairs is built from, so it looks like one more house of
 * the village it stands beside: oak and cobblestone on the plains, sandstone in the desert, acacia
 * and terracotta on the savanna, spruce in the taiga and the snow.
 */
public enum BunkerStyle {
    PLAINS(blocks(Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE),
            Blocks.OAK_LOG, blocks(Blocks.OAK_PLANKS, Blocks.OAK_PLANKS, Blocks.OAK_PLANKS, Blocks.STRIPPED_OAK_LOG),
            blocks(Blocks.OAK_PLANKS, Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS),
            Blocks.OAK_STAIRS, Blocks.OAK_SLAB, false,
            blocks(Blocks.COBWEB, Blocks.OAK_LEAVES, Blocks.MOSS_CARPET), Blocks.VINE),
    DESERT(blocks(Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.SANDSTONE),
            Blocks.CUT_SANDSTONE, blocks(Blocks.SMOOTH_SANDSTONE, Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE),
            blocks(Blocks.CUT_SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.SAND),
            Blocks.SMOOTH_SANDSTONE_STAIRS, Blocks.SMOOTH_SANDSTONE_SLAB, true,
            blocks(Blocks.COBWEB, Blocks.SAND, Blocks.DEAD_BUSH), null),
    SAVANNA(blocks(Blocks.COBBLESTONE, Blocks.TERRACOTTA, Blocks.COBBLESTONE),
            Blocks.ACACIA_LOG, blocks(Blocks.ACACIA_PLANKS, Blocks.TERRACOTTA, Blocks.ACACIA_PLANKS, Blocks.STRIPPED_ACACIA_LOG),
            blocks(Blocks.ACACIA_PLANKS, Blocks.ACACIA_PLANKS, Blocks.COARSE_DIRT),
            Blocks.ACACIA_STAIRS, Blocks.ACACIA_SLAB, false,
            blocks(Blocks.COBWEB, Blocks.ACACIA_LEAVES, Blocks.SHORT_GRASS), null),
    TAIGA(blocks(Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE),
            Blocks.SPRUCE_LOG, blocks(Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_LOG, Blocks.SPRUCE_PLANKS),
            blocks(Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.PODZOL),
            Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB, false,
            blocks(Blocks.COBWEB, Blocks.SPRUCE_LEAVES, Blocks.FERN), Blocks.VINE),
    SNOWY(blocks(Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.COBBLESTONE),
            Blocks.STRIPPED_SPRUCE_LOG, blocks(Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_LOG, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_PLANKS),
            blocks(Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.COARSE_DIRT),
            Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB, false,
            blocks(Blocks.COBWEB, Blocks.SNOW, Blocks.SNOW), null);

    /** The stone the house stands on and its lowest course. */
    public final BlockState[] foundation;
    /** The posts at the corners and beside the door. */
    public final BlockState frame;
    /** The walls above the foundation, with a weathered block here and there. */
    public final BlockState[] walls;
    /** The floorboards, with rot and dirt showing through. */
    public final BlockState[] floor;
    /** The roof, as stairs, and its ridge. */
    public final BlockState roof;
    public final BlockState slab;
    /** Desert houses have flat roofs. */
    public final boolean flatRoof;
    /** What has blown in or grown in since the house was left: cobwebs, leaves, sand, snow. */
    public final BlockState[] debris;
    /** What climbs the outside walls, if anything. */
    public final BlockState creeper;

    BunkerStyle(BlockState[] foundation, Block frame, BlockState[] walls, BlockState[] floor, Block roof, Block slab, boolean flatRoof,
            BlockState[] debris, Block creeper) {
        this.foundation = foundation;
        this.frame = frame.defaultBlockState();
        this.walls = walls;
        this.floor = floor;
        this.roof = roof.defaultBlockState();
        this.slab = slab.defaultBlockState();
        this.flatRoof = flatRoof;
        this.debris = debris;
        this.creeper = creeper == null ? null : creeper.defaultBlockState();
    }

    private static BlockState[] blocks(Block... blocks) {
        BlockState[] states = new BlockState[blocks.length];
        for (int i = 0; i < blocks.length; i++) {
            BlockState state = blocks[i].defaultBlockState();
            if (state.hasProperty(LeavesBlock.PERSISTENT)) state = state.setValue(LeavesBlock.PERSISTENT, true);
            states[i] = state;
        }
        return states;
    }

    /** The style of the village that grows in a biome, or null where no village grows. */
    public static BunkerStyle ofVillage(Holder<Biome> biome) {
        if (biome.is(BiomeTags.HAS_VILLAGE_SNOWY)) return SNOWY;
        if (biome.is(BiomeTags.HAS_VILLAGE_DESERT)) return DESERT;
        if (biome.is(BiomeTags.HAS_VILLAGE_SAVANNA)) return SAVANNA;
        if (biome.is(BiomeTags.HAS_VILLAGE_TAIGA)) return TAIGA;
        if (biome.is(BiomeTags.HAS_VILLAGE_PLAINS)) return PLAINS;
        return null;
    }

    public static BunkerStyle byId(int id) {
        BunkerStyle[] all = values();
        return id >= 0 && id < all.length ? all[id] : PLAINS;
    }
}
