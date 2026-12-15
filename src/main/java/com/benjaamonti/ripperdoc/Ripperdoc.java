package com.benjaamonti.ripperdoc;

import com.benjaamonti.ripperdoc.registry.ModArmorMaterials;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModBlockEntities;
import com.benjaamonti.ripperdoc.registry.ModBlocks;
import com.benjaamonti.ripperdoc.registry.ModCreativeTabs;
import com.benjaamonti.ripperdoc.registry.ModDataComponents;
import com.benjaamonti.ripperdoc.registry.ModEffects;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import com.benjaamonti.ripperdoc.registry.ModItems;
import com.benjaamonti.ripperdoc.registry.ModMenus;
import com.benjaamonti.ripperdoc.registry.ModRecipes;
import com.benjaamonti.ripperdoc.registry.ModSounds;
import com.benjaamonti.ripperdoc.registry.ModStructures;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(Ripperdoc.MOD_ID)
public final class Ripperdoc {
    public static final String MOD_ID = "ripperdoc";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Ripperdoc(IEventBus modBus, ModContainer container) {
        ModBlocks.BLOCKS.register(modBus);
        ModArmorMaterials.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        ModAttachments.ATTACHMENTS.register(modBus);
        ModDataComponents.COMPONENTS.register(modBus);
        ModEffects.EFFECTS.register(modBus);
        com.benjaamonti.ripperdoc.registry.ModPotions.POTIONS.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        ModRecipes.TYPES.register(modBus);
        ModRecipes.SERIALIZERS.register(modBus);
        ModStructures.TYPES.register(modBus);
        ModStructures.PIECES.register(modBus);

        container.registerConfig(ModConfig.Type.SERVER, RipperdocConfig.SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, RipperdocClientConfig.SPEC);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
