package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cannon.ArmCannonMenu;
import com.benjaamonti.ripperdoc.fabrication.EngineeringTableMenu;
import com.benjaamonti.ripperdoc.fabrication.ScannerMenu;
import com.benjaamonti.ripperdoc.fabrication.StorageMenu;
import com.benjaamonti.ripperdoc.surgery.SurgeryMenu;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Ripperdoc.MOD_ID);

    public static final Supplier<MenuType<SurgeryMenu>> SURGERY = MENUS.register("surgery",
            () -> IMenuTypeExtension.create(SurgeryMenu::new));

    public static final Supplier<MenuType<EngineeringTableMenu>> ENGINEERING_TABLE = MENUS.register("engineering_table",
            () -> IMenuTypeExtension.create(EngineeringTableMenu::new));

    public static final Supplier<MenuType<ScannerMenu>> SCANNER = MENUS.register("scanner",
            () -> IMenuTypeExtension.create(ScannerMenu::new));

    public static final Supplier<MenuType<StorageMenu>> STORAGE = MENUS.register("storage",
            () -> IMenuTypeExtension.create(StorageMenu::new));

    public static final Supplier<MenuType<com.benjaamonti.ripperdoc.machine.CombustionGeneratorMenu>> COMBUSTION_GENERATOR = MENUS.register("combustion_generator",
            () -> IMenuTypeExtension.create(com.benjaamonti.ripperdoc.machine.CombustionGeneratorMenu::new));

    public static final Supplier<MenuType<com.benjaamonti.ripperdoc.machine.ScrapperMenu>> SCRAPPER = MENUS.register("scrapper",
            () -> IMenuTypeExtension.create(com.benjaamonti.ripperdoc.machine.ScrapperMenu::new));

    public static final Supplier<MenuType<ArmCannonMenu>> ARM_CANNON = MENUS.register("arm_cannon",
            () -> new MenuType<>(ArmCannonMenu::new, net.minecraft.world.flag.FeatureFlags.VANILLA_SET));

    public static final Supplier<MenuType<com.benjaamonti.ripperdoc.forge.IridiumForgeMenu>> IRIDIUM_FORGE = MENUS.register("iridium_forge",
            () -> new MenuType<>(com.benjaamonti.ripperdoc.forge.IridiumForgeMenu::new, net.minecraft.world.flag.FeatureFlags.VANILLA_SET));

    private ModMenus() {}
}
