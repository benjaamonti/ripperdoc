package com.benjaamonti.ripperdoc;

import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModCreativeTabs;
import com.benjaamonti.ripperdoc.registry.ModItems;
import com.mojang.logging.LogUtils;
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
        ModItems.ITEMS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        ModAttachments.ATTACHMENTS.register(modBus);

        container.registerConfig(ModConfig.Type.SERVER, RipperdocConfig.SPEC);
    }
}
