package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.world.ClinicPiece;
import com.benjaamonti.ripperdoc.world.ClinicStructure;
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

    public static final DeferredHolder<StructurePieceType, StructurePieceType> CLINIC_PIECE =
            PIECES.register("clinic", () -> (StructurePieceType.ContextlessType) ClinicPiece::new);

    private ModStructures() {}
}
