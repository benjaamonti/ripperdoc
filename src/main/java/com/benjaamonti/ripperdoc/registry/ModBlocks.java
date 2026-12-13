package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.fabrication.MachineBlock;
import com.benjaamonti.ripperdoc.machine.ChargerBlock;
import com.benjaamonti.ripperdoc.machine.RadioBeacons;
import com.benjaamonti.ripperdoc.machine.RadioBlock;
import com.benjaamonti.ripperdoc.machine.RadioItem;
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
    public static final DeferredBlock<LegacyRobosurgeonBlock> LEGACY_ROBOSURGEON = block("robosurgeon",
            LegacyRobosurgeonBlock::new, () -> machine().noLootTable());

    public static final DeferredBlock<SurgeryChamberBlock> SURGERY_CHAMBER = block("surgery_chamber",
            SurgeryChamberBlock::new, () -> machine().noOcclusion().pushReaction(PushReaction.BLOCK));

    public static final DeferredBlock<MachineBlock> ENGINEERING_TABLE = block("engineering_table",
            p -> new MachineBlock(p, ModBlockEntities.ENGINEERING_TABLE, true), () -> machine().noOcclusion());

    public static final DeferredBlock<MachineBlock> SCANNER = block("scanner",
            p -> new MachineBlock(p, ModBlockEntities.SCANNER, true), () -> machine());

    public static final DeferredBlock<MachineBlock> BLUEPRINT_ARCHIVE = block("blueprint_archive",
            p -> new MachineBlock(p, ModBlockEntities.BLUEPRINT_ARCHIVE, false), () -> machine());

    public static final DeferredBlock<MachineBlock> COMPONENT_BOX = block("component_box",
            p -> new MachineBlock(p, ModBlockEntities.COMPONENT_BOX, false),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.0f, 6.0f).sound(SoundType.METAL));

    public static final DeferredBlock<ChargerBlock> CHARGER = block("charger",
            ChargerBlock::new, () -> machine());

    /** Burns furnace fuel into Forge Energy for the charger, so no other mod is needed. */
    public static final DeferredBlock<com.benjaamonti.ripperdoc.machine.ScrapperBlock> SCRAPPER = block("scrapper",
            com.benjaamonti.ripperdoc.machine.ScrapperBlock::new, () -> machine());

    public static final DeferredBlock<com.benjaamonti.ripperdoc.machine.CombustionGeneratorBlock> COMBUSTION_GENERATOR = block("combustion_generator",
            com.benjaamonti.ripperdoc.machine.CombustionGeneratorBlock::new, () -> machine()
                    .lightLevel(state -> state.getValue(com.benjaamonti.ripperdoc.machine.CombustionGeneratorBlock.LIT) ? 13 : 0));

    public static final DeferredBlock<RadioBlock> RADIO_KIT = block("radio_kit",
            p -> new RadioBlock(p, RadioBeacons.Tier.RADIO), () -> machine().noOcclusion().forceSolidOn());

    public static final DeferredBlock<RadioBlock> RADIO_BEACON = block("radio_beacon",
            p -> new RadioBlock(p, RadioBeacons.Tier.LARGE_RADIO), () -> machine().noOcclusion().forceSolidOn());

    public static final DeferredBlock<RadioPostBlock> RADIO_POST = block("radio_post",
            RadioPostBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0f, 6.0f)
                    .sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());

    // Titanium: the premium metal. Its ore sits deep, mostly in deepslate, and needs an iron pickaxe.
    public static final DeferredBlock<DropExperienceBlock> TITANIUM_ORE = block("titanium_ore",
            p -> new DropExperienceBlock(ConstantInt.of(0), p),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE).strength(3.5f, 3.0f));

    public static final DeferredBlock<DropExperienceBlock> DEEPSLATE_TITANIUM_ORE = block("deepslate_titanium_ore",
            p -> new DropExperienceBlock(ConstantInt.of(0), p),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_IRON_ORE).strength(5.0f, 3.0f));

    public static final DeferredBlock<Block> RAW_TITANIUM_BLOCK = block("raw_titanium_block",
            Block::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.TERRACOTTA_LIGHT_GRAY));

    public static final DeferredBlock<Block> TITANIUM_BLOCK = block("titanium_block",
            Block::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).mapColor(MapColor.METAL).strength(6.0f, 8.0f));

    // Iridium: rarer than netherite. Only in the deepest deepslate and on the End's outer islands.
    public static final DeferredBlock<Block> DEEPSLATE_IRIDIUM_ORE = block("deepslate_iridium_ore",
            Block::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_DIAMOND_ORE).strength(25.0f, 1200.0f));

    public static final DeferredBlock<Block> END_IRIDIUM_ORE = block("end_iridium_ore",
            Block::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.END_STONE).strength(25.0f, 1200.0f)
                    .requiresCorrectToolForDrops());

    public static final DeferredBlock<Block> IRIDIUM_BLOCK = block("iridium_block",
            Block::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.NETHERITE_BLOCK).mapColor(MapColor.COLOR_LIGHT_GRAY));

    public static final DeferredBlock<com.benjaamonti.ripperdoc.forge.IridiumForgeBlock> IRIDIUM_FORGE = block("iridium_forge",
            com.benjaamonti.ripperdoc.forge.IridiumForgeBlock::new, () -> machine().strength(50.0f, 1200.0f));

    public static final DeferredItem<BlockItem> DEEPSLATE_IRIDIUM_ORE_ITEM = blockItem(DEEPSLATE_IRIDIUM_ORE, p -> p.fireResistant());
    public static final DeferredItem<BlockItem> END_IRIDIUM_ORE_ITEM = blockItem(END_IRIDIUM_ORE, p -> p.fireResistant());
    public static final DeferredItem<BlockItem> IRIDIUM_BLOCK_ITEM = blockItem(IRIDIUM_BLOCK, p -> p.fireResistant());
    public static final DeferredItem<BlockItem> IRIDIUM_FORGE_ITEM = blockItem(IRIDIUM_FORGE,
            p -> p.fireResistant().rarity(net.minecraft.world.item.Rarity.UNCOMMON));

    public static final DeferredItem<BlockItem> TITANIUM_ORE_ITEM = ModItems.ITEMS.registerSimpleBlockItem(TITANIUM_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_TITANIUM_ORE_ITEM = ModItems.ITEMS.registerSimpleBlockItem(DEEPSLATE_TITANIUM_ORE);
    public static final DeferredItem<BlockItem> RAW_TITANIUM_BLOCK_ITEM = ModItems.ITEMS.registerSimpleBlockItem(RAW_TITANIUM_BLOCK);
    public static final DeferredItem<BlockItem> TITANIUM_BLOCK_ITEM = ModItems.ITEMS.registerSimpleBlockItem(TITANIUM_BLOCK);

    /** The robot that runs the Surgery Chamber. Found in Nether fortresses, and crafted into the chamber. */
    public static final DeferredItem<Item> ROBOSURGEON_ITEM = ModItems.ITEMS.registerSimpleItem("robosurgeon");

    public static final DeferredItem<BlockItem> SURGERY_CHAMBER_ITEM = ModItems.ITEMS.registerSimpleBlockItem(SURGERY_CHAMBER);

    public static final DeferredItem<BlockItem> ENGINEERING_TABLE_ITEM = ModItems.ITEMS.registerSimpleBlockItem(ENGINEERING_TABLE);
    public static final DeferredItem<BlockItem> SCANNER_ITEM = ModItems.ITEMS.registerSimpleBlockItem(SCANNER);
    public static final DeferredItem<BlockItem> BLUEPRINT_ARCHIVE_ITEM = ModItems.ITEMS.registerSimpleBlockItem(BLUEPRINT_ARCHIVE);
    public static final DeferredItem<BlockItem> COMPONENT_BOX_ITEM = blockItem(COMPONENT_BOX, p -> p.stacksTo(1));

    public static final DeferredItem<BlockItem> CHARGER_ITEM = ModItems.ITEMS.registerSimpleBlockItem(CHARGER);
    public static final DeferredItem<BlockItem> SCRAPPER_ITEM = ModItems.ITEMS.registerSimpleBlockItem(SCRAPPER);
    public static final DeferredItem<BlockItem> COMBUSTION_GENERATOR_ITEM = ModItems.ITEMS.registerSimpleBlockItem(COMBUSTION_GENERATOR);
    public static final DeferredItem<RadioItem> RADIO_KIT_ITEM = radioItem(RADIO_KIT);
    public static final DeferredItem<RadioItem> RADIO_BEACON_ITEM = radioItem(RADIO_BEACON);
    public static final DeferredItem<BlockItem> RADIO_POST_ITEM = ModItems.ITEMS.registerSimpleBlockItem(RADIO_POST);

    /** Registers a block built from its properties, so the registry can give the properties the block's id. */
    private static <B extends Block> DeferredBlock<B> block(String name, java.util.function.Function<BlockBehaviour.Properties, ? extends B> factory,
                                                           java.util.function.Supplier<BlockBehaviour.Properties> properties) {
        //? if >=26.3 {
        /*return BLOCKS.registerBlock(name, factory, properties);
        *///?} else {
        return BLOCKS.registerBlock(name, factory, properties.get());
        //?}
    }

    private static DeferredItem<BlockItem> blockItem(DeferredBlock<?> block, java.util.function.UnaryOperator<Item.Properties> properties) {
        //? if >=26.3 {
        /*return ModItems.ITEMS.registerSimpleBlockItem(block, properties);
        *///?} else {
        return ModItems.ITEMS.registerSimpleBlockItem(block, properties.apply(new Item.Properties()));
        //?}
    }

    private static DeferredItem<RadioItem> radioItem(DeferredBlock<RadioBlock> block) {
        //? if >=26.3 {
        /*return ModItems.ITEMS.registerItem(block.getId().getPath(), p -> new RadioItem(block.get(), p), p -> p.useBlockDescriptionPrefix());
        *///?} else {
        return ModItems.ITEMS.registerItem(block.getId().getPath(), p -> new RadioItem(block.get(), p), new Item.Properties());
        //?}
    }

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(5.0f, 6.0f)
                .sound(SoundType.METAL)
                .requiresCorrectToolForDrops();
    }

    private ModBlocks() {}
}
