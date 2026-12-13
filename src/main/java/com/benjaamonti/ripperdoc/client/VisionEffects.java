package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.RenderBlockScreenEffectEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Zoom and clear sight in water and lava. */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
public final class VisionEffects {
    private static final float WATER_FOG = 96f;
    private static final float LAVA_FOG = 8f;

    private VisionEffects() {}

    private static boolean seesThroughLiquid(Player player) {
        return player != null && Implants.isActive(player, ModItems.LIQUID_REFRACTION_CALIBRATOR);
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        //? if >=26.3 {
        /*double factor = Zoom.factor();
        if (factor > 1.0) event.setFOV((float) (event.getFOV() / factor));
        *///?} else {
        if (!event.usedConfiguredFov()) return;
        double factor = Zoom.factor();
        if (factor > 1.0) event.setFOV(event.getFOV() / factor);
        //?}
    }

    @SubscribeEvent
    public static void onTurn(CalculatePlayerTurnEvent event) {
        double factor = Zoom.factor();
        if (factor > 1.0) event.setMouseSensitivity(event.getMouseSensitivity() / Math.sqrt(factor));
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        if (!seesThroughLiquid(Minecraft.getInstance().player)) return;
        if (event.getType() == FogType.WATER) {
            event.setNearPlaneDistance(-8f);
            event.setFarPlaneDistance(Math.max(event.getFarPlaneDistance(), WATER_FOG));
            //? if <26.3 {
            event.setCanceled(true);
            //?}
        } else if (event.getType() == FogType.LAVA) {
            event.setNearPlaneDistance(0f);
            event.setFarPlaneDistance(Math.max(event.getFarPlaneDistance(), LAVA_FOG));
            //? if <26.3 {
            event.setCanceled(true);
            //?}
        }
    }

    @SubscribeEvent
    public static void onScreenEffect(RenderBlockScreenEffectEvent event) {
        if (event.getOverlayType() == RenderBlockScreenEffectEvent.OverlayType.WATER && seesThroughLiquid(event.getPlayer())) {
            //? if <26.3 {
            event.setCanceled(true);
            //?}
        }
    }
}
