package com.benjaamonti.ripperdoc.world;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.npc.RipperdocNpc;
import com.benjaamonti.ripperdoc.registry.ModBlocks;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import com.benjaamonti.ripperdoc.registry.ModStructures;
import com.benjaamonti.ripperdoc.surgery.SurgeryChamberBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.ScatteredFeaturePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The clinic: one room behind an iron door, with a surgery chamber at the back,
 * a workbench, a recovery bed and a chest of parts, and the ripperdoc who lives there.
 *
 * <p>Local coordinates: x runs 0 to 10 across the front, z runs from the porch (0) through the
 * front wall (1) to the back wall (9), and y 0 is the floor. In these coordinates
 * {@link Direction#NORTH} points into the building and {@link Direction#SOUTH} out the front.
 */
public class ClinicPiece extends ScatteredFeaturePiece {
    public static final ResourceKey<LootTable> LOOT =
            ResourceKey.create(Registries.LOOT_TABLE, Ripperdoc.id("chests/clinic"));
    private static final int WIDTH = 11;
    private static final int HEIGHT = 7;
    private static final int DEPTH = 10;
    /** Where the ripperdoc stands when the clinic is built, and the middle of where they stay. */
    public static final int DOC_X = 5;
    public static final int DOC_Z = 5;

    private boolean spawnedDoc;

    public ClinicPiece(RandomSource random, int x, int z) {
        super(ModStructures.CLINIC_PIECE.get(), x, 64, z, WIDTH, HEIGHT, DEPTH, getRandomHorizontalDirection(random));
    }

    public ClinicPiece(CompoundTag tag) {
        super(ModStructures.CLINIC_PIECE.get(), tag);
        spawnedDoc = tag.getBoolean("Doc");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putBoolean("Doc", spawnedDoc);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        if (!updateAverageGroundHeight(level, box, -1)) return;

        BlockState floor = Blocks.POLISHED_ANDESITE.defaultBlockState();
        BlockState wall = Blocks.GRAY_CONCRETE.defaultBlockState();
        BlockState trim = Blocks.BLACK_CONCRETE.defaultBlockState();
        BlockState neon = Blocks.CYAN_CONCRETE.defaultBlockState();
        BlockState glass = Blocks.CYAN_STAINED_GLASS.defaultBlockState();
        BlockState light = Blocks.SEA_LANTERN.defaultBlockState();

        // Clear the lot, then lay the slab the clinic stands on, with a foundation under it.
        generateAirBox(level, box, 0, 1, 0, 10, 6, 9);
        generateBox(level, box, 0, 0, 0, 10, 0, 9, floor, floor, false);
        for (int x = 0; x <= 10; x++) {
            for (int z = 0; z <= 9; z++) fillColumnDown(level, Blocks.COBBLED_DEEPSLATE.defaultBlockState(), x, -1, z, box);
        }

        // Walls, black corners, a black band under the roof and a cyan one across the front.
        ring(level, box, 1, 4, wall);
        for (int x : new int[] {0, 10}) {
            for (int z : new int[] {1, 9}) generateBox(level, box, x, 1, z, x, 4, z, trim, trim, false);
        }
        ring(level, box, 4, 4, trim);
        generateBox(level, box, 1, 4, 1, 9, 4, 1, neon, neon, false);

        // Flat roof with a parapet and a mast.
        generateBox(level, box, 0, 5, 1, 10, 5, 9, floor, floor, false);
        ring(level, box, 6, 6, trim);
        placeBlock(level, Blocks.LIGHTNING_ROD.defaultBlockState(), 8, 6, 7, box);
        placeBlock(level, Blocks.LIGHTNING_ROD.defaultBlockState(), 8, 7, 7, box);
        placeBlock(level, light, 5, 6, 1, box);

        // Windows: two on the front, two on each side.
        generateBox(level, box, 2, 2, 1, 3, 3, 1, glass, glass, false);
        generateBox(level, box, 7, 2, 1, 8, 3, 1, glass, glass, false);
        generateBox(level, box, 0, 2, 4, 0, 3, 6, glass, glass, false);
        generateBox(level, box, 10, 2, 4, 10, 3, 6, glass, glass, false);

        // The iron door, with a button outside and one inside: the ripperdoc can't let themselves out.
        BlockState door = Blocks.IRON_DOOR.defaultBlockState()
                .setValue(DoorBlock.FACING, Direction.NORTH)
                .setValue(DoorBlock.HINGE, DoorHingeSide.LEFT);
        placeBlock(level, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), DOC_X, 1, 1, box);
        placeBlock(level, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), DOC_X, 2, 1, box);
        BlockState button = Blocks.POLISHED_BLACKSTONE_BUTTON.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.WALL);
        placeBlock(level, button.setValue(ButtonBlock.FACING, Direction.SOUTH), DOC_X + 1, 2, 0, box);
        placeBlock(level, button.setValue(ButtonBlock.FACING, Direction.NORTH), DOC_X - 1, 2, 2, box);
        placeBlock(level, light, DOC_X, 3, 1, box);
        placeBlock(level, Blocks.LANTERN.defaultBlockState(), 1, 1, 0, box);
        placeBlock(level, Blocks.LANTERN.defaultBlockState(), 9, 1, 0, box);

        // Ceiling lights.
        for (int x : new int[] {3, 7}) {
            for (int z : new int[] {3, 7}) placeBlock(level, light, x, 5, z, box);
        }

        // The operating corner: the surgery machine along the left wall, its head at the back.
        // The machine points into the building (+z here) and its parts run across to the left
        // (-x here).
        SurgeryChamberBlock chamber = ModBlocks.SURGERY_CHAMBER.get();
        for (int px = 0; px < 3; px++) {
            for (int py = 0; py < 3; py++) {
                for (int pz = 0; pz < 3; pz++) {
                    BlockState part = chamber.part(Direction.NORTH, px, py, pz);
                    placeBlock(level, part, 3 - px, 1 + py, 6 + pz, box);
                    // Only the core part keeps a block entity; worldgen marks every part for one.
                    BlockPos at = getWorldPos(3 - px, 1 + py, 6 + pz);
                    if (!SurgeryChamberBlock.isCore(part) && box.isInside(at)) level.getChunk(at).removeBlockEntity(at);
                }
            }
        }
        placeBlock(level, Blocks.CAULDRON.defaultBlockState(), 5, 1, 8, box);

        // The bench: engineering table, parts box and the chest.
        placeBlock(level, facing(ModBlocks.ENGINEERING_TABLE.get(), Direction.SOUTH), 7, 1, 8, box);
        placeBlock(level, facing(ModBlocks.COMPONENT_BOX.get(), Direction.SOUTH), 8, 1, 8, box);
        placeBlock(level, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH), 9, 1, 8, box);
        BlockPos chestPos = getWorldPos(9, 1, 8);
        if (box.isInside(chestPos) && level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
            chest.setLootTable(LOOT, random.nextLong());
        }
        placeBlock(level, Blocks.POTTED_FERN.defaultBlockState(), 9, 1, 6, box);

        // A recovery bed by the front wall.
        BlockState bed = Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH);
        placeBlock(level, bed.setValue(BedBlock.PART, BedPart.HEAD), 9, 1, 2, box);
        placeBlock(level, bed.setValue(BedBlock.PART, BedPart.FOOT), 9, 1, 3, box);

        spawnDoc(level, box);
    }

    /** The four walls of the building, from y0 to y1. */
    private void ring(WorldGenLevel level, BoundingBox box, int y0, int y1, BlockState state) {
        generateBox(level, box, 0, y0, 1, 10, y1, 1, state, state, false);
        generateBox(level, box, 0, y0, 9, 10, y1, 9, state, state, false);
        generateBox(level, box, 0, y0, 1, 0, y1, 9, state, state, false);
        generateBox(level, box, 10, y0, 1, 10, y1, 9, state, state, false);
    }

    private static BlockState facing(Block block, Direction direction) {
        BlockState state = block.defaultBlockState();
        return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                ? state.setValue(BlockStateProperties.HORIZONTAL_FACING, direction) : state;
    }

    private void spawnDoc(WorldGenLevel level, BoundingBox box) {
        if (spawnedDoc) return;
        BlockPos pos = getWorldPos(DOC_X, 1, DOC_Z).immutable();
        if (!box.isInside(pos)) return;
        spawnedDoc = true;
        //? if >=26.3 {
        /*RipperdocNpc doc = ModEntities.RIPPERDOC.get().create(level.getLevel(), MobSpawnType.STRUCTURE);
        *///?} else {
        RipperdocNpc doc = ModEntities.RIPPERDOC.get().create(level.getLevel());
        //?}
        if (doc == null) return;
        doc.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        doc.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
        doc.settle(pos);
        level.addFreshEntityWithPassengers(doc);
    }
}
