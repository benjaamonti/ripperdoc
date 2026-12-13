package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.implant.SkinUpgrades;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Players cache their shown name, so the name tags above heads are refreshed when a faceplate changes. */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
public final class FaceplateClient {
    private FaceplateClient() {}

    private static final Map<UUID, String> SHOWN = new HashMap<>();

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            SHOWN.clear();
            return;
        }
        if (minecraft.level.getGameTime() % 10 != 0) return;
        for (Player player : minecraft.level.players()) {
            Component face = SkinUpgrades.faceName(player);
            String now = face == null ? "" : face.getString();
            String before = SHOWN.put(player.getUUID(), now);
            if (before != null && !before.equals(now)) player.refreshDisplayName();
        }
    }
}
