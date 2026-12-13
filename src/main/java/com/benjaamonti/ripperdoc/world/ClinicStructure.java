package com.benjaamonti.ripperdoc.world;

import com.benjaamonti.ripperdoc.registry.ModStructures;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** A back-street clinic with a ripperdoc who lives there. */
public class ClinicStructure extends Structure {
    public static final MapCodec<ClinicStructure> CODEC = simpleCodec(ClinicStructure::new);

    public ClinicStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        return onTopOfChunkCenter(context, Heightmap.Types.WORLD_SURFACE_WG, builder -> builder.addPiece(
                new ClinicPiece(context.random(), context.chunkPos().getMinBlockX(), context.chunkPos().getMinBlockZ())));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.CLINIC.get();
    }
}
