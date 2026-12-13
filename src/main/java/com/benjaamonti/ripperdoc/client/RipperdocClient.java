package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Client-only setup: the config screen in the mods list. */
@Mod(value = Ripperdoc.MOD_ID, dist = Dist.CLIENT)
public final class RipperdocClient {
    public RipperdocClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, RipperdocConfigScreen::new);
    }
}
