package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.fabrication.MachineBlock;
import com.benjaamonti.ripperdoc.machine.ChargerBlock;
import com.benjaamonti.ripperdoc.machine.RadioBeacons;
import com.benjaamonti.ripperdoc.machine.RadioBlock;
import com.benjaamonti.ripperdoc.machine.RadioPostBlock;
import com.benjaamonti.ripperdoc.surgery.LegacyRobosurgeonBlock;
import com.benjaamonti.ripperdoc.surgery.SurgeryChamberBlock;
import net.minecraft.world.item.BlockItem;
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

    /** Only there so old worlds load: an old Robosurgeon empties itself and turns back into its item. */
    public static final DeferredBlock<LegacyRobosurgeonBlock> LEGACY_ROBOSURGEON = BLOCKS.register("robosurgeon",
            () -> new LegacyRobosurgeonBlock(machine().noLootTable()));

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

    /** Burns furnace fuel into Forge Energy for the charger, so no other mod is needed. */
    public static final DeferredBlock<com.benjaamonti.ripperdoc.machine.ScrapperBlock> SCRAPPER = BLOCKS.register("scrapper",
            () -> new com.benjaamonti.ripperdoc.machine.ScrapperBlock(machine()));

    public static final DeferredBlock<com.benjaamonti.ripperdoc.machine.CombustionGeneratorBlock> COMBUSTION_GENERATOR = BLOCKS.register("combustion_generator",
            () -> new com.benjaamonti.ripperdoc.machine.CombustionGeneratorBlock(machine()
                    .lightLevel(state -> state.getValue(com.benjaamonti.ripperdoc.machine.CombustionGeneratorBlock.LIT) ? 13 : 0)));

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

    // Iridium: rarer than netherite. Only in the deepest deepslate and on the End's outer islands.
    public static final DeferredBlock<Block> DEEPSLATE_IRIDIUM_ORE = BLOCKS.register("deepslate_iridium_ore",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_DIAMOND_ORE).strength(25.0f, 1200.0f)));

    public static final DeferredBlock<Block> END_IRIDIUM_ORE = BLOCKS.register("end_iridium_ore",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.END_STONE).strength(25.0f, 1200.0f)
                    .requiresCorrectToolForDrops()));

    public static final DeferredBlock<Block> IRIDIUM_BLOCK = BLOCKS.register("iridium_block",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.NETHERITE_BLOCK).mapColor(MapColor.COLOR_LIGHT_GRAY)));

    public static final DeferredBlock<com.benjaamonti.ripperdoc.forge.IridiumForgeBlock> IRIDIUM_FORGE = BLOCKS.register("iridium_forge",
            () -> new com.benjaamonti.ripperdoc.forge.IridiumForgeBlock(machine().strength(50.0f, 1200.0f)));

    public static final DeferredItem<BlockItem> DEEPSLATE_IRIDIUM_ORE_ITEM = ModItems.ITEMS.register("deepslate_iridium_ore",
            () -> new BlockItem(DEEPSLATE_IRIDIUM_ORE.get(), new Item.Properties().fireResistant()));
    public static final DeferredItem<BlockItem> END_IRIDIUM_ORE_ITEM = ModItems.ITEMS.register("end_iridium_ore",
            () -> new BlockItem(END_IRIDIUM_ORE.get(), new Item.Properties().fireResistant()));
    public static final DeferredItem<BlockItem> IRIDIUM_BLOCK_ITEM = ModItems.ITEMS.register("iridium_block",
            () -> new BlockItem(IRIDIUM_BLOCK.get(), new Item.Properties().fireResistant()));
    public static final DeferredItem<BlockItem> IRIDIUM_FORGE_ITEM = ModItems.ITEMS.register("iridium_forge",
            () -> new BlockItem(IRIDIUM_FORGE.get(), new Item.Properties().fireResistant().rarity(net.minecraft.world.item.Rarity.UNCOMMON)));

    public static final DeferredItem<BlockItem> TITANIUM_ORE_ITEM = ModItems.ITEMS.registerSimpleBlockItem(TITANIUM_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_TITANIUM_ORE_ITEM = ModItems.ITEMS.registerSimpleBlockItem(DEEPSLATE_TITANIUM_ORE);
    public static final DeferredItem<BlockItem> RAW_TITANIUM_BLOCK_ITEM = ModItems.ITEMS.registerSimpleBlockItem(RAW_TITANIUM_BLOCK);
    public static final DeferredItem<BlockItem> TITANIUM_BLOCK_ITEM = ModItems.ITEMS.registerSimpleBlockItem(TITANIUM_BLOCK);

    /** The robot that runs the Surgery Chamber. Found in Nether fortresses, and crafted into the chamber. */
    public static final DeferredItem<Item> ROBOSURGEON_ITEM = ModItems.ITEMS.registerSimpleItem("robosurgeon", new Item.Properties());

    public static final DeferredItem<BlockItem> SURGERY_CHAMBER_ITEM = ModItems.ITEMS.register("surgery_chamber",
            () -> new BlockItem(SURGERY_CHAMBER.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> ENGINEERING_TABLE_ITEM = ModItems.ITEMS.registerSimpleBlockItem(ENGINEERING_TABLE);
    public static final DeferredItem<BlockItem> SCANNER_ITEM = ModItems.ITEMS.registerSimpleBlockItem(SCANNER);
    public static final DeferredItem<BlockItem> BLUEPRINT_ARCHIVE_ITEM = ModItems.ITEMS.registerSimpleBlockItem(BLUEPRINT_ARCHIVE);
    public static final DeferredItem<BlockItem> COMPONENT_BOX_ITEM = ModItems.ITEMS.register("component_box",
            () -> new BlockItem(COMPONENT_BOX.get(), new Item.Properties().stacksTo(1)));

    public static final DeferredItem<BlockItem> CHARGER_ITEM = ModItems.ITEMS.registerSimpleBlockItem(CHARGER);
    public static final DeferredItem<BlockItem> SCRAPPER_ITEM = ModItems.ITEMS.registerSimpleBlockItem(SCRAPPER);
    public static final DeferredItem<BlockItem> COMBUSTION_GENERATOR_ITEM = ModItems.ITEMS.registerSimpleBlockItem(COMBUSTION_GENERATOR);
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
