package com.benjaamonti.ripperdoc.world;

import com.benjaamonti.ripperdoc.registry.ModStructures;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * A ripperdoc's clinic in an old medical bunker deep under the ground, reached by a long stairway
 * that comes up in a ruin built from whatever the land around it is made of. The bunker sits {@link BunkerPiece#BELOW_GROUND} blocks under
 * the lowest ground above it, so it stays buried on slopes, and isn't built where the stairs would
 * come up in water or would have to climb too far.
 */
public class ClinicStructure extends Structure {
    public static final MapCodec<ClinicStructure> CODEC = simpleCodec(ClinicStructure::new);
    /** Keep this much solid world under the floor. */
    private static final int ABOVE_BOTTOM = 8;

    public ClinicStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunk = context.chunkPos();
        int x = chunk.getMinBlockX();
        int z = chunk.getMinBlockZ();
        ChunkGenerator generator = context.chunkGenerator();
        LevelHeightAccessor heights = context.heightAccessor();
        RandomState random = context.randomState();
        Direction first = Direction.Plane.HORIZONTAL.getRandomDirection(context.random());

        // Try the bunker facing each way and keep the one whose stairs come up lowest, so the mouth
        // sits in a hollow or at the foot of a slope rather than on a hilltop.
        Optional<GenerationStub> best = Optional.empty();
        int bestSurface = Integer.MAX_VALUE;
        for (int turn = 0; turn < 4; turn++) {
            Direction orientation = turn == 0 ? first : rotate(first, turn);
            BunkerPiece probe = new BunkerPiece(orientation, x, 0, z, 0);
            // The roof goes under the lowest ground found over the rooms, lake and river beds included,
            // so there is always rock between the rooms and any water above.
            int lowest = Integer.MAX_VALUE;
            for (int sx = 0; sx < BunkerPiece.WIDTH; sx += 10) {
                for (int sz = BunkerPiece.TUNNEL; sz < BunkerPiece.DEPTH; sz += 14) {
                    BlockPos at = probe.worldPos(sx, 0, sz);
                    lowest = Math.min(lowest, generator.getFirstOccupiedHeight(at.getX(), at.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, heights, random));
                }
            }
            // Where the stairs come up depends on how deep the bunker is; settle it in a few steps.
            int floor = lowest - BunkerPiece.BELOW_GROUND;
            int ground = lowest;
            boolean wet = false;
            for (int i = 0; i < 4; i++) {
                int row = BunkerPiece.topRow(Math.max(2, ground - floor));
                BlockPos mouth = probe.worldPos(BunkerPiece.AXIS, 0, row);
                ground = generator.getBaseHeight(mouth.getX(), mouth.getZ(), Heightmap.Types.WORLD_SURFACE_WG, heights, random);
                int bed = generator.getBaseHeight(mouth.getX(), mouth.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, heights, random);
                wet = ground != bed;
                floor = Math.min(lowest, ground) - BunkerPiece.BELOW_GROUND;
            }
            int surface = ground - floor;
            if (wet || surface > BunkerPiece.MAX_SURFACE || surface < 2) continue;
            if (floor < heights.getMinBuildHeight() + ABOVE_BOTTOM) continue;
            if (surface >= bestSurface) continue;
            bestSurface = surface;
            int finalFloor = floor;
            BlockPos mouth = probe.worldPos(BunkerPiece.AXIS, 0, BunkerPiece.topRow(surface));
            //? if >=26.3 {
            /*BunkerStyle style = BunkerStyle.of(context.biomeResolver().getNoiseBiome(QuartPos.fromBlock(mouth.getX()),
                    QuartPos.fromBlock(ground), QuartPos.fromBlock(mouth.getZ())));
            *///?} else {
            BunkerStyle style = BunkerStyle.of(context.biomeSource().getNoiseBiome(QuartPos.fromBlock(mouth.getX()),
                    QuartPos.fromBlock(ground), QuartPos.fromBlock(mouth.getZ()), random.sampler()));
            //?}
            best = Optional.of(new GenerationStub(new BlockPos(mouth.getX(), ground, mouth.getZ()),
                    builder -> builder.addPiece(new BunkerPiece(orientation, x, finalFloor, z, surface, style))));
        }
        return best;
    }

    private static Direction rotate(Direction direction, int turns) {
        for (int i = 0; i < turns; i++) direction = direction.getClockWise();
        return direction;
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.CLINIC.get();
    }
}
