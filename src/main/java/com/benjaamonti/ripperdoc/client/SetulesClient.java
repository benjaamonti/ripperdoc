package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.implant.SkinUpgrades;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Synthetic setules climbing for the local player, whose movement the client decides. */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
public final class SetulesClient {
    private SetulesClient() {}

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof LocalPlayer player) {
            //? if >=26.3 {
        /*SkinUpgrades.climb(player, player.zza > 0 || player.input.keyPresses.jump());
        *///?} else {
        SkinUpgrades.climb(player, player.zza > 0 || player.input.jumping);
        //?}
        }
    }
}
