package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.registry.ModBlockEntities;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import com.benjaamonti.ripperdoc.registry.ModItems;
import com.benjaamonti.ripperdoc.registry.ModMenus;
import net.minecraft.resources.ResourceLocation;
//? if <26.3 {
import net.minecraft.util.FastColor;
//?}
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {}

    @SubscribeEvent
    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR,
                ResourceLocation.fromNamespaceAndPath(Ripperdoc.MOD_ID, "cyberware_status"),
                CyberwareHud::render);
        event.registerAbove(VanillaGuiLayers.FOOD_LEVEL, Ripperdoc.id("energy_level"), VitalsHud::renderEnergy);
        event.wrapLayer(VanillaGuiLayers.FOOD_LEVEL, VitalsHud::food);
        event.registerAbove(VanillaGuiLayers.CROSSHAIR, Ripperdoc.id("biomonitor"), BiomonitorHud::render);
        event.registerAbove(VanillaGuiLayers.CROSSHAIR, Ripperdoc.id("arm_weapon_cooldown"), ArmWeaponClient::renderCooldown);
        event.registerAbove(VanillaGuiLayers.HOTBAR, Ripperdoc.id("navigation_map"), NavigationHud::render);
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, Ripperdoc.id("sandevistan"), SandevistanClient::renderScreen);
        event.registerAboveAll(Ripperdoc.id("psychosis_glitch"), Hallucinations::render);
        event.registerAboveAll(Ripperdoc.id("full_borg"), BorgClient::render);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.CYBERZOMBIE.get(), CyberZombieRenderer::new);
        event.registerEntityRenderer(ModEntities.MONOWIRE_HOOK.get(), MonowireHookRenderer::new);
        event.registerEntityRenderer(ModEntities.MISSILE.get(), MissileRenderer::new);
        event.registerEntityRenderer(ModEntities.CYBER_SKELETON.get(), ImplantedMobRenderers.Skeleton::new);
        event.registerEntityRenderer(ModEntities.EMP_CREEPER.get(), ImplantedMobRenderers.Creeper::new);
        event.registerEntityRenderer(ModEntities.ELITE_PIGLIN_BRUTE.get(), ImplantedMobRenderers.Brute::new);
        event.registerEntityRenderer(ModEntities.CHROMED_WARDEN.get(), ImplantedMobRenderers.ChromedWardenRenderer::new);
        event.registerEntityRenderer(ModEntities.CYBER_HUSK.get(), ImplantedMobRenderers.CyberHusk::new);
        event.registerEntityRenderer(ModEntities.CYBER_DROWNED.get(), ImplantedMobRenderers.CyberDrowned::new);
        event.registerEntityRenderer(ModEntities.CHROMED_WITHER_SKELETON.get(), ImplantedMobRenderers.ChromedWitherSkeleton::new);
        event.registerEntityRenderer(ModEntities.BIOHACKER_WITCH.get(), ImplantedMobRenderers.BiohackerWitch::new);
        event.registerEntityRenderer(ModEntities.MANTIS_VINDICATOR.get(), ImplantedMobRenderers.MantisVindicator::new);
        event.registerEntityRenderer(ModEntities.NETRUNNER_EVOKER.get(), ImplantedMobRenderers.NetrunnerEvoker::new);
        event.registerEntityRenderer(ModEntities.DRONE_VEX.get(), ImplantedMobRenderers.DroneVex::new);
        event.registerEntityRenderer(ModEntities.CHROMED_HOGLIN.get(), ImplantedMobRenderers.ChromedHoglin::new);
        event.registerEntityRenderer(ModEntities.CHROMED_ZOGLIN.get(), ImplantedMobRenderers.ChromedZoglin::new);
        event.registerEntityRenderer(ModEntities.SCRAP_PIGLIN.get(), ImplantedMobRenderers.ScrapPiglin::new);
        event.registerEntityRenderer(ModEntities.CHROMED_ZOMBIFIED_PIGLIN.get(), ImplantedMobRenderers.ChromedZombifiedPiglin::new);
        event.registerEntityRenderer(ModEntities.CHROMED_POLAR_BEAR.get(), ImplantedMobRenderers.ChromedPolarBear::new);
        event.registerEntityRenderer(ModEntities.IRIDIUM_GOLEM.get(), ImplantedMobRenderers.IridiumGolem::new);
        event.registerEntityRenderer(ModEntities.RIPPERDOC.get(), RipperdocRenderer::new);
        event.registerEntityRenderer(ModEntities.CYBERPSYCHO.get(), CyberpsychoRenderer::new);
    }

    @SubscribeEvent
    public static void registerBlockEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.SURGERY_CHAMBER.get(), SurgeryChamberRenderer::new);
    }

    @SubscribeEvent
    //? if >=26.3 {
    /*public static void registerModels(ModelEvent.RegisterStandalone event) {
    *///?} else {
    public static void registerModels(ModelEvent.RegisterAdditional event) {
    //?}
        SurgeryChamberRenderer.registerModels(event);
    }

    //? if <26.3 {
    @SubscribeEvent
    public static void itemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> tint == 0
                        ? FastColor.ARGB32.opaque(DyedItemColor.getOrDefault(stack, ModItems.TRENCH_COAT_COLOR)) : -1,
                ModItems.TRENCH_COAT.get());
    }
    //?}

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.SURGERY.get(), SurgeryScreen::new);
        event.register(ModMenus.ENGINEERING_TABLE.get(), EngineeringTableScreen::new);
        event.register(ModMenus.SCANNER.get(), ScannerScreen::new);
        event.register(ModMenus.STORAGE.get(), StorageScreen::new);
        event.register(ModMenus.ARM_CANNON.get(), ArmCannonScreen::new);
        event.register(ModMenus.IRIDIUM_FORGE.get(), IridiumForgeScreen::new);
        event.register(ModMenus.COMBUSTION_GENERATOR.get(), CombustionGeneratorScreen::new);
        event.register(ModMenus.SCRAPPER.get(), ScrapperScreen::new);
    }
}
