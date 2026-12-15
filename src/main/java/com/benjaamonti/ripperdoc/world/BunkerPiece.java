package com.benjaamonti.ripperdoc.world;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.npc.RipperdocNpc;
import com.benjaamonti.ripperdoc.registry.ModBlocks;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import com.benjaamonti.ripperdoc.registry.ModStructures;
import com.benjaamonti.ripperdoc.surgery.SurgeryChamberBlock;
import com.mojang.serialization.DataResult;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.network.Filterable;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.RedstoneWallTorchBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The clinic as it is now: an old medical bunker under the ground. A hatch on the surface leads down
 * a ladder into an entry hall. The ripperdoc keeps a clean clinic behind an iron door off that hall;
 * the rest of the bunker is what's left of the place where a rushed implant programme went wrong:
 * the records office, an old operating room, a lab of failed specimens, sealed quarantine cells and
 * the ward where the patients turned, with a caved-in corridor at the far end.
 *
 * <p>Local coordinates: x runs 0 to 32 across, z runs 0 (the hatch side) to 28 (the far end), y 0 is
 * the floor, rooms are open from y 1 to 4 and y 5 is the ceiling. The shaft runs up from the hall to
 * the surface, whose height above the floor is {@link #surface()}. In these coordinates
 * {@link Direction#NORTH} points to +z (deeper in), {@link Direction#SOUTH} to -z, {@link Direction#EAST}
 * to +x and {@link Direction#WEST} to -x.
 */
public class BunkerPiece extends StructurePiece {
    public static final int WIDTH = 33;
    public static final int DEPTH = 29;
    /** How far below the lowest ground over the bunker its floor sits. */
    public static final int BELOW_GROUND = 14;
    /** The ceiling of every room. */
    public static final int CEILING = 5;
    /** Room for the mast above the hatch. */
    private static final int ABOVE_GROUND = 6;

    /** The hatch on the surface and the ladder under it. */
    public static final int HATCH_X = 16;
    public static final int HATCH_Z = 3;
    /** Where a cyberpsycho comes in: the middle of the entry hall. */
    public static final int ARRIVAL_X = 16;
    public static final int ARRIVAL_Z = 6;
    /** Where the ripperdoc stands, and the middle of where they stay. */
    public static final int DOC_X = 27;
    public static final int DOC_Z = 7;

    /** A room, by its outer walls. */
    public record Room(String name, int x0, int z0, int x1, int z1) {
        public int centerX() {
            return (x0 + x1) / 2;
        }

        public int centerZ() {
            return (z0 + z1) / 2;
        }
    }

    public static final Room HALL = new Room("hall", 11, 2, 21, 9);
    public static final Room CLINIC = new Room("clinic", 21, 2, 32, 13);
    public static final Room RECORDS = new Room("records", 0, 2, 11, 9);
    public static final Room CORRIDOR = new Room("corridor", 14, 9, 18, 28);
    public static final Room OPERATING = new Room("operating_room", 0, 9, 14, 19);
    public static final Room LAB = new Room("lab", 0, 19, 14, 28);
    public static final Room CELLS = new Room("quarantine", 18, 13, 32, 20);
    public static final Room WARD = new Room("ward", 18, 20, 32, 28);
    public static final List<Room> ROOMS = List.of(HALL, CLINIC, RECORDS, CORRIDOR, OPERATING, LAB, CELLS, WARD);

    /** The logs left on lecterns, one per room that has one. */
    public static final List<String> LOGS = List.of("records", "operating_room", "lab", "quarantine", "ward");

    public static final ResourceKey<LootTable> CLINIC_LOOT = ClinicPiece.LOOT;
    public static final ResourceKey<LootTable> RECORDS_LOOT = loot("bunker_records");
    public static final ResourceKey<LootTable> OPERATING_LOOT = loot("bunker_operating_room");
    public static final ResourceKey<LootTable> LAB_LOOT = loot("bunker_lab");
    public static final ResourceKey<LootTable> PATIENT_LOOT = loot("bunker_patients");

    private final int surface;
    private boolean spawnedDoc;

    /**
     * @param floorY  the world height of the floor
     * @param surface how far above the floor the ground is at the hatch (the first free block)
     */
    public BunkerPiece(Direction orientation, int x, int floorY, int z, int surface) {
        super(ModStructures.BUNKER_PIECE.get(), 0,
                makeBoundingBox(x, floorY, z, orientation, WIDTH, Math.max(surface, CEILING + 1) + ABOVE_GROUND, DEPTH));
        setOrientation(orientation);
        this.surface = surface;
    }

    public BunkerPiece(CompoundTag tag) {
        super(ModStructures.BUNKER_PIECE.get(), tag);
        surface = tag.getInt("Surface");
        spawnedDoc = tag.getBoolean("Doc");
    }

    private static ResourceKey<LootTable> loot(String name) {
        return ResourceKey.create(Registries.LOOT_TABLE, Ripperdoc.id("chests/" + name));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("Surface", surface);
        tag.putBoolean("Doc", spawnedDoc);
    }

    /** How far above the floor the ground is at the hatch. */
    public int surface() {
        return surface;
    }

    /** The world position of a spot given in this piece's own coordinates. */
    public BlockPos worldPos(int x, int y, int z) {
        return getWorldPos(x, y, z).immutable();
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        BlockState shell = Blocks.DEEPSLATE_TILES.defaultBlockState();
        // The whole level is cast in one block first, so caves and water stay outside.
        generateBox(level, box, 0, 0, 0, WIDTH - 1, CEILING, DEPTH - 1, shell, shell, false);

        BlockState lightGray = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
        BlockState gray = Blocks.GRAY_CONCRETE.defaultBlockState();
        BlockState white = Blocks.WHITE_CONCRETE.defaultBlockState();
        //? if >=26.3 {
        /*BlockState dirtyWhite = Blocks.DYED_TERRACOTTA.white().defaultBlockState();
        *///?} else {
        BlockState dirtyWhite = Blocks.WHITE_TERRACOTTA.defaultBlockState();
        //?}
        BlockState tiles = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        room(level, box, RECORDS, gray, Blocks.DARK_OAK_PLANKS.defaultBlockState(), shell);
        room(level, box, OPERATING, dirtyWhite, Blocks.POLISHED_DIORITE.defaultBlockState(), shell);
        room(level, box, LAB, white, Blocks.SMOOTH_STONE.defaultBlockState(), shell);
        room(level, box, CELLS, lightGray, tiles, shell);
        room(level, box, WARD, dirtyWhite, Blocks.POLISHED_DIORITE.defaultBlockState(), shell);
        room(level, box, CORRIDOR, lightGray, tiles, shell);
        room(level, box, HALL, lightGray, tiles, lightGray);
        room(level, box, CLINIC, white, Blocks.POLISHED_ANDESITE.defaultBlockState(), lightGray);
        decay(level, box);

        shaftAndHatch(level, box);
        hall(level, box);
        clinic(level, box, random);
        records(level, box, random);
        corridor(level, box);
        operatingRoom(level, box, random);
        lab(level, box, random);
        cells(level, box, random);
        ward(level, box, random);
        spawnDoc(level, box);
        com.benjaamonti.ripperdoc.world.BunkerGuard.spawn(level, box, random, worldPos(10, 1, 23));
    }

    /** Walls, floor and ceiling of a room, hollowed out. */
    private void room(WorldGenLevel level, BoundingBox box, Room room, BlockState wall, BlockState floor, BlockState ceiling) {
        generateBox(level, box, room.x0, 1, room.z0, room.x1, CEILING - 1, room.z1, wall, wall, false);
        generateBox(level, box, room.x0 + 1, 0, room.z0 + 1, room.x1 - 1, 0, room.z1 - 1, floor, floor, false);
        generateBox(level, box, room.x0 + 1, CEILING, room.z0 + 1, room.x1 - 1, CEILING, room.z1 - 1, ceiling, ceiling, false);
        generateAirBox(level, box, room.x0 + 1, 1, room.z0 + 1, room.x1 - 1, CEILING - 1, room.z1 - 1);
    }

    /** Stains and bare rock in the walls of every room but the clinic, the same wherever it's built. */
    private void decay(WorldGenLevel level, BoundingBox box) {
        for (Room room : ROOMS) {
            if (room == CLINIC) continue;
            for (int x = room.x0; x <= room.x1; x++) {
                for (int z = room.z0; z <= room.z1; z++) {
                    if (x != room.x0 && x != room.x1 && z != room.z0 && z != room.z1) continue;
                    if (inside(CLINIC, x, z)) continue;
                    for (int y = 1; y < CEILING; y++) {
                        BlockPos at = getWorldPos(x, y, z);
                        int roll = Math.floorMod((int) Mth.getSeed(at.getX(), at.getY(), at.getZ()), 100);
                        if (roll < 6) placeBlock(level, Blocks.COBBLED_DEEPSLATE.defaultBlockState(), x, y, z, box);
                        else if (roll < 14) placeBlock(level, Blocks.GRAY_CONCRETE.defaultBlockState(), x, y, z, box);
                    }
                }
            }
        }
    }

    private static boolean inside(Room room, int x, int z) {
        return x >= room.x0 && x <= room.x1 && z >= room.z0 && z <= room.z1;
    }

    private void shaftAndHatch(WorldGenLevel level, BoundingBox box) {
        int top = surface - 1; // the ground the hatch sits in
        BlockState wall = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        if (top - 1 >= CEILING) {
            generateBox(level, box, HATCH_X - 1, CEILING, HATCH_Z - 1, HATCH_X + 1, top - 1, HATCH_Z + 1, wall, wall, false);
        }
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH);
        for (int y = 1; y < top; y++) placeBlock(level, ladder, HATCH_X, y, HATCH_Z, box);

        // A small concrete pad on the surface, cleared and propped up, with hazard stripes round the hatch.
        generateAirBox(level, box, 13, top + 1, 0, 19, top + 4, 6);
        BlockState pad = Blocks.POLISHED_ANDESITE.defaultBlockState();
        for (int x = 13; x <= 19; x++) {
            for (int z = 0; z <= 6; z++) {
                boolean stripe = Math.abs(x - HATCH_X) <= 1 && Math.abs(z - HATCH_Z) <= 1;
                BlockState block = stripe ? ((x + z) % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE).defaultBlockState() : pad;
                placeBlock(level, block, x, top, z, box);
                if (!stripe) fillColumnDown(level, Blocks.COBBLED_DEEPSLATE.defaultBlockState(), x, top - 1, z, box);
            }
        }
        //? if >=26.3 {
        /*placeBlock(level, Blocks.COPPER_TRAPDOOR.waxed().weathered().defaultBlockState()
        *///?} else {
        placeBlock(level, Blocks.WAXED_WEATHERED_COPPER_TRAPDOOR.defaultBlockState()
        //?}
                .setValue(TrapDoorBlock.HALF, Half.BOTTOM)
                .setValue(TrapDoorBlock.FACING, Direction.SOUTH), HATCH_X, top, HATCH_Z, box);

        // A mast with a light so the hatch can be found at night, two air vents and a sign.
        placeBlock(level, Blocks.IRON_BARS.defaultBlockState(), 18, top + 1, 5, box);
        placeBlock(level, Blocks.IRON_BARS.defaultBlockState(), 18, top + 2, 5, box);
        placeBlock(level, Blocks.SEA_LANTERN.defaultBlockState(), 18, top + 3, 5, box);
        placeBlock(level, Blocks.LIGHTNING_ROD.defaultBlockState().setValue(LightningRodBlock.FACING, Direction.UP), 18, top + 4, 5, box);
        for (int z : new int[] {1, 5}) {
            //? if >=26.3 {
            /*placeBlock(level, Blocks.COPPER_GRATE.waxed().weathered().defaultBlockState(), 14, top + 1, z, box);
            *///?} else {
            placeBlock(level, Blocks.WAXED_WEATHERED_COPPER_GRATE.defaultBlockState(), 14, top + 1, z, box);
            //?}
            //? if >=26.3 {
            /*placeBlock(level, Blocks.CUT_COPPER_SLAB.waxed().weathered().defaultBlockState(), 14, top + 2, z, box);
            *///?} else {
            placeBlock(level, Blocks.WAXED_WEATHERED_CUT_COPPER_SLAB.defaultBlockState(), 14, top + 2, z, box);
            //?}
        }
        placeBlock(level, Blocks.SPRUCE_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, 0), HATCH_X, top + 1, 0, box);
        sign(level, box, HATCH_X, top + 1, 0, "surface");
    }

    private void hall(WorldGenLevel level, BoundingBox box) {
        // Hazard stripes under the ladder.
        for (int x = 15; x <= 17; x++) {
            for (int z = 3; z <= 4; z++) {
                placeBlock(level, ((x + z) % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE).defaultBlockState(), x, 0, z, box);
            }
        }
        placeBlock(level, hangingLantern(), 13, 4, 4, box);
        placeBlock(level, hangingLantern(), 19, 4, 7, box);
        // Benches and lockers.
        BlockState bench = Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
        placeBlock(level, bench, 12, 1, 3, box);
        placeBlock(level, bench, 13, 1, 3, box);
        for (int x = 18; x <= 20; x++) {
            placeBlock(level, barrel(Direction.SOUTH), x, 1, 8, box);
            placeBlock(level, barrel(Direction.SOUTH), x, 2, 8, box);
        }
        // Doors: the clinic's iron door with a button on each side, an open way to the corridor and
        // a doorway into the records office.
        ironDoor(level, box, 21, 5, Direction.EAST, false);
        BlockState button = Blocks.POLISHED_BLACKSTONE_BUTTON.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.WALL);
        placeBlock(level, button.setValue(ButtonBlock.FACING, Direction.WEST), 20, 2, 4, box);
        placeBlock(level, button.setValue(ButtonBlock.FACING, Direction.EAST), 22, 2, 6, box);
        placeBlock(level, Blocks.CYAN_STAINED_GLASS.defaultBlockState(), 21, 2, 7, box);
        wallSign(level, box, 20, 3, 5, Direction.WEST, "clinic");
        generateAirBox(level, box, 15, 1, 9, 17, 3, 9);
        generateAirBox(level, box, 11, 1, 6, 11, 2, 6);
        placeBlock(level, Blocks.COBWEB.defaultBlockState(), 11, 2, 6, box);
        wallSign(level, box, 12, 2, 8, Direction.EAST, "notice");
    }

    private void clinic(WorldGenLevel level, BoundingBox box, RandomSource random) {
        // A cyan band under the ceiling and lights in it.
        generateBox(level, box, 21, 4, 2, 32, 4, 2, cyan(), cyan(), false);
        generateBox(level, box, 21, 4, 13, 32, 4, 13, cyan(), cyan(), false);
        generateBox(level, box, 32, 4, 2, 32, 4, 13, cyan(), cyan(), false);
        BlockState light = Blocks.SEA_LANTERN.defaultBlockState();
        for (int x : new int[] {24, 29}) {
            for (int z : new int[] {5, 10}) placeBlock(level, light, x, CEILING, z, box);
        }

        // The surgery machine in the back corner: it points deeper in (+z here) and its parts run
        // across to the left (-x here).
        SurgeryChamberBlock chamber = ModBlocks.SURGERY_CHAMBER.get();
        for (int px = 0; px < 3; px++) {
            for (int py = 0; py < 3; py++) {
                for (int pz = 0; pz < 3; pz++) {
                    BlockState part = chamber.part(Direction.NORTH, px, py, pz);
                    placeBlock(level, part, 24 - px, 1 + py, 10 + pz, box);
                    // Only the core part keeps a block entity; worldgen marks every part for one.
                    BlockPos at = getWorldPos(24 - px, 1 + py, 10 + pz);
                    if (!SurgeryChamberBlock.isCore(part) && box.isInside(at)) level.getChunk(at).removeBlockEntity(at);
                }
            }
        }

        // The bench along the back wall, the parts chest, a sink and a recovery bed.
        placeBlock(level, facing(ModBlocks.ENGINEERING_TABLE.get(), Direction.SOUTH), 28, 1, 12, box);
        placeBlock(level, facing(ModBlocks.COMPONENT_BOX.get(), Direction.SOUTH), 29, 1, 12, box);
        chest(level, box, random, 30, 12, Direction.SOUTH, CLINIC_LOOT);
        placeBlock(level, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3), 26, 1, 12, box);
        placeBlock(level, Blocks.POTTED_FERN.defaultBlockState(), 31, 1, 10, box);
        bed(level, box, Blocks.WHITE_BED, 31, 3, Direction.SOUTH);
        placeBlock(level, Blocks.POTTED_BAMBOO.defaultBlockState(), 22, 1, 3, box);
    }

    private void records(WorldGenLevel level, BoundingBox box, RandomSource random) {
        for (int z = 3; z <= 8; z++) {
            for (int y = 1; y <= 3; y++) {
                boolean emptied = (z + y) % 3 == 0;
                placeBlock(level, (emptied ? Blocks.CHISELED_BOOKSHELF : Blocks.BOOKSHELF).defaultBlockState()
                        .trySetValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST), 1, y, z, box);
            }
        }
        // Two desks with chairs, a candle left burning on one.
        BlockState desk = Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        BlockState chair = Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
        for (int x : new int[] {4, 7}) {
            placeBlock(level, desk, x, 1, 4, box);
            placeBlock(level, desk, x + 1, 1, 4, box);
            placeBlock(level, chair, x, 1, 5, box);
        }
        placeBlock(level, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 2).setValue(CandleBlock.LIT, true), 5, 2, 4, box);
        placeBlock(level, Blocks.DECORATED_POT.defaultBlockState(), 8, 2, 4, box);
        placeBlock(level, barrel(Direction.UP), 10, 1, 3, box);
        placeBlock(level, barrel(Direction.UP), 10, 2, 3, box);
        placeBlock(level, barrel(Direction.UP), 9, 1, 3, box);
        chest(level, box, random, 10, 8, Direction.WEST, RECORDS_LOOT);
        lectern(level, box, 6, 7, Direction.SOUTH, "records");
        placeBlock(level, hangingLantern(), 6, 4, 6, box);
        placeBlock(level, Blocks.COBWEB.defaultBlockState(), 2, 4, 3, box);
        placeBlock(level, Blocks.COBWEB.defaultBlockState(), 10, 4, 8, box);
    }

    private void corridor(WorldGenLevel level, BoundingBox box) {
        placeBlock(level, hangingLantern(), 16, 4, 12, box);
        placeBlock(level, hangingLantern(), 16, 4, 19, box);
        // A dead lamp: just its chain.
        //? if >=26.3 {
        /*placeBlock(level, Blocks.IRON_CHAIN.defaultBlockState(), 16, 4, 23, box);
        *///?} else {
        placeBlock(level, Blocks.CHAIN.defaultBlockState(), 16, 4, 23, box);
        //?}
        // Red emergency lights.
        placeBlock(level, redTorch(Direction.EAST), 15, 3, 17, box);
        placeBlock(level, redTorch(Direction.WEST), 17, 3, 21, box);
        wallSign(level, box, 15, 3, 10, Direction.EAST, "west_wing");
        wallSign(level, box, 17, 3, 10, Direction.WEST, "east_wing");
        // Something was dragged towards the ward.
        BlockState smear = Blocks.REDSTONE_WIRE.defaultBlockState();
        placeBlock(level, smear, 16, 1, 20, box);
        placeBlock(level, smear, 16, 1, 21, box);
        placeBlock(level, smear, 17, 1, 22, box);
        // The far end was brought down on purpose.
        BlockState rubble = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        BlockState gravel = Blocks.GRAVEL.defaultBlockState();
        generateBox(level, box, 15, 1, 27, 17, 4, 27, rubble, rubble, false);
        generateBox(level, box, 15, 1, 26, 17, 3, 26, gravel, gravel, false);
        generateBox(level, box, 15, 1, 25, 17, 1, 25, rubble, rubble, false);
        placeBlock(level, gravel, 16, 2, 25, box);
        placeBlock(level, Blocks.TNT.defaultBlockState(), 17, 2, 26, box);

        // Doorways off the corridor.
        ironDoor(level, box, 14, 14, Direction.WEST, true);
        generateAirBox(level, box, 14, 1, 23, 14, 2, 23);
        generateAirBox(level, box, 18, 1, 15, 18, 2, 15);
        generateAirBox(level, box, 18, 1, 24, 18, 2, 24);
        placeBlock(level, Blocks.COBWEB.defaultBlockState(), 18, 2, 24, box);
    }

    private void operatingRoom(WorldGenLevel level, BoundingBox box, RandomSource random) {
        // The table, with a stained sheet, and the dead surgical arms over it.
        BlockState table = Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        for (int x = 6; x <= 8; x++) placeBlock(level, table, x, 1, 14, box);
        placeBlock(level, Blocks.WHITE_CARPET.defaultBlockState(), 6, 2, 14, box);
        placeBlock(level, Blocks.WHITE_CARPET.defaultBlockState(), 7, 2, 14, box);
        placeBlock(level, Blocks.RED_CARPET.defaultBlockState(), 8, 2, 14, box);
        BlockState arm = Blocks.LIGHTNING_ROD.defaultBlockState().setValue(LightningRodBlock.FACING, Direction.DOWN);
        placeBlock(level, arm, 6, 4, 14, box);
        placeBlock(level, arm, 8, 4, 14, box);
        //? if >=26.3 {
        /*placeBlock(level, Blocks.IRON_CHAIN.defaultBlockState(), 7, 4, 14, box);
        *///?} else {
        placeBlock(level, Blocks.CHAIN.defaultBlockState(), 7, 4, 14, box);
        //?}
        // Instrument cabinets, a cart and a tray.
        for (int z = 11; z <= 13; z++) {
            placeBlock(level, barrel(Direction.EAST), 1, 1, z, box);
            placeBlock(level, barrel(Direction.EAST), 1, 2, z, box);
        }
        placeBlock(level, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP), 4, 1, 14, box);
        placeBlock(level, Blocks.BREWING_STAND.defaultBlockState(), 4, 2, 14, box);
        placeBlock(level, Blocks.ANVIL.defaultBlockState(), 10, 1, 16, box);
        // What's left of the last patient.
        placeBlock(level, Blocks.SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, 5), 5, 1, 16, box);
        placeBlock(level, Blocks.BONE_BLOCK.defaultBlockState(), 12, 1, 11, box);
        BlockState smear = Blocks.REDSTONE_WIRE.defaultBlockState();
        placeBlock(level, smear, 7, 1, 13, box);
        placeBlock(level, smear, 7, 1, 15, box);
        placeBlock(level, smear, 8, 1, 16, box);
        placeBlock(level, redTorch(Direction.NORTH), 7, 3, 10, box);
        placeBlock(level, Blocks.COBWEB.defaultBlockState(), 1, 4, 18, box);
        placeBlock(level, Blocks.COBWEB.defaultBlockState(), 13, 4, 10, box);
        chest(level, box, random, 12, 17, Direction.WEST, OPERATING_LOOT);
        lectern(level, box, 2, 17, Direction.EAST, "operating_room");
    }

    private void lab(WorldGenLevel level, BoundingBox box, RandomSource random) {
        // Three specimen tanks along the far wall. The middle one burst.
        BlockState glass = Blocks.GLASS.defaultBlockState();
        BlockState iron = Blocks.IRON_BLOCK.defaultBlockState();
        BlockState water = Blocks.WATER.defaultBlockState();
        int[] tanks = {3, 7, 11};
        for (int tank = 0; tank < tanks.length; tank++) {
            int x = tanks[tank];
            boolean burst = tank == 1;
            placeBlock(level, iron, x, 1, 26, box);
            placeBlock(level, iron, x, 4, 26, box);
            for (int y = 2; y <= 3; y++) {
                placeBlock(level, glass, x - 1, y, 26, box);
                placeBlock(level, glass, x + 1, y, 26, box);
                placeBlock(level, glass, x, y, 27, box); // the back, so the water stays in
                placeBlock(level, burst ? Blocks.AIR.defaultBlockState() : glass, x, y, 25, box);
                placeBlock(level, burst ? Blocks.AIR.defaultBlockState() : water, x, y, 26, box);
            }
        }
        placeBlock(level, Blocks.DEAD_BRAIN_CORAL_BLOCK.defaultBlockState(), 3, 2, 26, box);
        placeBlock(level, Blocks.BONE_BLOCK.defaultBlockState(), 11, 2, 26, box);
        //? if >=26.3 {
        /*placeBlock(level, Blocks.IRON_CHAIN.defaultBlockState(), 7, 3, 26, box);
        *///?} else {
        placeBlock(level, Blocks.CHAIN.defaultBlockState(), 7, 3, 26, box);
        //?}
        placeBlock(level, Blocks.ZOMBIE_HEAD.defaultBlockState().setValue(SkullBlock.ROTATION, 9), 7, 1, 24, box);
        placeBlock(level, Blocks.GLASS_PANE.defaultBlockState(), 6, 1, 23, box);
        placeBlock(level, Blocks.REDSTONE_WIRE.defaultBlockState(), 8, 1, 23, box);

        // The bench: brewing stands on a counter, a sink, a centrifuge.
        BlockState counter = Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        for (int x = 1; x <= 5; x++) placeBlock(level, counter, x, 1, 20, box);
        placeBlock(level, Blocks.BREWING_STAND.defaultBlockState(), 2, 2, 20, box);
        placeBlock(level, Blocks.BREWING_STAND.defaultBlockState(), 4, 2, 20, box);
        placeBlock(level, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 2), 6, 1, 20, box);
        placeBlock(level, Blocks.GRINDSTONE.defaultBlockState(), 9, 1, 20, box);
        placeBlock(level, Blocks.END_ROD.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN), 7, 4, 22, box);
        placeBlock(level, Blocks.COBWEB.defaultBlockState(), 13, 4, 27, box);
        chest(level, box, random, 1, 23, Direction.EAST, LAB_LOOT);
        lectern(level, box, 12, 21, Direction.WEST, "lab");
    }

    private void cells(WorldGenLevel level, BoundingBox box, RandomSource random) {
        // A walkway along the front and three cells behind bars, split by walls.
        BlockState wall = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
        for (int x : new int[] {22, 26, 30, 31}) generateBox(level, box, x, 1, 16, x, CEILING - 1, 19, wall, wall, false);
        BlockState bars = Blocks.IRON_BARS.defaultBlockState();
        generateBox(level, box, 19, 1, 16, 29, 3, 16, bars, bars, false);
        generateBox(level, box, 19, 4, 16, 29, 4, 16, wall, wall, false);
        for (int x : new int[] {22, 26}) generateBox(level, box, x, 1, 16, x, 4, 16, wall, wall, false);
        for (int x = 19; x <= 29; x++) {
            placeBlock(level, ((x % 2 == 0) ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE).defaultBlockState(), x, 0, 15, box);
        }
        // Cell one was broken out of: door gone, bars torn.
        generateAirBox(level, box, 20, 1, 16, 21, 2, 16);
        placeBlock(level, Blocks.BONE_BLOCK.defaultBlockState(), 19, 1, 19, box);
        placeBlock(level, Blocks.SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, 2), 21, 1, 18, box);
        placeBlock(level, Blocks.REDSTONE_WIRE.defaultBlockState(), 20, 1, 17, box);
        placeBlock(level, Blocks.REDSTONE_WIRE.defaultBlockState(), 21, 1, 15, box);
        // Cell two is still shut, and something is still in there.
        ironDoor(level, box, 24, 16, Direction.SOUTH, false);
        spawner(level, box, random, 24, 18);
        // Cell three is shut too, with whatever its patient had on them.
        ironDoor(level, box, 28, 16, Direction.SOUTH, false);
        chest(level, box, random, 28, 19, Direction.SOUTH, PATIENT_LOOT);
        placeBlock(level, Blocks.COBWEB.defaultBlockState(), 27, 4, 19, box);

        placeBlock(level, redTorch(Direction.NORTH), 21, 3, 14, box);
        placeBlock(level, redTorch(Direction.NORTH), 28, 3, 14, box);
        lectern(level, box, 31, 14, Direction.WEST, "quarantine");
        wallSign(level, box, 26, 3, 15, Direction.SOUTH, "quarantine");
    }

    private void ward(WorldGenLevel level, BoundingBox box, RandomSource random) {
        // Two rows of beds, some of them gone.
        for (int x : new int[] {20, 23, 29}) bed(level, box, Blocks.WHITE_BED, x, 27, Direction.NORTH);
        for (int x : new int[] {20, 26, 29}) bed(level, box, Blocks.WHITE_BED, x, 21, Direction.SOUTH);
        placeBlock(level, Blocks.BONE_BLOCK.defaultBlockState(), 26, 1, 27, box);
        placeBlock(level, Blocks.SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, 12), 26, 1, 26, box);
        placeBlock(level, Blocks.WHITE_CARPET.defaultBlockState(), 23, 1, 22, box);
        placeBlock(level, Blocks.RED_CARPET.defaultBlockState(), 23, 1, 21, box);
        // Curtains between the beds.
        BlockState curtain = Blocks.WHITE_STAINED_GLASS_PANE.defaultBlockState();
        for (int x : new int[] {21, 27}) {
            placeBlock(level, curtain, x + 1, 1, 27, box);
            placeBlock(level, curtain, x + 1, 2, 27, box);
        }
        spawner(level, box, random, 25, 24);
        BlockState smear = Blocks.REDSTONE_WIRE.defaultBlockState();
        placeBlock(level, smear, 19, 1, 24, box);
        placeBlock(level, smear, 22, 1, 25, box);
        placeBlock(level, smear, 27, 1, 23, box);
        placeBlock(level, Blocks.COBWEB.defaultBlockState(), 31, 4, 27, box);
        placeBlock(level, Blocks.COBWEB.defaultBlockState(), 19, 4, 21, box);
        chest(level, box, random, 31, 22, Direction.WEST, PATIENT_LOOT);
        lectern(level, box, 31, 25, Direction.WEST, "ward");
        wallSign(level, box, 19, 3, 23, Direction.EAST, "ward");
    }

    private void spawnDoc(WorldGenLevel level, BoundingBox box) {
        if (spawnedDoc) return;
        BlockPos pos = worldPos(DOC_X, 1, DOC_Z);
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
        doc.setPsychoArrival(worldPos(ARRIVAL_X, 1, ARRIVAL_Z));
        level.addFreshEntityWithPassengers(doc);
    }

    // Small pieces.

    private static BlockState cyan() {
        return Blocks.CYAN_CONCRETE.defaultBlockState();
    }

    private static BlockState hangingLantern() {
        return Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    private static BlockState redTorch(Direction facing) {
        return Blocks.REDSTONE_WALL_TORCH.defaultBlockState().setValue(RedstoneWallTorchBlock.FACING, facing);
    }

    private static BlockState barrel(Direction facing) {
        return Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, facing);
    }

    private static BlockState facing(Block block, Direction direction) {
        return block.defaultBlockState().trySetValue(BlockStateProperties.HORIZONTAL_FACING, direction);
    }

    /** An iron door in a wall. {@code facing} is the side it opens towards. */
    private void ironDoor(WorldGenLevel level, BoundingBox box, int x, int z, Direction facing, boolean open) {
        BlockState door = Blocks.IRON_DOOR.defaultBlockState()
                .setValue(DoorBlock.FACING, facing)
                .setValue(DoorBlock.HINGE, DoorHingeSide.LEFT)
                .setValue(DoorBlock.OPEN, open);
        placeBlock(level, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), x, 1, z, box);
        placeBlock(level, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), x, 2, z, box);
    }

    /** A bed whose head is at (x, z), pointing {@code head}. */
    private void bed(WorldGenLevel level, BoundingBox box, Block bed, int x, int z, Direction head) {
        BlockState state = bed.defaultBlockState().setValue(BedBlock.FACING, head);
        placeBlock(level, state.setValue(BedBlock.PART, BedPart.HEAD), x, 1, z, box);
        // Here north is +z, the other way from the world's step.
        placeBlock(level, state.setValue(BedBlock.PART, BedPart.FOOT), x - head.getStepX(), 1, z + head.getStepZ(), box);
    }

    private void chest(WorldGenLevel level, BoundingBox box, RandomSource random, int x, int z, Direction facing,
            ResourceKey<LootTable> loot) {
        placeBlock(level, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing), x, 1, z, box);
        BlockPos at = getWorldPos(x, 1, z);
        if (box.isInside(at) && level.getBlockEntity(at) instanceof ChestBlockEntity chest) {
            chest.setLootTable(loot, random.nextLong());
        }
    }

    private void spawner(WorldGenLevel level, BoundingBox box, RandomSource random, int x, int z) {
        placeBlock(level, Blocks.SPAWNER.defaultBlockState(), x, 1, z, box);
        BlockPos at = getWorldPos(x, 1, z);
        if (box.isInside(at) && level.getBlockEntity(at) instanceof SpawnerBlockEntity spawner) {
            spawner.setEntityId(ModEntities.CYBERZOMBIE.get(), random);
        }
    }

    /** A lectern holding one of the logs; {@code facing} is the side the reader stands on. */
    private void lectern(WorldGenLevel level, BoundingBox box, int x, int z, Direction facing, String log) {
        placeBlock(level, Blocks.LECTERN.defaultBlockState()
                .setValue(LecternBlock.FACING, facing)
                .setValue(LecternBlock.HAS_BOOK, true), x, 1, z, box);
        BlockPos at = getWorldPos(x, 1, z);
        if (box.isInside(at) && level.getBlockEntity(at) instanceof LecternBlockEntity lectern) {
            lectern.setBook(log(log));
        }
    }

    /** Who wrote each log. Names stay the same in every language. */
    public static String author(String log) {
        return switch (log) {
            case "records" -> "Dr. Abel Okafor";
            case "operating_room" -> "Dr. Mara Reyes";
            case "lab" -> "L. Hart, lab tech";
            case "quarantine" -> "Sublevel 3 security";
            default -> "Nurse Dana Kim";
        };
    }

    /** How many pages each log has; their text is in the language files. */
    public static int pages(String log) {
        return switch (log) {
            case "records" -> 4;
            case "lab", "ward" -> 3;
            default -> 2;
        };
    }

    /** One of the logs found in the bunker, as a written book whose pages follow the reader's language. */
    public static ItemStack log(String log) {
        String key = "ripperdoc.bunker.log." + log;
        List<Filterable<Component>> pages = new ArrayList<>();
        for (int i = 1; i <= pages(log); i++) pages.add(Filterable.passThrough(Component.translatable(key + ".page" + i)));
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
                Filterable.passThrough(log), author(log), 0, pages, true));
        book.set(DataComponents.CUSTOM_NAME, Component.translatable(key + ".title"));
        return book;
    }

    private void wallSign(WorldGenLevel level, BoundingBox box, int x, int y, int z, Direction facing, String sign) {
        placeBlock(level, Blocks.SPRUCE_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, facing), x, y, z, box);
        sign(level, box, x, y, z, sign);
    }

    /** Writes a sign's four lines, which follow the reader's language. */
    private void sign(WorldGenLevel level, BoundingBox box, int x, int y, int z, String sign) {
        BlockPos at = getWorldPos(x, y, z);
        if (!box.isInside(at) || !(level.getBlockEntity(at) instanceof SignBlockEntity entity)) return;
        //? if >=26.3 {
        /*SignText.Mutable lines = SignText.EMPTY.asMutable();
        for (int line = 0; line < 4; line++) {
            lines.setLine(line, Component.translatable("ripperdoc.bunker.sign." + sign + "." + (line + 1)));
        }
        SignText text = lines.setTextGlowing(true).asImmutable();
        // The sign has no level yet while the world is being built, so its text is loaded, not set.
        DataResult<Tag> encoded = SignText.CODEC.encodeStart(
                level.registryAccess().createSerializationContext(NbtOps.INSTANCE), text);
        CompoundTag tag = new CompoundTag();
        encoded.result().ifPresent(front -> tag.put("front_text", front));
        tag.putBoolean("is_waxed", true);
        entity.loadCustomOnly(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), tag));
        *///?} else {
        SignText text = new SignText();
        for (int line = 0; line < 4; line++) {
            text = text.setMessage(line, Component.translatable("ripperdoc.bunker.sign." + sign + "." + (line + 1)));
        }
        text = text.setHasGlowingText(true);
        // The sign has no level yet while the world is being built, so its text is loaded, not set.
        DataResult<Tag> encoded = SignText.DIRECT_CODEC.encodeStart(
                level.registryAccess().createSerializationContext(NbtOps.INSTANCE), text);
        CompoundTag tag = new CompoundTag();
        encoded.result().ifPresent(front -> tag.put("front_text", front));
        tag.putBoolean("is_waxed", true);
        entity.loadCustomOnly(tag, level.registryAccess());
        //?}
    }
}
