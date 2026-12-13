package com.benjaamonti.ripperdoc.machine;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.registry.ModBlockEntities;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class MachineCapabilities {
    private MachineCapabilities() {}

    @SubscribeEvent
    public static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.CHARGER.get(), (charger, side) -> charger.energy());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.COMBUSTION_GENERATOR.get(),
                (generator, side) -> generator.energy());
        //? if >=26.3 {
        /*event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.COMBUSTION_GENERATOR.get(),
                (generator, side) -> generator.resources());
        event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.SCRAPPER.get(),
                (scrapper, side) -> scrapper.resources());
        *///?} else {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.COMBUSTION_GENERATOR.get(),
                (generator, side) -> generator.automation());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.SCRAPPER.get(),
                (scrapper, side) -> scrapper.automation());
        //?}
    }
}
