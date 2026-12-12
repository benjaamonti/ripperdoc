package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.surgery.RobosurgeonBlockEntity;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Ripperdoc.MOD_ID);

    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<RobosurgeonBlockEntity>> ROBOSURGEON = BLOCK_ENTITIES.register("robosurgeon",
            () -> BlockEntityType.Builder.of(RobosurgeonBlockEntity::new, ModBlocks.ROBOSURGEON.get()).build(null));

    private ModBlockEntities() {}
}
