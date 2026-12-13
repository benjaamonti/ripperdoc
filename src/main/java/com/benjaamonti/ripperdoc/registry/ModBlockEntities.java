package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.fabrication.EngineeringTableBlockEntity;
import com.benjaamonti.ripperdoc.fabrication.ScannerBlockEntity;
import com.benjaamonti.ripperdoc.fabrication.StorageBlockEntity;
import com.benjaamonti.ripperdoc.machine.ChargerBlockEntity;
import com.benjaamonti.ripperdoc.machine.RadioBlockEntity;
import com.benjaamonti.ripperdoc.surgery.LegacyRobosurgeonBlock;
import com.benjaamonti.ripperdoc.surgery.SurgeryChamberBlockEntity;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Ripperdoc.MOD_ID);

    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<SurgeryChamberBlockEntity>> SURGERY_CHAMBER = BLOCK_ENTITIES.register("surgery_chamber",
            () -> BlockEntityType.Builder.of(SurgeryChamberBlockEntity::new, ModBlocks.SURGERY_CHAMBER.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<LegacyRobosurgeonBlock.Leftover>> LEGACY_ROBOSURGEON = BLOCK_ENTITIES.register("robosurgeon",
            () -> BlockEntityType.Builder.of(LegacyRobosurgeonBlock.Leftover::new, ModBlocks.LEGACY_ROBOSURGEON.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<EngineeringTableBlockEntity>> ENGINEERING_TABLE = BLOCK_ENTITIES.register("engineering_table",
            () -> BlockEntityType.Builder.of(EngineeringTableBlockEntity::new, ModBlocks.ENGINEERING_TABLE.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<ScannerBlockEntity>> SCANNER = BLOCK_ENTITIES.register("scanner",
            () -> BlockEntityType.Builder.of(ScannerBlockEntity::new, ModBlocks.SCANNER.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<StorageBlockEntity>> BLUEPRINT_ARCHIVE = BLOCK_ENTITIES.register("blueprint_archive",
            () -> BlockEntityType.Builder.of(StorageBlockEntity::archive, ModBlocks.BLUEPRINT_ARCHIVE.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<StorageBlockEntity>> COMPONENT_BOX = BLOCK_ENTITIES.register("component_box",
            () -> BlockEntityType.Builder.of(StorageBlockEntity::componentBox, ModBlocks.COMPONENT_BOX.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<com.benjaamonti.ripperdoc.machine.CombustionGeneratorBlockEntity>> COMBUSTION_GENERATOR = BLOCK_ENTITIES.register("combustion_generator",
            () -> BlockEntityType.Builder.of(com.benjaamonti.ripperdoc.machine.CombustionGeneratorBlockEntity::new,
                    ModBlocks.COMBUSTION_GENERATOR.get()).build(null));

    public static final Supplier<BlockEntityType<com.benjaamonti.ripperdoc.machine.ScrapperBlockEntity>> SCRAPPER = BLOCK_ENTITIES.register("scrapper",
            () -> BlockEntityType.Builder.of(com.benjaamonti.ripperdoc.machine.ScrapperBlockEntity::new,
                    ModBlocks.SCRAPPER.get()).build(null));

    public static final Supplier<BlockEntityType<ChargerBlockEntity>> CHARGER = BLOCK_ENTITIES.register("charger",
            () -> BlockEntityType.Builder.of(ChargerBlockEntity::new, ModBlocks.CHARGER.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<RadioBlockEntity>> RADIO = BLOCK_ENTITIES.register("radio",
            () -> BlockEntityType.Builder.of(RadioBlockEntity::new, ModBlocks.RADIO_KIT.get(), ModBlocks.RADIO_BEACON.get()).build(null));

    private ModBlockEntities() {}
}
