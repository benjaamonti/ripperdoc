package com.benjaamonti.ripperdoc.world;

import com.benjaamonti.ripperdoc.registry.ModStructures;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * A ripperdoc's clinic in an old medical bunker under the ground, reached by a hatch on the surface.
 * The bunker sits {@link BunkerPiece#BELOW_GROUND} blocks under the lowest ground above it, so it
 * stays buried on slopes, and isn't built where the hatch would come up in water.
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
        Direction orientation = Direction.Plane.HORIZONTAL.getRandomDirection(context.random());
        int x = chunk.getMinBlockX();
        int z = chunk.getMinBlockZ();
        ChunkGenerator generator = context.chunkGenerator();
        LevelHeightAccessor heights = context.heightAccessor();
        RandomState random = context.randomState();

        // Lay the bunker out once at height 0 to find where its corners and hatch land.
        BunkerPiece probe = new BunkerPiece(orientation, x, 0, z, 0);
        // The roof goes under the lowest ground found over the whole footprint, lake and river beds included,
        // so there is always rock between the rooms and any water above.
        int lowest = Integer.MAX_VALUE;
        int[] xs = {0, BunkerPiece.WIDTH / 2, BunkerPiece.WIDTH - 1};
        int[] zs = {0, BunkerPiece.DEPTH / 2, BunkerPiece.DEPTH - 1};
        for (int sx : xs) {
            for (int sz : zs) {
                BlockPos at = probe.worldPos(sx, 0, sz);
                lowest = Math.min(lowest, generator.getFirstOccupiedHeight(at.getX(), at.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, heights, random));
            }
        }
        BlockPos hatch = probe.worldPos(BunkerPiece.HATCH_X, 0, BunkerPiece.HATCH_Z);
        int ground = generator.getBaseHeight(hatch.getX(), hatch.getZ(), Heightmap.Types.WORLD_SURFACE_WG, heights, random);
        int bed = generator.getBaseHeight(hatch.getX(), hatch.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, heights, random);
        if (ground != bed) return Optional.empty(); // the hatch would open into water

        int floor = Math.min(lowest, ground) - BunkerPiece.BELOW_GROUND;
        if (floor < heights.getMinBuildHeight() + ABOVE_BOTTOM) return Optional.empty();
        int surface = ground - floor;
        return Optional.of(new GenerationStub(new BlockPos(hatch.getX(), ground, hatch.getZ()),
                builder -> builder.addPiece(new BunkerPiece(orientation, x, floor, z, surface))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.CLINIC.get();
    }
}
