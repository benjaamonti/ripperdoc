package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.surgery.RobosurgeonBlock;
import com.benjaamonti.ripperdoc.surgery.SurgeryChamberBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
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

    public static final DeferredItem<BlockItem> ROBOSURGEON_ITEM = ModItems.ITEMS.registerSimpleBlockItem(ROBOSURGEON);

    public static final DeferredItem<DoubleHighBlockItem> SURGERY_CHAMBER_ITEM = ModItems.ITEMS.register("surgery_chamber",
            () -> new DoubleHighBlockItem(SURGERY_CHAMBER.get(), new Item.Properties()));

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(5.0f, 6.0f)
                .sound(SoundType.METAL)
                .requiresCorrectToolForDrops();
    }

    private ModBlocks() {}
}
