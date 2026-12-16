package com.benjaamonti.ripperdoc.world;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.npc.RipperdocNpc;
import com.benjaamonti.ripperdoc.registry.ModBlocks;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import com.benjaamonti.ripperdoc.registry.ModStructures;
import com.benjaamonti.ripperdoc.surgery.SurgeryChamberBlock;
import com.mojang.serialization.DataResult;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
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
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.RedstoneWallTorchBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.VineBlock;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;


/**
 * The clinic as it is now: an old medical bunker deep under a village. A hole torn in the floor of an
 * abandoned house at the edge of the village opens on a long stairway down to an empty blast door frame, an airlock and a great grey corridor with the
 * rooms off both sides. The ripperdoc keeps a clean clinic behind an iron door; the rest of the
 * bunker is what's left of the place where a rushed implant programme went wrong: the records office,
 * an old operating room, a lab of failed specimens, sealed quarantine cells, the ward where the
 * patients turned, the staff barracks, a storeroom and the generator room. The far end of the
 * corridor is a great door where the north tunnel was brought down. Something dug the tunnel out
 * again: the door is torn open over the rubble and a {@link NestPiece} lies behind it. Only bunkers
 * saved before the nest was added keep the door sealed.
 *
 * <p>Local coordinates: x runs 0 to {@code WIDTH - 1} across, z runs from 0 (the mouth side) to
 * {@code DEPTH - 1}. The stairway takes the first {@link #TUNNEL} rows; the bunker proper starts at
 * z = {@link #TUNNEL}, and its rooms are laid out in coordinates counted from there ("inside"
 * coordinates). y 0 is the floor; rooms are open from y 1 to 4 under a ceiling at y 5 and the great
 * corridor from y 1 to 6 under a ceiling at y 7. The ground at the top of the stairs is
 * {@link #surface()} above the floor. In these coordinates {@link Direction#NORTH} points to +z
 * (deeper in), {@link Direction#SOUTH} to -z, {@link Direction#EAST} to +x and {@link Direction#WEST} to -x.
 */
public class BunkerPiece extends StructurePiece {
    public static final int WIDTH = 41;
    /** Rows kept for the stairway down, in front of the bunker proper. */
    public static final int TUNNEL = 44;
    /** Rows of the bunker proper. */
    public static final int INSIDE = 57;
    public static final int DEPTH = TUNNEL + INSIDE;
    /** How far below the lowest ground over the bunker its floor sits. */
    public static final int BELOW_GROUND = 14;
    /** The deepest the stairway can reach. */
    public static final int MAX_SURFACE = 31;
    /** The ceiling of every room. */
    public static final int CEILING = 5;
    /** The ceiling of the great corridor. */
    public static final int HIGH_CEILING = 7;
    /** The top of the rock cast round the bunker. */
    private static final int SHELL_TOP = 8;
    /** Room above the ground at the mouth. */
    private static final int ABOVE_GROUND = 20;
    /** Flat ground kept in front of the top step. */
    private static final int PORCH = 4;
    /** The stairway runs down the middle. */
    public static final int AXIS = 20;

    /** Where a cyberpsycho comes in: the middle of the airlock. */
    public static final int ARRIVAL_X = AXIS;
    public static final int ARRIVAL_Z = TUNNEL + 4;
    /** Where the ripperdoc stands, and the middle of where they stay. */
    public static final int DOC_X = 31;
    public static final int DOC_Z = TUNNEL + 14;

    /** A room, by its outer walls. */
    public record Room(String name, int x0, int z0, int x1, int z1) {
        public int centerX() {
            return (x0 + x1) / 2;
        }

        public int centerZ() {
            return (z0 + z1) / 2;
        }
    }

    /** A room laid out in its own coordinates and moved into place by (dx, dz) inside the bunker. */
    public record Placed(Room room, int dx, int dz) {
        public int x0() {
            return room.x0 + dx;
        }

        public int z0() {
            return room.z0 + dz;
        }

        public int x1() {
            return room.x1 + dx;
        }

        public int z1() {
            return room.z1 + dz;
        }
    }

    // Rooms in their own coordinates, as the clinic used to be laid out.
    static final Room CLINIC_ROOM = new Room("clinic", 21, 2, 32, 13);
    static final Room RECORDS_ROOM = new Room("records", 0, 2, 11, 9);
    static final Room OPERATING_ROOM = new Room("operating_room", 0, 9, 14, 19);
    static final Room LAB_ROOM = new Room("lab", 0, 19, 14, 28);
    static final Room CELLS_ROOM = new Room("quarantine", 18, 13, 32, 22);
    static final Room WARD_ROOM = new Room("ward", 18, 20, 32, 28);

    // Where they sit inside the bunker.
    public static final Placed CLINIC = new Placed(CLINIC_ROOM, 4, 7);
    public static final Placed RECORDS = new Placed(RECORDS_ROOM, 4, 6);
    public static final Placed OPERATING = new Placed(OPERATING_ROOM, 1, 6);
    public static final Placed LAB = new Placed(LAB_ROOM, 1, 6);
    public static final Placed CELLS = new Placed(CELLS_ROOM, 7, 9);
    public static final Placed WARD = new Placed(WARD_ROOM, 7, 12);
    public static final Placed AIRLOCK = new Placed(new Room("airlock", 15, 0, 25, 8), 0, 0);
    public static final Placed CORRIDOR = new Placed(new Room("corridor", 15, 8, 25, 52), 0, 0);
    public static final Placed BARRACKS = new Placed(new Room("barracks", 1, 34, 15, 46), 0, 0);
    public static final Placed STORE = new Placed(new Room("store", 1, 46, 15, 52), 0, 0);
    public static final Placed GENERATORS = new Placed(new Room("generators", 25, 40, 39, 52), 0, 0);
    public static final List<Placed> ROOMS = List.of(AIRLOCK, CORRIDOR, CLINIC, RECORDS, OPERATING, LAB, CELLS, WARD,
            BARRACKS, STORE, GENERATORS);

    /** The logs left on lecterns, one per room that has one. */
    public static final List<String> LOGS = List.of("records", "operating_room", "lab", "quarantine", "ward");

    public static final ResourceKey<LootTable> CLINIC_LOOT = ClinicPiece.LOOT;
    public static final ResourceKey<LootTable> RECORDS_LOOT = loot("bunker_records");
    public static final ResourceKey<LootTable> OPERATING_LOOT = loot("bunker_operating_room");
    public static final ResourceKey<LootTable> LAB_LOOT = loot("bunker_lab");
    public static final ResourceKey<LootTable> PATIENT_LOOT = loot("bunker_patients");

    /** The shift added to every spot this thread lays out; rooms are drawn in their own coordinates. */
    private static final ThreadLocal<int[]> SHIFT = ThreadLocal.withInitial(() -> new int[2]);

    private final int surface;
    private final BunkerStyle style;
    private final boolean nest;
    private boolean spawnedDoc;

    /**
     * @param floorY  the world height of the floor
     * @param surface how far above the floor the ground is at the top of the stairs (the first free block)
     */
    public BunkerPiece(Direction orientation, int x, int floorY, int z, int surface) {
        this(orientation, x, floorY, z, surface, BunkerStyle.PLAINS);
    }

    /** @param style how the abandoned house over the stairs is built, after the village beside it */
    public BunkerPiece(Direction orientation, int x, int floorY, int z, int surface, BunkerStyle style) {
        this(orientation, x, floorY, z, surface, style, false);
    }

    /** @param nest whether the north tunnel behind the far door was dug out again, to the {@link NestPiece} */
    public BunkerPiece(Direction orientation, int x, int floorY, int z, int surface, BunkerStyle style, boolean nest) {
        super(ModStructures.BUNKER_PIECE.get(), 0,
                makeBoundingBox(x, floorY, z, orientation, WIDTH, Math.max(surface, SHELL_TOP + 1) + ABOVE_GROUND, DEPTH));
        setOrientation(orientation);
        this.surface = surface;
        this.style = style;
        this.nest = nest;
    }

    public BunkerPiece(CompoundTag tag) {
        super(ModStructures.BUNKER_PIECE.get(), tag);
        surface = tag.getInt("Surface");
        style = BunkerStyle.byId(tag.getInt("Style"));
        spawnedDoc = tag.getBoolean("Doc");
        nest = tag.getBoolean("Nest");
    }

    private static ResourceKey<LootTable> loot(String name) {
        return ResourceKey.create(Registries.LOOT_TABLE, Ripperdoc.id("chests/" + name));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("Surface", surface);
        tag.putInt("Style", style.ordinal());
        tag.putBoolean("Doc", spawnedDoc);
        tag.putBoolean("Nest", nest);
    }

    /** How far above the floor the ground is at the top of the stairs. */
    public int surface() {
        return surface;
    }

    /** Whether the north tunnel behind the far door leads somewhere: the {@link NestPiece}. */
    public boolean nest() {
        return nest;
    }

    /** How the abandoned house over the stairs is built. */
    public BunkerStyle style() {
        return style;
    }

    /** Panes, bars and walls join up with the blocks beside them once the chunk is done. */
    @Override
    protected void placeBlock(WorldGenLevel level, BlockState state, int x, int y, int z, BoundingBox box) {
        super.placeBlock(level, state, x, y, z, box);
        Connecting.mark(level, state, getWorldPos(x, y, z), box);
    }

    /** The world position of a spot given in this piece's own coordinates. */
    public BlockPos worldPos(int x, int y, int z) {
        return getWorldPos(x, y, z).immutable();
    }

    /** The world position of a spot given in coordinates counted from the start of the bunker proper. */
    public BlockPos insidePos(int x, int y, int z) {
        return worldPos(x, y, z + TUNNEL);
    }

    @Override
    protected int getWorldX(int x, int z) {
        int[] shift = SHIFT.get();
        return super.getWorldX(x + shift[0], z + shift[1]);
    }

    @Override
    protected int getWorldZ(int x, int z) {
        int[] shift = SHIFT.get();
        return super.getWorldZ(x + shift[0], z + shift[1]);
    }

    /** Lays out what follows at this shift from the piece's own coordinates. */
    private static void offset(int x, int z) {
        int[] shift = SHIFT.get();
        shift[0] = x;
        shift[1] = z;
    }

    /** Lays out what follows in coordinates counted from the start of the bunker proper. */
    private static void inside() {
        offset(0, TUNNEL);
    }

    /** Lays out what follows in a room's own coordinates. */
    private static void in(Placed room) {
        offset(room.dx, TUNNEL + room.dz);
    }

    // The stairway.

    /**
     * The height of the stairway's walking block in each row (a stair or a landing, whose top is one
     * higher), or -1 where there is none, for ground this far above the floor at the top.
     */
    public static int[] stairHeights(int surface) {
        int[] heights = new int[TUNNEL];
        java.util.Arrays.fill(heights, -1);
        int z = TUNNEL - 1;
        heights[z--] = 0;
        heights[z--] = 0;
        int steps = surface - 1;
        for (int k = 1; k <= steps && z >= 0; k++) {
            heights[z--] = k;
            if (k % 6 == 0 && k < steps && z >= 1) {
                heights[z--] = k;
                heights[z--] = k;
            }
        }
        return heights;
    }

    /** The row of the top step for ground this far above the floor. */
    public static int topRow(int surface) {
        int[] heights = stairHeights(surface);
        for (int z = 0; z < heights.length; z++) if (heights[z] >= 0) return z;
        return 0;
    }

    /** Whether a row is a stair rather than a landing. */
    private static boolean isStair(int[] heights, int z) {
        int h = heights[z];
        return h > 0 && (z + 1 >= heights.length || heights[z + 1] != h);
    }

    /** The first row where the stairway runs under a roof, going down, if the ground were level. */
    private int mouthRow(int[] heights) {
        for (int z = 0; z < heights.length; z++) {
            if (heights[z] >= 0 && heights[z] + 5 < surface - 1) return z;
        }
        return TUNNEL - 1;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        int[] shift = SHIFT.get();
        int keepX = shift[0];
        int keepZ = shift[1];
        try {
            offset(0, 0);
            Map<Long, Integer> ground = groundLevels(level, box);
            build(level, box, random);
            offset(0, 0);
            stairway(level, box, ground);
            house(level, box, ground);
            spawnDoc(level, box);
        } finally {
            shift[0] = keepX;
            shift[1] = keepZ;
        }
    }

    /** The ground over the stairway and round its mouth, read before anything is built, in local heights. */
    private Map<Long, Integer> groundLevels(WorldGenLevel level, BoundingBox box) {
        Map<Long, Integer> ground = new HashMap<>();
        for (int x = AXIS - 10; x <= AXIS + 10; x++) {
            for (int z = 0; z < TUNNEL; z++) {
                BlockPos at = getWorldPos(x, 0, z);
                if (at.getX() < box.minX() || at.getX() > box.maxX() || at.getZ() < box.minZ() || at.getZ() > box.maxZ()) continue;
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, at.getX(), at.getZ());
                ground.put(key(x, z), top - getBoundingBox().minY());
            }
        }
        return ground;
    }

    private static long key(int x, int z) {
        return ((long) x << 32) | (z & 0xffffffffL);
    }

    /** The first free height over the ground at a spot, or the planned one where it wasn't read. */
    private int ground(Map<Long, Integer> ground, int x, int z) {
        return ground.getOrDefault(key(x, z), surface);
    }

    /** A number from 0 to 99 that is the same for a spot wherever the bunker is built. */
    private int roll(int x, int y, int z) {
        BlockPos at = getWorldPos(x, y, z);
        return Math.floorMod((int) Mth.getSeed(at.getX(), at.getY(), at.getZ()), 100);
    }

    private void stairway(WorldGenLevel level, BoundingBox box, Map<Long, Integer> ground) {
        int[] heights = stairHeights(surface);
        BlockState shell = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState wall = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState pilaster = Blocks.SMOOTH_STONE.defaultBlockState();
        BlockState roof = Blocks.SMOOTH_STONE.defaultBlockState();
        BlockState step = Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
        BlockState landing = Blocks.POLISHED_ANDESITE.defaultBlockState();
        for (int z = 0; z < TUNNEL; z++) {
            int h = heights[z];
            if (h < 0) continue;
            boolean lit = h > 0 && !isStair(heights, z) && (z == 0 || heights[z - 1] != h);
            for (int x = AXIS - 2; x <= AXIS + 2; x++) {
                int g = ground(ground, x, z);
                boolean open = h + 5 >= g - 1;
                boolean side = x == AXIS - 2 || x == AXIS + 2;
                if (side) {
                    int top = open ? Math.max(h + 1, g - 1) : h + 5;
                    for (int y = 0; y <= top; y++) {
                        BlockState block = !open && y < h + 5 && z % 4 == 0 ? pilaster : wall;
                        if (open && y >= g - 2 && y >= h + 1) block = pick(style.foundation, x, y, z);
                        placeBlock(level, block, x, y, z, box);
                    }
                    if (open) generateAirBox(level, box, x, top + 1, z, x, Math.max(top, g) + 2, z);
                    continue;
                }
                if (h > 0) generateBox(level, box, x, 0, z, x, h - 1, z, shell, shell, false);
                placeBlock(level, h == 0 ? Blocks.SMOOTH_STONE.defaultBlockState() : isStair(heights, z) ? step : landing, x, h, z, box);
                int clear = open ? Math.max(h + 5, g + 3) : h + 4;
                generateAirBox(level, box, x, h + 1, z, x, clear, z);
                if (!open) placeBlock(level, x == AXIS && lit ? Blocks.OCHRE_FROGLIGHT.defaultBlockState() : roof, x, h + 5, z, box);
            }
        }
    }

    private BlockState pick(BlockState[] blocks, int x, int y, int z) {
        return blocks[roll(x, y, z) % blocks.length];
    }

    private static boolean inTrench(int x) {
        return x >= AXIS - 1 && x <= AXIS + 1;
    }

    /** How far in front of the top step the abandoned house's front wall stands. */
    public static final int HOUSE_FRONT = 6;
    /** How far behind the top step its back wall stands. */
    public static final int HOUSE_BACK = 8;
    /** How far to each side of the stairs its side walls stand. */
    public static final int HOUSE_SIDE = 7;
    /** How tall its walls are, over the floor. */
    private static final int HOUSE_WALL = 5;

    /**
     * The stairs come up inside a big house at the edge of a village, left long ago and built like
     * the village's own houses. Its roof has fallen in, its windows are broken or barred, and its
     * floorboards were torn up over the stairs, with a rail and a bent iron gate round the hole
     * that give away that something is down there.
     */
    private void house(WorldGenLevel level, BoundingBox box, Map<Long, Integer> ground) {
        int[] heights = stairHeights(surface);
        int top = topRow(surface);
        int floor = surface - 1;
        int x0 = AXIS - HOUSE_SIDE;
        int x1 = AXIS + HOUSE_SIDE;
        int z0 = Math.max(0, top - HOUSE_FRONT);
        int z1 = Math.min(TUNNEL - 1, top + HOUSE_BACK);
        int eaves = floor + HOUSE_WALL + 1;
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState bars = Blocks.IRON_BARS.defaultBlockState();

        // Level the ground: hills cut away over the house, its stone foundation laid down to the ground below.
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            for (int z = Math.max(0, z0 - 2); z <= Math.min(TUNNEL - 1, z1 + 1); z++) {
                boolean trench = Math.abs(x - AXIS) <= 2 && heights[z] >= 0;
                boolean footprint = x >= x0 && x <= x1 && z >= z0 && z <= z1;
                boolean porch = z < z0 && Math.abs(x - AXIS) <= 1;
                if (!footprint && !porch) {
                    generateAirBox(level, box, x, floor + 1, z, x, eaves + HOUSE_SIDE + 2, z);
                    continue;
                }
                generateAirBox(level, box, x, floor + 1, z, x, eaves + HOUSE_SIDE + 2, z);
                if (trench) continue;
                int g = ground(ground, x, z);
                for (int y = floor - 1; y >= Math.max(g - 2, floor - 8); y--) {
                    placeBlock(level, pick(style.foundation, x, y, z), x, y, z, box);
                }
                boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                placeBlock(level, edge || porch ? pick(style.foundation, x, floor, z) : pick(style.floor, x, floor, z), x, floor, z, box);
            }
        }

        // The floor over the stairs: torn up where it would hit your head going down, splintered round the hole.
        int lastHole = top;
        for (int z = top; z <= z1; z++) {
            int h = heights[z];
            if (h < 0) continue;
            boolean hole = h < floor && h + 4 >= floor;
            if (hole) lastHole = z;
            for (int x = AXIS - 2; x <= AXIS + 2; x++) {
                boolean side = Math.abs(x - AXIS) == 2;
                if (side) placeBlock(level, pick(style.floor, x, floor, z), x, floor, z, box);
                else if (!hole && h < floor) placeBlock(level, pick(style.floor, x, floor, z), x, floor, z, box);
            }
        }
        for (int z = top; z <= lastHole + 1; z++) {
            for (int x : new int[] {AXIS - 3, AXIS + 3}) {
                if (roll(x, 11, z) < 30) placeBlock(level, style.slab, x, floor, z, box);
            }
            // A rail along the hole, with bars missing.
            if (z > top && z <= lastHole) {
                for (int x : new int[] {AXIS - 2, AXIS + 2}) {
                    if (roll(x, 12, z) < 70) placeBlock(level, bars, x, floor + 1, z, box);
                }
            }
        }
        for (int x = AXIS - 2; x <= AXIS + 2; x++) {
            if (roll(x, 12, lastHole + 1) < 80) placeBlock(level, bars, x, floor + 1, lastHole + 1, box);
        }
        // The gate over the top step: one side torn off, the other bent back.
        placeBlock(level, bars, AXIS - 2, floor + 1, top - 1, box);
        placeBlock(level, bars, AXIS - 1, floor + 1, top - 1, box);
        placeBlock(level, bars, AXIS - 1, floor + 2, top - 1, box);
        placeBlock(level, bars, AXIS - 2, floor + 3, top - 1, box);
        placeBlock(level, bars, AXIS + 2, floor + 1, top - 1, box);

        // The walls: a stone course, then the village's own walls between log posts.
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean sideWall = x == x0 || x == x1;
                boolean endWall = z == z0 || z == z1;
                if (!sideWall && !endWall) continue;
                boolean post = (sideWall && (endWall || z == (z0 + z1) / 2)) || (endWall && Math.abs(x - AXIS) == 2);
                for (int y = floor + 1; y <= floor + HOUSE_WALL; y++) {
                    BlockState block = post ? style.frame : y == floor + 1 ? pick(style.foundation, x, y, z) : pick(style.walls, x, y, z);
                    if (!post && y == floor + HOUSE_WALL && roll(x, y, z) < 8) block = air;
                    placeBlock(level, block, x, y, z, box);
                }
            }
        }
        // Windows: broken, boarded with bars, or still glazed.
        for (int z = z0 + 2; z <= z1 - 2; z += 3) {
            if (z == (z0 + z1) / 2) continue;
            for (int x : new int[] {x0, x1}) window(level, box, x, floor, z);
        }
        for (int x : new int[] {AXIS - 5, AXIS + 5}) {
            window(level, box, x, floor, z0);
            window(level, box, x, floor, z1);
        }
        window(level, box, AXIS, floor, z1);
        // The doorway, its door long gone.
        generateAirBox(level, box, AXIS - 1, floor + 1, z0, AXIS + 1, floor + 2, z0);
        placeBlock(level, style.frame, AXIS - 1, floor + 3, z0, box);
        placeBlock(level, style.frame, AXIS, floor + 3, z0, box);
        placeBlock(level, style.frame, AXIS + 1, floor + 3, z0, box);
        // Part of one side wall has come down.
        int breach = z0 + 4;
        generateAirBox(level, box, x1, floor + 2, breach, x1, floor + 4, breach + 1);
        placeBlock(level, pick(style.foundation, x1 + 1, floor, breach), x1 + 1, floor, breach, box);
        placeBlock(level, pick(style.walls, x1 + 1, floor + 1, breach + 1), x1 + 1, floor + 1, breach + 1, box);

        // The roof, fallen in over the front corner.
        if (style.flatRoof) {
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    if (fallen(x, z, x0, x1, z0) || roll(x, eaves, z) < 8) continue;
                    placeBlock(level, pick(style.walls, x, eaves, z), x, eaves, z, box);
                    if ((x == x0 || x == x1 || z == z0 || z == z1) && roll(x, eaves + 1, z) < 60) {
                        placeBlock(level, style.slab, x, eaves + 1, z, box);
                    }
                }
            }
        } else {
            BlockState east = style.roof.setValue(StairBlock.FACING, Direction.EAST);
            BlockState west = style.roof.setValue(StairBlock.FACING, Direction.WEST);
            for (int i = 0; i <= HOUSE_SIDE + 1; i++) {
                int y = eaves - 1 + i;
                for (int z = Math.max(0, z0 - 1); z <= Math.min(TUNNEL - 1, z1 + 1); z++) {
                    int left = x0 - 1 + i;
                    int right = x1 + 1 - i;
                    if (left >= right) {
                        if (!fallen(AXIS, z, x0, x1, z0) && roll(AXIS, y, z) >= 10) placeBlock(level, style.slab, AXIS, y, z, box);
                        continue;
                    }
                    if (!fallen(left, z, x0, x1, z0) && roll(left, y, z) >= 10) placeBlock(level, east, left, y, z, box);
                    if (!fallen(right, z, x0, x1, z0) && roll(right, y, z) >= 10) placeBlock(level, west, right, y, z, box);
                    // The gables, closed up under the roof.
                    if ((z == z0 || z == z1) && i > 0) {
                        for (int x = left + 1; x < right; x++) placeBlock(level, pick(style.walls, x, y, z), x, y, z, box);
                    }
                }
            }
            // A round window high in each gable, barred.
            for (int z : new int[] {z0, z1}) {
                placeBlock(level, bars, AXIS, eaves + 2, z, box);
                placeBlock(level, bars, AXIS, eaves + 3, z, box);
            }
        }

        // What was left behind, and what has come in since.
        BlockState table = style.slab.setValue(SlabBlock.TYPE, SlabType.TOP);
        placeBlock(level, table, x0 + 2, floor + 1, z0 + 2, box);
        placeBlock(level, table, x0 + 3, floor + 1, z0 + 2, box);
        placeBlock(level, style.roof.setValue(StairBlock.FACING, Direction.NORTH), x0 + 2, floor + 1, z0 + 3, box);
        placeBlock(level, style.roof.setValue(StairBlock.FACING, Direction.WEST), x0 + 4, floor + 1, z0 + 1, box);
        placeBlock(level, Blocks.CRAFTING_TABLE.defaultBlockState(), x0 + 1, floor + 1, z1 - 1, box);
        placeBlock(level, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP), x0 + 1, floor + 1, z1 - 2, box);
        placeBlock(level, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST), x0 + 1, floor + 1, z1 - 3, box);
        placeBlock(level, Blocks.BOOKSHELF.defaultBlockState(), x1 - 1, floor + 1, z1 - 1, box);
        placeBlock(level, Blocks.BOOKSHELF.defaultBlockState(), x1 - 2, floor + 1, z1 - 1, box);
        placeBlock(level, Blocks.CAULDRON.defaultBlockState(), x1 - 1, floor + 1, z1 - 3, box);
        // The lamp that hung from the roof, down on the floor under the hole it left.
        placeBlock(level, Blocks.LANTERN.defaultBlockState(), AXIS + 4, floor + 1, z0 + 3, box);
        //? if >=26.3 {
        /*placeBlock(level, Blocks.IRON_CHAIN.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X), AXIS + 5, floor + 1, z0 + 3, box);
        *///?} else {
        placeBlock(level, Blocks.CHAIN.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X), AXIS + 5, floor + 1, z0 + 3, box);
        //?}
        for (int x = x0 + 1; x < x1; x++) {
            for (int z = z0 + 1; z < z1; z++) {
                if (Math.abs(x - AXIS) <= 2 && z >= top - 1 && z <= lastHole + 1) continue;
                if (Math.abs(x - AXIS) <= 1 && z < top) continue; // the way in from the door
                if (!freeAt(level, box, x, floor + 1, z)) continue;
                int roll = roll(x, 13, z);
                if (fallen(x, z, x0, x1, z0) && roll < 45) {
                    placeBlock(level, roll < 15 ? style.frame : pick(style.debris, x, 14, z), x, floor + 1, z, box);
                } else if (roll < 10) {
                    placeBlock(level, pick(style.debris, x, 14, z), x, floor + 1, z, box);
                }
            }
        }
        for (int[] corner : new int[][] {{x0 + 1, z0 + 1}, {x1 - 1, z1 - 1}, {x0 + 1, z1 - 1}}) {
            placeBlock(level, Blocks.COBWEB.defaultBlockState(), corner[0], floor + HOUSE_WALL, corner[1], box);
        }
        // Creepers climbing the outside walls, where the village grows them.
        if (style.creeper != null) {
            for (int z = z0; z <= z1; z++) {
                creeper(level, box, x0 - 1, floor, z, VineBlock.EAST);
                creeper(level, box, x1 + 1, floor, z, VineBlock.WEST);
            }
        }
    }

    /** Whether a spot inside this chunk's part of the piece is empty. */
    private boolean freeAt(WorldGenLevel level, BoundingBox box, int x, int y, int z) {
        BlockPos at = getWorldPos(x, y, z);
        return box.isInside(at) && level.getBlockState(at).isAir();
    }

    /** Whether a spot is where the roof fell in, at the front corner beside the door. */
    private static boolean fallen(int x, int z, int x0, int x1, int z0) {
        return x >= AXIS + 2 && x <= x1 - 1 && z >= z0 + 1 && z <= z0 + 5;
    }

    private void window(WorldGenLevel level, BoundingBox box, int x, int floor, int z) {
        int roll = roll(x, 15, z);
        BlockState pane = roll < 35 ? Blocks.AIR.defaultBlockState() : roll < 75 ? Blocks.IRON_BARS.defaultBlockState()
                : Blocks.GLASS_PANE.defaultBlockState();
        placeBlock(level, pane, x, floor + 2, z, box);
        placeBlock(level, roll(x, 16, z) < 40 ? Blocks.AIR.defaultBlockState() : pane, x, floor + 3, z, box);
    }

    private void creeper(WorldGenLevel level, BoundingBox box, int x, int floor, int z, BooleanProperty side) {
        if (roll(x, 17, z) >= 30) return;
        int length = 2 + roll(x, 18, z) % 3;
        for (int y = floor + HOUSE_WALL; y > floor + HOUSE_WALL - length; y--) {
            if (!freeAt(level, box, x, y, z)) break;
            placeBlock(level, style.creeper.setValue(side, true), x, y, z, box);
        }
    }

    // The bunker proper.

    private void build(WorldGenLevel level, BoundingBox box, RandomSource random) {
        BlockState shell = Blocks.DEEPSLATE_TILES.defaultBlockState();
        inside();
        // The whole level is cast in one block first, so caves and water stay outside.
        generateBox(level, box, 0, 0, 0, WIDTH - 1, SHELL_TOP, INSIDE - 1, shell, shell, false);

        BlockState lightGray = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
        BlockState gray = Blocks.GRAY_CONCRETE.defaultBlockState();
        BlockState white = Blocks.WHITE_CONCRETE.defaultBlockState();
        //? if >=26.3 {
        /*BlockState dirtyWhite = Blocks.DYED_TERRACOTTA.white().defaultBlockState();
        *///?} else {
        BlockState dirtyWhite = Blocks.WHITE_TERRACOTTA.defaultBlockState();
        //?}
        BlockState tiles = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState bricks = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState smooth = Blocks.SMOOTH_STONE.defaultBlockState();
        BlockState andesite = Blocks.POLISHED_ANDESITE.defaultBlockState();
        room(level, box, RECORDS, gray, Blocks.DARK_OAK_PLANKS.defaultBlockState(), shell, CEILING);
        room(level, box, OPERATING, dirtyWhite, Blocks.POLISHED_DIORITE.defaultBlockState(), shell, CEILING);
        room(level, box, LAB, white, Blocks.SMOOTH_STONE.defaultBlockState(), shell, CEILING);
        room(level, box, CELLS, lightGray, tiles, shell, CEILING);
        room(level, box, WARD, dirtyWhite, Blocks.POLISHED_DIORITE.defaultBlockState(), shell, CEILING);
        room(level, box, BARRACKS, lightGray, Blocks.SPRUCE_PLANKS.defaultBlockState(), shell, CEILING);
        room(level, box, STORE, bricks, andesite, shell, CEILING);
        room(level, box, GENERATORS, bricks, tiles, smooth, CEILING);
        room(level, box, AIRLOCK, bricks, andesite, smooth, CEILING);
        room(level, box, CLINIC, white, Blocks.POLISHED_ANDESITE.defaultBlockState(), lightGray, CEILING);
        room(level, box, CORRIDOR, bricks, andesite, Blocks.DARK_OAK_PLANKS.defaultBlockState(), HIGH_CEILING);
        for (Placed room : ROOMS) if (room != CLINIC && room != CORRIDOR) decay(level, box, room);

        in(CLINIC);
        clinic(level, box, random);
        in(RECORDS);
        records(level, box, random);
        in(OPERATING);
        operatingRoom(level, box, random);
        in(LAB);
        lab(level, box, random);
        // Sometimes the lab's security guard is still at its post.
        BunkerGuard.spawn(level, box, random, worldPos(10, 1, 23));
        in(CELLS);
        cells(level, box, random);
        in(WARD);
        ward(level, box, random);
        inside();
        barracks(level, box, random);
        store(level, box, random);
        generators(level, box);
        airlock(level, box);
        corridor(level, box);
    }

    /** Walls, floor and ceiling of a room, hollowed out, in the bunker's inside coordinates. */
    private void room(WorldGenLevel level, BoundingBox box, Placed room, BlockState wall, BlockState floor, BlockState ceiling,
            int height) {
        inside();
        generateBox(level, box, room.x0(), 1, room.z0(), room.x1(), height - 1, room.z1(), wall, wall, false);
        generateBox(level, box, room.x0() + 1, 0, room.z0() + 1, room.x1() - 1, 0, room.z1() - 1, floor, floor, false);
        generateBox(level, box, room.x0() + 1, height, room.z0() + 1, room.x1() - 1, height, room.z1() - 1, ceiling, ceiling, false);
        generateAirBox(level, box, room.x0() + 1, 1, room.z0() + 1, room.x1() - 1, height - 1, room.z1() - 1);
    }

    /** Stains and bare rock in a room's walls, the same wherever it's built. */
    private void decay(WorldGenLevel level, BoundingBox box, Placed room) {
        inside();
        for (int x = room.x0(); x <= room.x1(); x++) {
            for (int z = room.z0(); z <= room.z1(); z++) {
                if (x != room.x0() && x != room.x1() && z != room.z0() && z != room.z1()) continue;
                if (x >= CLINIC.x0() && x <= CLINIC.x1() && z >= CLINIC.z0() && z <= CLINIC.z1()) continue;
                for (int y = 1; y < CEILING; y++) {
                    int roll = roll(x, y, z);
                    if (roll < 6) placeBlock(level, Blocks.COBBLED_DEEPSLATE.defaultBlockState(), x, y, z, box);
                    else if (roll < 14) placeBlock(level, Blocks.CRACKED_STONE_BRICKS.defaultBlockState(), x, y, z, box);
                }
            }
        }
    }

    /** The first room past the blast door, where people were washed down on the way in and out. */
    private void airlock(WorldGenLevel level, BoundingBox box) {
        // The blast door from the stairs, long gone, left an empty frame of iron.
        BlockState iron = Blocks.IRON_BLOCK.defaultBlockState();
        generateAirBox(level, box, AXIS - 1, 1, 0, AXIS + 1, 3, 0);
        for (int y = 1; y <= 4; y++) {
            placeBlock(level, iron, AXIS - 2, y, 0, box);
            placeBlock(level, iron, AXIS + 2, y, 0, box);
        }
        generateBox(level, box, AXIS - 1, 4, 0, AXIS + 1, 4, 0, iron, iron, false);
        for (int x = AXIS - 1; x <= AXIS + 1; x++) {
            for (int z = 1; z <= 2; z++) placeBlock(level, ((x + z) % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE).defaultBlockState(), x, 0, z, box);
        }
        // Showers in the ceiling, with drains under them.
        for (int z = 3; z <= 5; z++) {
            for (int x : new int[] {AXIS - 2, AXIS + 2}) {
                placeBlock(level, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP), x, 4, z, box);
                placeBlock(level, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP), x, 0, z, box);
            }
        }
        // Lockers and a bench.
        for (int z = 2; z <= 6; z++) {
            placeBlock(level, barrel(Direction.EAST), 16, 1, z, box);
            if (z % 2 == 0) placeBlock(level, barrel(Direction.EAST), 16, 2, z, box);
        }
        BlockState bench = Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST);
        for (int z = 3; z <= 5; z++) placeBlock(level, bench, 24, 1, z, box);
        placeBlock(level, hangingLantern(), AXIS, 4, 4, box);
        wallSign(level, box, 23, 3, 1, Direction.NORTH, "notice");
        // The way on into the great corridor.
        generateAirBox(level, box, AXIS - 2, 1, 8, AXIS + 2, 4, 8);
    }

    /** Pillar rows along the great corridor, from the airlock to the sealed door at the end. */
    private static boolean pillarRow(int z) {
        return z >= 10 && z <= 50 && (z - 10) % 4 == 0;
    }

    /** The great corridor: grey stone, pillars and benches down both sides, beams with lights between them and a drain down the middle. */
    private void corridor(WorldGenLevel level, BoundingBox box) {
        inside();
        int x0 = CORRIDOR.x0();
        int x1 = CORRIDOR.x1();
        BlockState smooth = Blocks.SMOOTH_STONE.defaultBlockState();
        BlockState bricks = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState andesite = Blocks.ANDESITE.defaultBlockState();
        BlockState polished = Blocks.POLISHED_ANDESITE.defaultBlockState();
        BlockState bracket = Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        BlockState wood = Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState();
        for (int z = CORRIDOR.z0() + 1; z < CORRIDOR.z1(); z++) {
            // Floor: worn tiles, kerbs and a grated drain down the middle.
            for (int x = x0 + 1; x < x1; x++) {
                int off = Math.abs(x - AXIS);
                BlockState floor = off == 0 ? Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP)
                        : off == 1 ? smooth
                        : off == 3 ? polished
                        : roll(x, 0, z) < 20 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState()
                        : roll(x, 0, z) < 30 ? Blocks.TUFF_BRICKS.defaultBlockState() : bricks;
                placeBlock(level, floor, x, 0, z, box);
            }
            boolean pillar = pillarRow(z);
            for (int side : new int[] {-1, 1}) {
                int wallX = side < 0 ? x0 : x1;
                int innerX = wallX - side;
                if (pillar) {
                    for (int y = 1; y <= 6; y++) placeBlock(level, smooth, innerX, y, z, box);
                    placeBlock(level, polished, innerX - side, 1, z, box);
                    placeBlock(level, bracket, innerX - side, 5, z, box);
                    for (int y = 1; y <= 6; y++) placeBlock(level, bricks, wallX, y, z, box);
                } else {
                    // The wall in each bay: stone brick below, a polished band, rough stone above.
                    for (int y = 1; y <= 6; y++) {
                        BlockState block = y <= 2 ? bricks : y == 3 ? polished : y == 6 ? smooth : andesite;
                        if (y == 4 && !pillarRow(z - 2) && !pillarRow(z + 2)) block = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
                        placeBlock(level, block, wallX, y, z, box);
                    }
                    // A low bench against it.
                    placeBlock(level, Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                            .setValue(StairBlock.FACING, side < 0 ? Direction.WEST : Direction.EAST), innerX, 1, z, box);
                }
            }
            // Ceiling: beams over the pillars, dark wood between them with a light set in the middle of each bay.
            if (pillar) {
                generateBox(level, box, x0 + 2, 6, z, x1 - 2, 6, z, smooth, smooth, false);
                generateBox(level, box, x0 + 1, HIGH_CEILING, z, x1 - 1, HIGH_CEILING, z, smooth, smooth, false);
            } else {
                for (int x = x0 + 1; x < x1; x++) {
                    placeBlock(level, Math.abs(x - AXIS) >= 3 ? smooth : wood, x, HIGH_CEILING, z, box);
                }
                if (pillarRow(z - 2) && pillarRow(z + 2)) {
                    placeBlock(level, Blocks.AIR.defaultBlockState(), AXIS, HIGH_CEILING, z, box);
                    placeBlock(level, Blocks.OCHRE_FROGLIGHT.defaultBlockState(), AXIS, HIGH_CEILING + 1, z, box);
                }
            }
        }

        // The far end: a great door where the north tunnel was brought down.
        int end = CORRIDOR.z1();
        BlockState frame = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
        BlockState iron = Blocks.IRON_BLOCK.defaultBlockState();
        for (int y = 1; y <= 6; y++) {
            placeBlock(level, frame, AXIS - 3, y, end, box);
            placeBlock(level, frame, AXIS + 3, y, end, box);
        }
        generateBox(level, box, AXIS - 3, 6, end, AXIS + 3, 6, end, frame, frame, false);
        for (int x = AXIS - 2; x <= AXIS + 2; x++) {
            for (int y = 1; y <= 5; y++) {
                BlockState leaf = x == AXIS ? Blocks.POLISHED_BLACKSTONE.defaultBlockState()
                        : y == 5 || Math.abs(x - AXIS) == 2 ? iron : Blocks.POLISHED_DEEPSLATE.defaultBlockState();
                placeBlock(level, leaf, x, y, end, box);
            }
            placeBlock(level, ((x % 2 == 0) ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE).defaultBlockState(), x, 0, end - 1, box);
        }
        if (nest) breach(level, box, end);

        // Doors off the corridor, each in a bay.
        doorway(level, box, x0, RECORDS.z0() + 4, true);
        ironDoorOut(level, box, x0, OPERATING.z0() + 5, Direction.WEST, true);
        doorway(level, box, x0, LAB.z0() + 4, false);
        ironDoorOut(level, box, x0, BARRACKS.z0() + 6, Direction.WEST, true);
        doorway(level, box, x0, STORE.z0() + 2, false);
        doorway(level, box, x1, CELLS.z0() + 2, false);
        doorway(level, box, x1, WARD.z0() + 4, true);
        ironDoorOut(level, box, x1, GENERATORS.z0() + 4, Direction.EAST, true);
        // The clinic's iron door with a button on each side and a sign over it.
        int clinicZ = CLINIC.z0() + 3;
        ironDoorOut(level, box, x1, clinicZ, Direction.EAST, false);
        BlockState button = Blocks.POLISHED_BLACKSTONE_BUTTON.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.WALL);
        placeBlock(level, button.setValue(ButtonBlock.FACING, Direction.WEST), x1 - 1, 2, clinicZ - 1, box);
        placeBlock(level, button.setValue(ButtonBlock.FACING, Direction.EAST), x1 + 1, 2, clinicZ + 1, box);
        wallSign(level, box, x1 - 1, 3, clinicZ, Direction.WEST, "clinic");
    }

    /**
     * Something tore the middle of the far door open from the other side. Behind it the tunnel is still
     * choked with rubble, to be dug or blown through, and the way on is the {@link NestPiece}.
     */
    private void breach(WorldGenLevel level, BoundingBox box, int end) {
        BlockState[] rubble = {Blocks.COBBLED_DEEPSLATE.defaultBlockState(), Blocks.TUFF.defaultBlockState(),
                Blocks.COBBLESTONE.defaultBlockState(), Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState(),
                Blocks.ANDESITE.defaultBlockState()};
        for (int x = AXIS - 1; x <= AXIS + 1; x++) {
            for (int y = 1; y <= 3; y++) {
                boolean torn = x == AXIS || y < 3 || roll(x, y, end) < 50;
                placeBlock(level, torn ? Blocks.AIR.defaultBlockState() : Blocks.IRON_BARS.defaultBlockState(), x, y, end, box);
            }
            // The rubble behind the door, up to the end of the bunker.
            for (int z = end + 1; z < INSIDE; z++) {
                for (int y = 1; y <= 3; y++) placeBlock(level, rubble[roll(x, y, z) % rubble.length], x, y, z, box);
            }
        }
        // Bent plates and stones spilled into the corridor.
        placeBlock(level, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.BOTTOM), AXIS - 1, 1, end - 1, box);
        placeBlock(level, rubble[0], AXIS + 1, 1, end - 1, box);
        placeBlock(level, Blocks.COBBLED_DEEPSLATE_SLAB.defaultBlockState(), AXIS, 1, end - 2, box);
        placeBlock(level, Blocks.COBBLED_DEEPSLATE_SLAB.defaultBlockState(), AXIS + 2, 1, end - 1, box);
        placeBlock(level, Blocks.COBWEB.defaultBlockState(), AXIS - 2, 4, end - 1, box);
    }

    /** An open doorway through a corridor wall, the bench in front of it taken away. */
    private void doorway(WorldGenLevel level, BoundingBox box, int x, int z, boolean cobweb) {
        int inner = x == CORRIDOR.x0() ? x + 1 : x - 1;
        generateAirBox(level, box, x, 1, z, x, 2, z);
        placeBlock(level, Blocks.AIR.defaultBlockState(), inner, 1, z, box);
        if (cobweb) placeBlock(level, Blocks.COBWEB.defaultBlockState(), x, 2, z, box);
    }

    private void ironDoorOut(WorldGenLevel level, BoundingBox box, int x, int z, Direction facing, boolean open) {
        int inner = x == CORRIDOR.x0() ? x + 1 : x - 1;
        placeBlock(level, Blocks.AIR.defaultBlockState(), inner, 1, z, box);
        ironDoor(level, box, x, z, facing, open);
    }

    /** Bunks for the staff, their lockers and a table where they ate. */
    private void barracks(WorldGenLevel level, BoundingBox box, RandomSource random) {
        int x0 = BARRACKS.x0();
        int z0 = BARRACKS.z0();
        for (int z = z0 + 2; z <= z0 + 10; z += 2) {
            if (z == z0 + 6) continue;
            bed(level, box, Blocks.LIGHT_GRAY_BED, x0 + 1, z, Direction.WEST);
            // An upper bunk on posts.
            placeBlock(level, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP), x0 + 1, 2, z, box);
            placeBlock(level, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP), x0 + 2, 2, z, box);
            placeBlock(level, Blocks.GRAY_CARPET.defaultBlockState(), x0 + 1, 3, z, box);
            placeBlock(level, Blocks.GRAY_CARPET.defaultBlockState(), x0 + 2, 3, z, box);
            placeBlock(level, barrel(Direction.WEST), x0 + 13, 1, z, box);
        }
        // The table.
        BlockState table = Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        for (int z = z0 + 4; z <= z0 + 8; z++) {
            placeBlock(level, table, x0 + 7, 1, z, box);
            placeBlock(level, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST), x0 + 6, 1, z, box);
            if (z % 2 == 0) placeBlock(level, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST), x0 + 8, 1, z, box);
        }
        placeBlock(level, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true), x0 + 7, 2, z0 + 6, box);
        placeBlock(level, hangingLantern(), x0 + 7, 4, z0 + 3, box);
        placeBlock(level, hangingLantern(), x0 + 7, 4, z0 + 9, box);
        placeBlock(level, Blocks.COBWEB.defaultBlockState(), x0 + 1, 4, z0 + 1, box);
        placeBlock(level, Blocks.COBWEB.defaultBlockState(), x0 + 13, 4, z0 + 11, box);
        chest(level, box, random, x0 + 13, z0 + 10, Direction.WEST, PATIENT_LOOT);
    }

    /** A storeroom of crates and barrels, picked over. */
    private void store(WorldGenLevel level, BoundingBox box, RandomSource random) {
        int x0 = STORE.x0();
        int z0 = STORE.z0();
        for (int x = x0 + 1; x <= x0 + 11; x++) {
            if (x == x0 + 6) continue;
            int roll = roll(x, 1, z0 + 5);
            placeBlock(level, barrel(Direction.UP), x, 1, z0 + 5, box);
            if (roll < 60) placeBlock(level, Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState(), x, 2, z0 + 5, box);
            if (roll < 25) placeBlock(level, barrel(Direction.UP), x, 3, z0 + 5, box);
        }
        for (int x = x0 + 1; x <= x0 + 4; x++) placeBlock(level, Blocks.SCAFFOLDING.defaultBlockState(), x, 1, z0 + 1, box);
        chest(level, box, random, x0 + 9, z0 + 1, Direction.NORTH, RECORDS_LOOT);
        placeBlock(level, hangingLantern(), x0 + 7, 4, z0 + 3, box);
    }

    /** The generator room: two big machines, dead, a control desk and a lamp of molten fuel. */
    private void generators(WorldGenLevel level, BoundingBox box) {
        int x0 = GENERATORS.x0();
        int z0 = GENERATORS.z0();
        BlockState iron = Blocks.IRON_BLOCK.defaultBlockState();
        for (int gx : new int[] {x0 + 3, x0 + 9}) {
            for (int dx = 0; dx < 3; dx++) {
                for (int dz = 0; dz < 3; dz++) {
                    for (int y = 1; y <= 2; y++) {
                        BlockState block = dz == 0 && y == 1 ? Blocks.BLAST_FURNACE.defaultBlockState()
                                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
                                : (dx + dz) % 2 == 0 ? iron : Blocks.POLISHED_BASALT.defaultBlockState();
                        placeBlock(level, block, gx + dx, y, z0 + 4 + dz, box);
                    }
                }
            }
            placeBlock(level, Blocks.LIGHTNING_ROD.defaultBlockState(), gx + 1, 3, z0 + 5, box);
            //? if >=26.3 {
            /*placeBlock(level, Blocks.IRON_CHAIN.defaultBlockState(), gx + 1, 4, z0 + 5, box);
            *///?} else {
            placeBlock(level, Blocks.CHAIN.defaultBlockState(), gx + 1, 4, z0 + 5, box);
            //?}
        }
        placeBlock(level, Blocks.LAVA_CAULDRON.defaultBlockState(), x0 + 7, 1, z0 + 9, box);
        BlockState desk = Blocks.POLISHED_ANDESITE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        for (int x = x0 + 3; x <= x0 + 6; x++) placeBlock(level, desk, x, 1, z0 + 10, box);
        placeBlock(level, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR), x0 + 4, 2, z0 + 10, box);
        placeBlock(level, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR), x0 + 5, 2, z0 + 10, box);
        for (int z : new int[] {z0 + 2, z0 + 10}) placeBlock(level, Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState(), x0 + 13, 3, z, box);
        for (int x = x0 + 1; x <= x0 + 13; x += 3) placeBlock(level, barrel(Direction.UP), x, 1, z0 + 1, box);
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
        // The intact tanks still glow from their bases; the burst one has let its growth out over the floor.
        placeBlock(level, Blocks.SEA_LANTERN.defaultBlockState(), 3, 1, 26, box);
        placeBlock(level, Blocks.SEA_LANTERN.defaultBlockState(), 11, 1, 26, box);
        for (int x = 4; x <= 10; x++) {
            for (int z = 22; z <= 26; z++) {
                int distance = Math.abs(x - 7) + Math.abs(z - 26);
                if (roll(x, 0, z) < 100 - distance * 18) placeBlock(level, Blocks.SCULK.defaultBlockState(), x, 0, z, box);
            }
        }
        placeBlock(level, Blocks.SCULK.defaultBlockState(), 7, 1, 26, box);
        placeBlock(level, Blocks.SCULK.defaultBlockState(), 7, 2, 28, box);
        placeBlock(level, Blocks.SCULK.defaultBlockState(), 8, 3, 28, box);
        placeBlock(level, Blocks.DEAD_BRAIN_CORAL_BLOCK.defaultBlockState(), 3, 2, 26, box);
        placeBlock(level, Blocks.BONE_BLOCK.defaultBlockState(), 11, 2, 26, box);
        //? if >=26.3 {
        /*placeBlock(level, Blocks.IRON_CHAIN.defaultBlockState(), 7, 3, 26, box);
        *///?} else {
        placeBlock(level, Blocks.CHAIN.defaultBlockState(), 7, 3, 26, box);
        //?}
        placeBlock(level, Blocks.ZOMBIE_HEAD.defaultBlockState().setValue(SkullBlock.ROTATION, 9), 7, 1, 24, box);
        placeBlock(level, Blocks.REDSTONE_WIRE.defaultBlockState(), 8, 1, 23, box);

        // The bench: brewing stands on a counter, a sink, a centrifuge.
        BlockState counter = Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        for (int x = 1; x <= 5; x++) placeBlock(level, counter, x, 1, 20, box);
        placeBlock(level, Blocks.BREWING_STAND.defaultBlockState(), 2, 2, 20, box);
        placeBlock(level, Blocks.BREWING_STAND.defaultBlockState(), 4, 2, 20, box);
        placeBlock(level, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 2), 6, 1, 20, box);
        placeBlock(level, Blocks.GRINDSTONE.defaultBlockState(), 9, 1, 20, box);
        placeBlock(level, Blocks.END_ROD.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN), 7, 4, 22, box);
        // The dissection table under the lamp, with straps.
        BlockState slab = Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        for (int x = 6; x <= 8; x++) placeBlock(level, slab, x, 1, 22, box);
        placeBlock(level, Blocks.WHITE_CARPET.defaultBlockState(), 6, 2, 22, box);
        placeBlock(level, Blocks.RED_CARPET.defaultBlockState(), 7, 2, 22, box);
        placeBlock(level, Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST), 9, 1, 22, box);
        // Specimen jars on a shelf.
        BlockState shelf = Blocks.POLISHED_ANDESITE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        Block[] jars = {Blocks.POTTED_CRIMSON_FUNGUS, Blocks.POTTED_WARPED_ROOTS, Blocks.POTTED_WITHER_ROSE, Blocks.POTTED_RED_MUSHROOM};
        for (int i = 0; i < jars.length; i++) {
            placeBlock(level, shelf, 1, 1, 24 + i, box);
            placeBlock(level, jars[i].defaultBlockState(), 1, 2, 24 + i, box);
        }
        // A terminal: two dark screens on a desk.
        BlockState desk = Blocks.POLISHED_BLACKSTONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        for (int x = 10; x <= 11; x++) {
            placeBlock(level, desk, x, 1, 20, box);
            placeBlock(level, Blocks.TINTED_GLASS.defaultBlockState(), x, 2, 20, box);
        }
        placeBlock(level, Blocks.COBWEB.defaultBlockState(), 13, 4, 27, box);
        chest(level, box, random, 1, 23, Direction.EAST, LAB_LOOT);
        lectern(level, box, 12, 21, Direction.WEST, "lab");
    }

    /**
     * Where the infected were locked up: a walkway along three cells behind bars, each with a bunk,
     * a drain and restraints, and a guard booth looking into the last one through dark glass. The
     * first cell was broken out of, and the growth that took its patient is spreading out of it.
     */
    private void cells(WorldGenLevel level, BoundingBox box, RandomSource random) {
        BlockState wall = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
        BlockState bars = Blocks.IRON_BARS.defaultBlockState();
        for (int x : new int[] {22, 26, 30}) generateBox(level, box, x, 1, 16, x, CEILING - 1, 21, wall, wall, false);
        generateBox(level, box, 19, 1, 16, 29, 3, 16, bars, bars, false);
        generateBox(level, box, 19, 4, 16, 31, 4, 16, wall, wall, false);
        for (int x : new int[] {22, 26}) generateBox(level, box, x, 1, 16, x, 4, 16, wall, wall, false);
        for (int x = 19; x <= 29; x++) {
            placeBlock(level, ((x % 2 == 0) ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE).defaultBlockState(), x, 0, 15, box);
        }
        // Sprinklers over the walkway, to hose it down.
        BlockState sprinkler = Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP);
        for (int x : new int[] {20, 24, 28}) placeBlock(level, sprinkler, x, 4, 14, box);

        // Every cell: a stone bunk, a drain in the floor, a chain from the ceiling and scratches in the back wall.
        BlockState bunk = Blocks.SMOOTH_STONE_SLAB.defaultBlockState();
        for (int x0 : new int[] {19, 23, 27}) {
            placeBlock(level, bunk, x0, 1, 20, box);
            placeBlock(level, bunk, x0, 1, 21, box);
            placeBlock(level, sprinkler, x0 + 1, 0, 19, box);
            for (int y = 3; y <= 4; y++) {
                //? if >=26.3 {
                /*placeBlock(level, Blocks.IRON_CHAIN.defaultBlockState(), x0 + 2, y, 21, box);
                *///?} else {
                placeBlock(level, Blocks.CHAIN.defaultBlockState(), x0 + 2, y, 21, box);
                //?}
            }
            placeBlock(level, Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState(), x0 + 1, 2, 22, box);
            placeBlock(level, Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState(), x0 + 2, 1, 22, box);
        }

        // Cell one was broken out of: door gone, bars torn, and the growth creeping out over the floor.
        generateAirBox(level, box, 20, 1, 16, 21, 2, 16);
        for (int x = 19; x <= 23; x++) {
            for (int z = 14; z <= 21; z++) {
                if (x > 21 && z > 15) continue;
                int distance = Math.abs(x - 20) + Math.abs(z - 18);
                if (roll(x, 0, z) < 95 - distance * 15) placeBlock(level, Blocks.SCULK.defaultBlockState(), x, 0, z, box);
            }
        }
        placeBlock(level, Blocks.SCULK.defaultBlockState(), 19, 2, 22, box);
        placeBlock(level, Blocks.SCULK.defaultBlockState(), 20, 3, 22, box);
        placeBlock(level, Blocks.BONE_BLOCK.defaultBlockState(), 19, 1, 19, box);
        placeBlock(level, Blocks.SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, 2), 21, 1, 18, box);
        placeBlock(level, Blocks.REDSTONE_WIRE.defaultBlockState(), 21, 1, 15, box);
        // Cell two is still shut, and something is still in there.
        ironDoor(level, box, 24, 16, Direction.SOUTH, false);
        spawner(level, box, random, 24, 19);
        // Cell three is shut too, with whatever its patient had on them.
        ironDoor(level, box, 28, 16, Direction.SOUTH, false);
        chest(level, box, random, 28, 20, Direction.SOUTH, PATIENT_LOOT);
        placeBlock(level, Blocks.COBWEB.defaultBlockState(), 27, 4, 19, box);

        // The guard booth at the end, watching cell three through dark glass.
        generateAirBox(level, box, 31, 1, 16, 31, 2, 16);
        for (int z = 18; z <= 20; z++) {
            for (int y = 2; y <= 3; y++) placeBlock(level, Blocks.TINTED_GLASS.defaultBlockState(), 30, y, z, box);
        }
        BlockState desk = Blocks.POLISHED_BLACKSTONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        placeBlock(level, desk, 31, 1, 20, box);
        placeBlock(level, desk, 31, 1, 21, box);
        placeBlock(level, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR), 31, 2, 20, box);
        placeBlock(level, Blocks.REDSTONE_LAMP.defaultBlockState(), 31, 2, 21, box);
        placeBlock(level, hangingLantern(), 31, 4, 18, box);

        placeBlock(level, redTorch(Direction.NORTH), 21, 3, 14, box);
        placeBlock(level, redTorch(Direction.NORTH), 25, 3, 14, box);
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
        offset(0, 0);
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
            case "records" -> 5;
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
