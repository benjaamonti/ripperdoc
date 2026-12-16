package com.benjaamonti.ripperdoc.world;

import com.benjaamonti.ripperdoc.registry.ModStructures;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * A ripperdoc's clinic in an old medical bunker deep under a village. Clinics are spread over the
 * world the same way villages are, so each one starts in the same chunk as a village: its stairs
 * come up inside a big abandoned house at the edge of that village, built like the village's own
 * houses, and the bunker runs under the village from there. The house goes on the flattest dry
 * ground found round the village, and the bunker sits {@link BunkerPiece#BELOW_GROUND} blocks under
 * the lowest ground above it, deeper if the ground over the nest behind it is lower. Every bunker has
 * its nest: a spot where both don't fit is passed over.
 */
public class ClinicStructure extends Structure {
    public static final MapCodec<ClinicStructure> CODEC = simpleCodec(ClinicStructure::new);
    /** Keep this much solid world under the floor. */
    private static final int ABOVE_BOTTOM = 8;
    /** How far from the middle of the village the house stands: past most of its houses. */
    public static final int RADIUS = 60;
    /** How many spots round the village are tried for the house. */
    private static final int SPOTS = 8;
    /** How uneven the ground under the house may be. */
    private static final int MAX_SLOPE = 6;
    /** How far the ground over the nest must be above the bunker's floor. */
    private static final int NEST_COVER = 8;

    public ClinicStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunk = context.chunkPos();
        ChunkGenerator generator = context.chunkGenerator();
        LevelHeightAccessor heights = context.heightAccessor();
        RandomState random = context.randomState();
        int cx = chunk.getMinBlockX() + 8;
        int cz = chunk.getMinBlockZ() + 8;
        int cy = generator.getBaseHeight(cx, cz, Heightmap.Types.WORLD_SURFACE_WG, heights, random);
        BunkerStyle style = BunkerStyle.ofVillage(biome(context, cx, cy, cz));
        if (style == null) return Optional.empty();

        // Look round the village for flat, dry ground for the house, with the stairs going down towards the village.
        int first = context.random().nextInt(SPOTS);
        int[] slopes = new int[SPOTS];
        for (int i = 0; i < SPOTS; i++) {
            Spot spot = spot(first + i);
            BunkerPiece probe = place(spot.facing, cx + spot.dx, cz + spot.dz, 16);
            slopes[i] = slope(probe, BunkerPiece.topRow(16), generator, heights, random);
        }
        for (int pass = 0; pass < SPOTS; pass++) {
            int pick = -1;
            for (int i = 0; i < SPOTS; i++) {
                if (slopes[i] <= MAX_SLOPE && (pick < 0 || slopes[i] < slopes[pick])) pick = i;
            }
            if (pick < 0) return Optional.empty();
            slopes[pick] = Integer.MAX_VALUE;
            Spot spot = spot(first + pick);
            int mx = cx + spot.dx;
            int mz = cz + spot.dz;
            int ground = generator.getBaseHeight(mx, mz, Heightmap.Types.WORLD_SURFACE_WG, heights, random);
            // How deep the bunker goes depends on the ground over its rooms and over the nest behind them, which
            // depends on how deep it goes; settle it in a few steps.
            int surface = 16;
            int floor = ground - surface;
            for (int i = 0; i < 4; i++) {
                BunkerPiece probe = place(spot.facing, mx, mz, surface);
                int lowest = ground;
                for (int sx = 0; sx < BunkerPiece.WIDTH; sx += 10) {
                    for (int sz = BunkerPiece.TUNNEL; sz < BunkerPiece.DEPTH; sz += 14) {
                        BlockPos at = probe.worldPos(sx, 0, sz);
                        lowest = Math.min(lowest, generator.getFirstOccupiedHeight(at.getX(), at.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, heights, random));
                    }
                }
                floor = Math.min(lowest - BunkerPiece.BELOW_GROUND, nestGround(probe, generator, heights, random) - NEST_COVER);
                surface = ground - floor;
            }
            if (surface > BunkerPiece.MAX_SURFACE || BunkerPiece.topRow(surface) < BunkerPiece.HOUSE_FRONT + 2) continue;
            if (floor - NestPiece.DROP < heights.getMinBuildHeight() + ABOVE_BOTTOM) continue;
            BunkerPiece piece = place(spot.facing, mx, mz, surface);
            int x = piece.getBoundingBox().minX();
            int z = piece.getBoundingBox().minZ();
            int finalFloor = floor;
            int finalSurface = surface;
            BunkerPiece bunker = new BunkerPiece(spot.facing, x, floor, z, surface, style, true);
            NestPiece nest = NestPiece.behind(bunker);
            return Optional.of(new GenerationStub(new BlockPos(mx, ground, mz), builder -> {
                builder.addPiece(new BunkerPiece(spot.facing, x, finalFloor, z, finalSurface, style, true));
                builder.addPiece(nest);
            }));
        }
        return Optional.empty();
    }

    /**
     * The lowest ground or sea bed over the north tunnel and the cave behind a bunker. The bunker goes
     * at least {@link #NEST_COVER} under it, so the tunnel, which starts level with the bunker's floor,
     * stays under ground all the way to the cave.
     */
    private static int nestGround(BunkerPiece bunker, ChunkGenerator generator, LevelHeightAccessor heights, RandomState random) {
        NestPiece nest = NestPiece.behind(bunker);
        int lowest = Integer.MAX_VALUE;
        for (int sx = 2; sx < NestPiece.WIDTH; sx += 6) {
            for (int sz = 0; sz < NestPiece.DEPTH; sz += 6) {
                BlockPos at = nest.worldPos(sx, 0, sz);
                lowest = Math.min(lowest, generator.getFirstOccupiedHeight(at.getX(), at.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, heights, random));
            }
        }
        return lowest;
    }

    /** A place for the house round the village, and the way its stairs go down: towards the village. */
    private record Spot(int dx, int dz, Direction facing) {}

    private static Spot spot(int index) {
        double angle = Math.PI * 2 * Math.floorMod(index, SPOTS) / SPOTS;
        double ux = Math.cos(angle);
        double uz = Math.sin(angle);
        Direction facing = Direction.getNearest(-ux, 0, -uz);
        return new Spot((int) Math.round(ux * RADIUS), (int) Math.round(uz * RADIUS), facing);
    }

    /** A bunker facing a way whose top step is at a given spot. */
    private static BunkerPiece place(Direction facing, int mouthX, int mouthZ, int surface) {
        BlockPos mouth = new BunkerPiece(facing, 0, 0, 0, surface).worldPos(BunkerPiece.AXIS, 0, BunkerPiece.topRow(surface));
        return new BunkerPiece(facing, mouthX - mouth.getX(), 0, mouthZ - mouth.getZ(), surface);
    }

    /** How far the ground rises and falls under where the house would stand, or a lot if any of it is under water. */
    private static int slope(BunkerPiece probe, int top, ChunkGenerator generator, LevelHeightAccessor heights, RandomState random) {
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        for (int x : new int[] {BunkerPiece.AXIS - BunkerPiece.HOUSE_SIDE, BunkerPiece.AXIS, BunkerPiece.AXIS + BunkerPiece.HOUSE_SIDE}) {
            for (int z : new int[] {top - BunkerPiece.HOUSE_FRONT, top + 1, top + BunkerPiece.HOUSE_BACK}) {
                BlockPos at = probe.worldPos(x, 0, z);
                int ground = generator.getBaseHeight(at.getX(), at.getZ(), Heightmap.Types.WORLD_SURFACE_WG, heights, random);
                int bed = generator.getBaseHeight(at.getX(), at.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, heights, random);
                if (ground != bed) return Integer.MAX_VALUE;
                low = Math.min(low, ground);
                high = Math.max(high, ground);
            }
        }
        return high - low;
    }

    private static Holder<Biome> biome(GenerationContext context, int x, int y, int z) {
        //? if >=26.3 {
        /*return context.biomeResolver().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z));
        *///?} else {
        return context.biomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z),
                context.randomState().sampler());
        //?}
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.CLINIC.get();
    }
}
