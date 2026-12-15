package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.world.BunkerPiece;
import com.benjaamonti.ripperdoc.world.ClinicPiece;
import com.benjaamonti.ripperdoc.world.ClinicStructure;
import com.benjaamonti.ripperdoc.world.NestPiece;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModStructures {
    public static final DeferredRegister<StructureType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, Ripperdoc.MOD_ID);
    public static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, Ripperdoc.MOD_ID);

    public static final DeferredHolder<StructureType<?>, StructureType<ClinicStructure>> CLINIC =
            TYPES.register("clinic", () -> () -> ClinicStructure.CODEC);

    /** The clinic before it moved underground; kept so clinics already in a world still load. */
    public static final DeferredHolder<StructurePieceType, StructurePieceType> CLINIC_PIECE =
            PIECES.register("clinic", () -> (StructurePieceType.ContextlessType) ClinicPiece::new);

    public static final DeferredHolder<StructurePieceType, StructurePieceType> BUNKER_PIECE =
            PIECES.register("clinic_bunker", () -> (StructurePieceType.ContextlessType) BunkerPiece::new);

    /** The north tunnel behind a bunker and the cyberpsycho's nest at its end. */
    public static final DeferredHolder<StructurePieceType, StructurePieceType> NEST_PIECE =
            PIECES.register("clinic_nest", () -> (StructurePieceType.ContextlessType) NestPiece::new);

    private ModStructures() {}
}
