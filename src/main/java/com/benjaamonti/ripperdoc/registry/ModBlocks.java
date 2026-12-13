package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.fabrication.MachineBlock;
import com.benjaamonti.ripperdoc.machine.ChargerBlock;
import com.benjaamonti.ripperdoc.machine.RadioBeacons;
import com.benjaamonti.ripperdoc.machine.RadioBlock;
import com.benjaamonti.ripperdoc.machine.RadioPostBlock;
import com.benjaamonti.ripperdoc.surgery.RobosurgeonBlock;
import com.benjaamonti.ripperdoc.surgery.SurgeryChamberBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Ripperdoc.MOD_ID);

    public static final DeferredBlock<RobosurgeonBlock> ROBOSURGEON = BLOCKS.register("robosurgeon",
            () -> new RobosurgeonBlock(machine()));

    public static final DeferredBlock<SurgeryChamberBlock> SURGERY_CHAMBER = BLOCKS.register("surgery_chamber",
            () -> new SurgeryChamberBlock(machine().noOcclusion().pushReaction(PushReaction.BLOCK)));

    public static final DeferredBlock<MachineBlock> ENGINEERING_TABLE = BLOCKS.register("engineering_table",
            () -> new MachineBlock(machine().noOcclusion(), ModBlockEntities.ENGINEERING_TABLE, true));

    public static final DeferredBlock<MachineBlock> SCANNER = BLOCKS.register("scanner",
            () -> new MachineBlock(machine(), ModBlockEntities.SCANNER, true));

    public static final DeferredBlock<MachineBlock> BLUEPRINT_ARCHIVE = BLOCKS.register("blueprint_archive",
            () -> new MachineBlock(machine(), ModBlockEntities.BLUEPRINT_ARCHIVE, false));

    public static final DeferredBlock<MachineBlock> COMPONENT_BOX = BLOCKS.register("component_box",
            () -> new MachineBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.0f, 6.0f).sound(SoundType.METAL),
                    ModBlockEntities.COMPONENT_BOX, false));

    public static final DeferredBlock<ChargerBlock> CHARGER = BLOCKS.register("charger",
            () -> new ChargerBlock(machine()));

    public static final DeferredBlock<RadioBlock> RADIO_KIT = BLOCKS.register("radio_kit",
            () -> new RadioBlock(machine().noOcclusion().forceSolidOn(), RadioBeacons.Tier.RADIO));

    public static final DeferredBlock<RadioBlock> RADIO_BEACON = BLOCKS.register("radio_beacon",
            () -> new RadioBlock(machine().noOcclusion().forceSolidOn(), RadioBeacons.Tier.LARGE_RADIO));

    public static final DeferredBlock<RadioPostBlock> RADIO_POST = BLOCKS.register("radio_post",
            () -> new RadioPostBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0f, 6.0f)
                    .sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));

    // Titanium: the premium metal. Its ore sits deep, mostly in deepslate, and needs an iron pickaxe.
    public static final DeferredBlock<DropExperienceBlock> TITANIUM_ORE = BLOCKS.register("titanium_ore",
            () -> new DropExperienceBlock(ConstantInt.of(0),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE).strength(3.5f, 3.0f)));

    public static final DeferredBlock<DropExperienceBlock> DEEPSLATE_TITANIUM_ORE = BLOCKS.register("deepslate_titanium_ore",
            () -> new DropExperienceBlock(ConstantInt.of(0),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_IRON_ORE).strength(5.0f, 3.0f)));

    public static final DeferredBlock<Block> RAW_TITANIUM_BLOCK = BLOCKS.register("raw_titanium_block",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.TERRACOTTA_LIGHT_GRAY)));

    public static final DeferredBlock<Block> TITANIUM_BLOCK = BLOCKS.register("titanium_block",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).mapColor(MapColor.METAL).strength(6.0f, 8.0f)));

    public static final DeferredItem<BlockItem> TITANIUM_ORE_ITEM = ModItems.ITEMS.registerSimpleBlockItem(TITANIUM_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_TITANIUM_ORE_ITEM = ModItems.ITEMS.registerSimpleBlockItem(DEEPSLATE_TITANIUM_ORE);
    public static final DeferredItem<BlockItem> RAW_TITANIUM_BLOCK_ITEM = ModItems.ITEMS.registerSimpleBlockItem(RAW_TITANIUM_BLOCK);
    public static final DeferredItem<BlockItem> TITANIUM_BLOCK_ITEM = ModItems.ITEMS.registerSimpleBlockItem(TITANIUM_BLOCK);

    public static final DeferredItem<BlockItem> ROBOSURGEON_ITEM = ModItems.ITEMS.registerSimpleBlockItem(ROBOSURGEON);

    public static final DeferredItem<DoubleHighBlockItem> SURGERY_CHAMBER_ITEM = ModItems.ITEMS.register("surgery_chamber",
            () -> new DoubleHighBlockItem(SURGERY_CHAMBER.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> ENGINEERING_TABLE_ITEM = ModItems.ITEMS.registerSimpleBlockItem(ENGINEERING_TABLE);
    public static final DeferredItem<BlockItem> SCANNER_ITEM = ModItems.ITEMS.registerSimpleBlockItem(SCANNER);
    public static final DeferredItem<BlockItem> BLUEPRINT_ARCHIVE_ITEM = ModItems.ITEMS.registerSimpleBlockItem(BLUEPRINT_ARCHIVE);
    public static final DeferredItem<BlockItem> COMPONENT_BOX_ITEM = ModItems.ITEMS.register("component_box",
            () -> new BlockItem(COMPONENT_BOX.get(), new Item.Properties().stacksTo(1)));

    public static final DeferredItem<BlockItem> CHARGER_ITEM = ModItems.ITEMS.registerSimpleBlockItem(CHARGER);
    public static final DeferredItem<BlockItem> RADIO_KIT_ITEM = ModItems.ITEMS.registerSimpleBlockItem(RADIO_KIT);
    public static final DeferredItem<BlockItem> RADIO_BEACON_ITEM = ModItems.ITEMS.registerSimpleBlockItem(RADIO_BEACON);
    public static final DeferredItem<BlockItem> RADIO_POST_ITEM = ModItems.ITEMS.registerSimpleBlockItem(RADIO_POST);

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(5.0f, 6.0f)
                .sound(SoundType.METAL)
                .requiresCorrectToolForDrops();
    }

    private ModBlocks() {}
}
