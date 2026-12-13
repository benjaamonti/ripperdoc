package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.fabrication.BlueprintItem;
import com.benjaamonti.ripperdoc.fabrication.Components;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = Ripperdoc.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Ripperdoc.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.ripperdoc"))
                    .withTabsBefore(CreativeModeTabs.COMBAT)
                    .icon(() -> ModItems.TAB_ICON.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        ModItems.ITEMS.getEntries().stream()
                                .filter(item -> item != ModItems.TAB_ICON)
                                .forEach(item -> output.accept(item.get()));
                        Components.blueprintable().forEach(item -> output.accept(BlueprintItem.of(item)));
                    })
                    .build());

    /** Titanium and iridium also show up next to the vanilla ores and ingots. */
    @SubscribeEvent
    public static void addToVanillaTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            event.accept(ModBlocks.TITANIUM_ORE_ITEM.get());
            event.accept(ModBlocks.DEEPSLATE_TITANIUM_ORE_ITEM.get());
            event.accept(ModBlocks.RAW_TITANIUM_BLOCK_ITEM.get());
            event.accept(ModBlocks.DEEPSLATE_IRIDIUM_ORE_ITEM.get());
            event.accept(ModBlocks.END_IRIDIUM_ORE_ITEM.get());
        } else if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(ModBlocks.TITANIUM_BLOCK_ITEM.get());
            event.accept(ModBlocks.IRIDIUM_BLOCK_ITEM.get());
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.RAW_TITANIUM.get());
            event.accept(ModItems.TITANIUM_INGOT.get());
            event.accept(ModItems.IRIDIUM_SCRAP.get());
            event.accept(ModItems.IRIDIUM_INGOT.get());
        }
    }

    private ModCreativeTabs() {}
}
