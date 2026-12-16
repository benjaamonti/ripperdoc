package com.benjaamonti.ripperdoc.world;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import com.benjaamonti.ripperdoc.registry.ModItems;
import com.benjaamonti.ripperdoc.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The north tunnel behind the bunker's sealed door, and the cave at its end. Security brought the
 * tunnel down on patient 14, who dug through the rubble and made a nest in a cave further on, with
 * what was left of the people it caught and the chrome it tore out of them.
 *
 * <p>The piece lines up with the bunker behind it: the same x, and z counted on from the bunker's
 * far end. y 0 is {@link #DROP} below the bunker's floor, so the tunnel starts at y {@link #DROP}
 * and goes down to the cave, whose floor is at y 1.
 */
public class NestPiece extends StructurePiece {
    public static final int WIDTH = BunkerPiece.WIDTH;
    public static final int AXIS = BunkerPiece.AXIS;
    /** How far below the bunker's floor the cave's floor is. */
    public static final int DROP = 9;
    /** How long the tunnel is, from the bunker's wall to the cave. */
    public static final int TUNNEL = 3 + 3 * (DROP - 1);
    /** The rows of the tunnel still full of rubble. */
    public static final int RUBBLE = 3;
    public static final int DEPTH = TUNNEL + 22;
    public static final int HEIGHT = DROP + 7;
    /** The middle of the cave. */
    public static final int CAVE_Z = TUNNEL + 10;
    private static final int RADIUS_X = 11;
    private static final int RADIUS_Z = 10;
    /** The cave's height in its middle, over its floor. */
    private static final int DOME = 7;
    /** Where the nest itself is, at the back of the cave. */
    public static final int BED_Z = CAVE_Z + 5;
    public static final int CHEST_X = AXIS + 3;
    public static final int CHEST_Z = CAVE_Z + 7;
    public static final int SPAWNER_X = AXIS - 4;
    public static final int SPAWNER_Z = CAVE_Z - 2;

    public static final ResourceKey<LootTable> LOOT =
            ResourceKey.create(Registries.LOOT_TABLE, Ripperdoc.id("chests/bunker_nest"));
    public static final ResourceKey<LootTable> VICTIMS_LOOT =
            ResourceKey.create(Registries.LOOT_TABLE, Ripperdoc.id("chests/bunker_nest_victims"));

    public NestPiece(Direction orientation, int x, int y, int z) {
        super(ModStructures.NEST_PIECE.get(), 0, makeBoundingBox(x, y, z, orientation, WIDTH, HEIGHT, DEPTH));
        setOrientation(orientation);
    }

    public NestPiece(CompoundTag tag) {
        super(ModStructures.NEST_PIECE.get(), tag);
    }

    /** The nest behind a bunker, lined up with it. */
    public static NestPiece behind(BunkerPiece bunker) {
        Direction facing = bunker.getOrientation();
        BlockPos want = bunker.worldPos(0, -DROP, BunkerPiece.DEPTH);
        BlockPos probe = new NestPiece(facing, 0, 0, 0).worldPos(0, 0, 0);
        return new NestPiece(facing, want.getX() - probe.getX(), want.getY(), want.getZ() - probe.getZ());
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {}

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

    /** The height of the tunnel's floor block in a row; the cave's floor is at 1. */
    public static int floorAt(int z) {
        if (z < 3) return DROP;
        return Math.max(1, DROP - 1 - (z - 3) / 3);
    }

    /** A number from 0 to 99 that is the same for a spot wherever the nest is built. */
    private int roll(int x, int y, int z) {
        BlockPos at = getWorldPos(x, y, z);
        return Math.floorMod((int) Mth.getSeed(at.getX() * 31 + 7, at.getY(), at.getZ()), 100);
    }

    private BlockState pick(BlockState[] blocks, int x, int y, int z) {
        return blocks[roll(x, y, z) % blocks.length];
    }

    private static final BlockState[] ROCK = {Blocks.DEEPSLATE.defaultBlockState(), Blocks.TUFF.defaultBlockState(),
            Blocks.COBBLED_DEEPSLATE.defaultBlockState(), Blocks.DEEPSLATE.defaultBlockState(), Blocks.TUFF.defaultBlockState(),
            Blocks.ANDESITE.defaultBlockState()};
    private static final BlockState[] RUBBLE_BLOCKS = {Blocks.COBBLED_DEEPSLATE.defaultBlockState(), Blocks.TUFF.defaultBlockState(),
            Blocks.COBBLESTONE.defaultBlockState(), Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState(),
            Blocks.COBBLED_DEEPSLATE.defaultBlockState(), Blocks.ANDESITE.defaultBlockState()};
    private static final BlockState[] TUNNEL_FLOOR = {Blocks.CRACKED_STONE_BRICKS.defaultBlockState(),
            Blocks.STONE_BRICKS.defaultBlockState(), Blocks.COBBLED_DEEPSLATE.defaultBlockState(), Blocks.TUFF.defaultBlockState(),
            Blocks.MOSSY_STONE_BRICKS.defaultBlockState()};
    private static final BlockState[] CAVE_FLOOR = {Blocks.TUFF.defaultBlockState(), Blocks.COBBLED_DEEPSLATE.defaultBlockState(),
            Blocks.DEEPSLATE.defaultBlockState(), Blocks.COARSE_DIRT.defaultBlockState(), Blocks.TUFF.defaultBlockState(),
            Blocks.MUD.defaultBlockState()};

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        tunnel(level, box);
        cave(level, box);
        nest(level, box, random);
        seal(level, box);
    }

    /**
     * Walls up any water or lava left touching the tunnel or the cave. The rock round them is only a
     * block or two thick and follows their rough shape, so an aquifer could still reach in at a
     * corner; this checks every open spot in this chunk's part of the piece, and the blocks next to
     * it in the chunks beside it too, so a spot on a chunk's edge is covered as well.
     */
    private void seal(WorldGenLevel level, BoundingBox box) {
        BoundingBox piece = getBoundingBox();
        BlockPos.MutableBlockPos next = new BlockPos.MutableBlockPos();
        for (int x = Math.max(box.minX(), piece.minX()); x <= Math.min(box.maxX(), piece.maxX()); x++) {
            for (int z = Math.max(box.minZ(), piece.minZ()); z <= Math.min(box.maxZ(), piece.maxZ()); z++) {
                for (int y = Math.max(box.minY(), piece.minY()); y <= Math.min(box.maxY(), piece.maxY()); y++) {
                    BlockPos at = new BlockPos(x, y, z);
                    if (!level.getBlockState(at).isAir()) continue;
                    for (Direction side : Direction.values()) {
                        next.setWithOffset(at, side);
                        if (level.getFluidState(next).isEmpty()) continue;
                        int roll = Math.floorMod((int) Mth.getSeed(next.getX(), next.getY(), next.getZ()), ROCK.length);
                        level.setBlock(next, ROCK[roll], 2);
                    }
                }
            }
        }
    }

    // The tunnel.

    /** How far the tunnel reaches to each side of its middle in a row, and how high it is over its floor. */
    private int halfWidth(int z) {
        return z >= RUBBLE && roll(AXIS, 3, z) < 30 ? 2 : 1;
    }

    private int headroom(int z) {
        return z < RUBBLE ? 3 : roll(AXIS, 4, z) < 35 ? 4 : 3;
    }

    private void tunnel(WorldGenLevel level, BoundingBox box) {
        for (int z = 0; z < TUNNEL + 2; z++) {
            int f = floorAt(z);
            int half = halfWidth(z);
            int head = headroom(z);
            // A ring of rock round the way through first, so no cave or water comes in.
            for (int x = AXIS - half - 1; x <= AXIS + half + 1; x++) {
                for (int y = f - 1; y <= f + head + 1; y++) {
                    placeBlock(level, pick(ROCK, x, y, z), x, y, z, box);
                }
            }
            for (int x = AXIS - half; x <= AXIS + half; x++) {
                // The old tunnel's floor where it still shows, rock where the patient dug.
                placeBlock(level, z < 12 && roll(x, f, z) < 70 ? pick(TUNNEL_FLOOR, x, f, z) : pick(ROCK, x, f, z), x, f, z, box);
                for (int y = f + 1; y <= f + head; y++) {
                    if (z < RUBBLE) {
                        placeBlock(level, pick(RUBBLE_BLOCKS, x, y, z), x, y, z, box);
                    } else {
                        placeBlock(level, Blocks.AIR.defaultBlockState(), x, y, z, box);
                    }
                }
                // A step up where the floor drops, so the way back is a walk, not a climb.
                if (z > 0 && floorAt(z - 1) > f && z >= RUBBLE) {
                    placeBlock(level, Blocks.COBBLED_DEEPSLATE_STAIRS.defaultBlockState()
                            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), x, f + 1, z, box);
                }
            }
        }
        // What's left of the old tunnel: the stumps of its arches, scraps of rail and bones.
        for (int z = RUBBLE; z < TUNNEL; z++) {
            int f = floorAt(z);
            int half = halfWidth(z);
            int roll = roll(AXIS, 9, z);
            if (z < 12 && z % 4 == 1) {
                for (int y = f + 1; y <= f + 3; y++) {
                    placeBlock(level, Blocks.STONE_BRICK_WALL.defaultBlockState(), AXIS - half - 1, y, z, box);
                    placeBlock(level, Blocks.STONE_BRICK_WALL.defaultBlockState(), AXIS + half + 1, y, z, box);
                }
            }
            if (roll < 12) {
                placeBlock(level, Blocks.COBWEB.defaultBlockState(), roll % 2 == 0 ? AXIS - half : AXIS + half, f + headroom(z), z, box);
            } else if (roll < 20) {
                placeBlock(level, Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS,
                        roll % 2 == 0 ? Direction.Axis.X : Direction.Axis.Z), roll % 3 == 0 ? AXIS - half : AXIS + half, f + 1, z, box);
            } else if (roll < 26) {
                placeBlock(level, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.BOTTOM),
                        roll % 2 == 0 ? AXIS - half : AXIS + half, f + 1, z, box);
            } else if (roll < 34 && z > 12) {
                // Lichen on the walls, the only light down here.
                lichen(level, box, AXIS - half - 1, f + 2, z, Direction.EAST);
            } else if (roll < 42 && z > 12) {
                lichen(level, box, AXIS + half + 1, f + 2, z, Direction.WEST);
            }
        }
    }

    /** Glow lichen on the face of the rock at (x, y, z) that looks the given way. */
    private void lichen(WorldGenLevel level, BoundingBox box, int x, int y, int z, Direction face) {
        int ax = x + face.getStepX();
        if (!level.getBlockState(getWorldPos(ax, y, z)).isAir()) return;
        Direction against = face.getOpposite();
        placeBlock(level, Blocks.GLOW_LICHEN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(against), true), ax, y, z, box);
    }

    // The cave.

    /** How far a spot is from the middle of the cave, squared, as a share of its size. */
    private static double distance(int x, int z) {
        double dx = (x - AXIS) / (double) RADIUS_X;
        double dz = (z - CAVE_Z) / (double) RADIUS_Z;
        return dx * dx + dz * dz;
    }

    /** The height of the cave's roof over its floor at a spot, or 0 outside it. */
    private int roof(int x, int z) {
        double d = distance(x, z) + (roll(x, 0, z) - 50) / 800.0;
        if (d >= 1) return 0;
        return 2 + (int) Math.round((DOME - 2) * Math.sqrt(1 - d)) + (roll(x, 1, z) < 20 ? -1 : 0);
    }

    private void cave(WorldGenLevel level, BoundingBox box) {
        for (int x = AXIS - RADIUS_X - 2; x <= AXIS + RADIUS_X + 2; x++) {
            for (int z = CAVE_Z - RADIUS_Z - 2; z <= CAVE_Z + RADIUS_Z + 2; z++) {
                if (z < TUNNEL - 2 || z >= DEPTH) continue;
                int top = roof(x, z);
                boolean near = distance(x, z) < 1.35;
                if (!near) continue;
                // Rock all round first, then the hollow.
                int reach = top > 0 ? top + 1 : DOME;
                for (int y = 0; y <= 1 + reach; y++) placeBlock(level, pick(ROCK, x, y, z), x, y, z, box);
                if (top == 0) continue;
                placeBlock(level, pick(CAVE_FLOOR, x, 1, z), x, 1, z, box);
                generateAirBox(level, box, x, 2, z, x, 1 + top, z);
            }
        }
        // Where the tunnel opens into the cave.
        for (int z = TUNNEL - 2; z <= TUNNEL + 1; z++) {
            for (int x = AXIS - 1; x <= AXIS + 1; x++) generateAirBox(level, box, x, 2, z, x, 4, z);
        }
        // Dripstone hanging from the roof and lichen on the walls.
        for (int x = AXIS - RADIUS_X; x <= AXIS + RADIUS_X; x++) {
            for (int z = CAVE_Z - RADIUS_Z; z <= CAVE_Z + RADIUS_Z; z++) {
                int top = roof(x, z);
                if (top < 4) continue;
                int roll = roll(x, 2, z);
                if (roll < 4) {
                    placeBlock(level, Blocks.POINTED_DRIPSTONE.defaultBlockState()
                            .setValue(BlockStateProperties.VERTICAL_DIRECTION, Direction.DOWN), x, 1 + top, z, box);
                } else if (roll < 9 && roof(x + 1, z) == 0) {
                    lichen(level, box, x + 1, 2 + top / 2, z, Direction.WEST);
                } else if (roll < 14 && roof(x - 1, z) == 0) {
                    lichen(level, box, x - 1, 2 + top / 2, z, Direction.EAST);
                }
            }
        }
    }

    // The nest.

    private void nest(WorldGenLevel level, BoundingBox box, RandomSource random) {
        // The bed: a heap of rags and torn mattresses at the back.
        BlockState[] rags = {Blocks.BLACK_WOOL.defaultBlockState(), Blocks.GRAY_WOOL.defaultBlockState(),
                Blocks.BROWN_WOOL.defaultBlockState(), Blocks.RED_WOOL.defaultBlockState()};
        BlockState[] carpet = {Blocks.BLACK_CARPET.defaultBlockState(), Blocks.GRAY_CARPET.defaultBlockState(),
                Blocks.RED_CARPET.defaultBlockState(), Blocks.BROWN_CARPET.defaultBlockState()};
        for (int x = AXIS - 3; x <= AXIS + 3; x++) {
            for (int z = BED_Z - 2; z <= BED_Z + 2; z++) {
                if (roof(x, z) < 3) continue;
                int dx = Math.abs(x - AXIS);
                int dz = Math.abs(z - BED_Z);
                if (dx + dz == 0) {
                    placeBlock(level, pick(rags, x, 2, z), x, 2, z, box);
                    placeBlock(level, pick(carpet, x, 3, z), x, 3, z, box);
                } else if (dx + dz <= 3 || roll(x, 12, z) < 40 && dx + dz <= 4) {
                    placeBlock(level, pick(carpet, x, 2, z), x, 2, z, box);
                }
            }
        }
        // Piles of bones where it left what it didn't want, with the heads on top.
        int[][] piles = {{AXIS - 7, CAVE_Z + 2}, {AXIS + 7, CAVE_Z - 1}, {AXIS - 4, CAVE_Z + 7}, {AXIS + 6, CAVE_Z + 5},
                {AXIS - 8, CAVE_Z - 4}};
        for (int[] pile : piles) bones(level, box, pile[0], pile[1]);
        // Torn chrome scattered over the floor.
        for (int x = AXIS - RADIUS_X + 2; x <= AXIS + RADIUS_X - 2; x++) {
            for (int z = CAVE_Z - RADIUS_Z + 2; z <= CAVE_Z + RADIUS_Z - 2; z++) {
                if (roof(x, z) < 3 || !free(level, box, x, 2, z)) continue;
                int roll = roll(x, 5, z);
                if (roll < 3) {
                    placeBlock(level, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.BOTTOM), x, 2, z, box);
                } else if (roll < 5) {
                    Direction.Axis lying = roll % 2 == 0 ? Direction.Axis.X : Direction.Axis.Z;
                    //? if >=26.3 {
                    /*placeBlock(level, Blocks.IRON_CHAIN.defaultBlockState().setValue(RotatedPillarBlock.AXIS, lying), x, 2, z, box);
                    *///?} else {
                    placeBlock(level, Blocks.CHAIN.defaultBlockState().setValue(RotatedPillarBlock.AXIS, lying), x, 2, z, box);
                    //?}
                } else if (roll < 7) {
                    placeBlock(level, Blocks.COBWEB.defaultBlockState(), x, 2, z, box);
                }
            }
        }
        // Candles round the trophies, burnt down.
        int wall = trophyWall();
        for (int x = AXIS - 2; x <= AXIS + 2; x += 2) {
            placeBlock(level, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 1 + roll(x, 6, wall) % 3)
                    .setValue(CandleBlock.LIT, roll(x, 7, wall) < 60), x, 2, wall - 1, box);
        }
        trophies(level, box, wall);
        // What it kept: the best of the chrome and its victims' things.
        chest(level, box, random, CHEST_X, CHEST_Z, Direction.SOUTH);
        barrel(level, box, random, AXIS - 6, CAVE_Z + 6);
        spawner(level, box, random, SPAWNER_X, SPAWNER_Z);
    }

    /** The row of the cave's back wall behind the bed, where it hung its trophies. */
    private static int trophyWall() {
        return CAVE_Z + RADIUS_Z - 1;
    }

    /** The chrome it tore out of people, hung on the back wall in glowing frames. */
    private void trophies(WorldGenLevel level, BoundingBox box, int wall) {
        Item[] chrome = {ModItems.CYBERARM_LEFT.get(), ModItems.CYBEREYES.get(), ModItems.IRON_MANTIS_BLADE.get(),
                ModItems.CYBERLEG_LEFT.get(), ModItems.CYBERHEART.get(), ModItems.RETRACTABLE_CLAWS.get(),
                ModItems.BROKEN_CHIP.get()};
        for (int i = 0; i < 5; i++) {
            int x = AXIS - 4 + i * 2;
            int y = 3 + (i % 2);
            // Rock behind each frame and a free spot in front of it, whatever the cave's shape.
            placeBlock(level, pick(ROCK, x, y, wall + 1), x, y, wall + 1, box);
            placeBlock(level, Blocks.AIR.defaultBlockState(), x, y, wall, box);
            BlockPos at = getWorldPos(x, y, wall);
            if (!box.isInside(at)) continue;
            Direction facing = worldDirection(Direction.SOUTH);
            GlowItemFrame frame = new GlowItemFrame(level.getLevel(), at, facing);
            frame.setItem(new ItemStack(chrome[roll(x, y, wall) % chrome.length]), false);
            level.addFreshEntity(frame);
        }
    }

    /** A direction in this piece's own coordinates, turned the way the piece is. */
    private Direction worldDirection(Direction local) {
        Direction d = getMirror().mirror(local);
        return getRotation().rotate(d);
    }

    private void bones(WorldGenLevel level, BoundingBox box, int x, int z) {
        if (roof(x, z) < 3) return;
        BlockState bone = Blocks.BONE_BLOCK.defaultBlockState();
        placeBlock(level, bone.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y), x, 2, z, box);
        placeBlock(level, bone.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X), x + 1, 2, z, box);
        if (roll(x, 8, z) < 50) placeBlock(level, bone.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z), x, 2, z + 1, box);
        placeBlock(level, Blocks.SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, roll(x, 9, z) % 16), x, 3, z, box);
        if (roll(x, 10, z) < 60) {
            placeBlock(level, Blocks.SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, roll(x, 11, z) % 16),
                    x - 1, 2, z, box);
        }
    }

    private boolean free(WorldGenLevel level, BoundingBox box, int x, int y, int z) {
        BlockPos at = getWorldPos(x, y, z);
        return box.isInside(at) && level.getBlockState(at).isAir();
    }

    private void chest(WorldGenLevel level, BoundingBox box, RandomSource random, int x, int z, Direction facing) {
        placeBlock(level, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing), x, 2, z, box);
        BlockPos at = getWorldPos(x, 2, z);
        if (box.isInside(at) && level.getBlockEntity(at) instanceof ChestBlockEntity chest) {
            chest.setLootTable(LOOT, random.nextLong());
        }
    }

    private void barrel(WorldGenLevel level, BoundingBox box, RandomSource random, int x, int z) {
        placeBlock(level, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP), x, 2, z, box);
        BlockPos at = getWorldPos(x, 2, z);
        if (box.isInside(at) && level.getBlockEntity(at) instanceof BarrelBlockEntity barrel) {
            barrel.setLootTable(VICTIMS_LOOT, random.nextLong());
        }
    }

    private void spawner(WorldGenLevel level, BoundingBox box, RandomSource random, int x, int z) {
        placeBlock(level, Blocks.SPAWNER.defaultBlockState(), x, 2, z, box);
        BlockPos at = getWorldPos(x, 2, z);
        if (box.isInside(at) && level.getBlockEntity(at) instanceof SpawnerBlockEntity spawner) {
            spawner.setEntityId(ModEntities.CYBERZOMBIE.get(), random);
        }
    }
}
