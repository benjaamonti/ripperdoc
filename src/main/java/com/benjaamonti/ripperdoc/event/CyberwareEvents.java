package com.benjaamonti.ripperdoc.event;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.command.RipperdocCommand;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.item.FieldManualItem;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class CyberwareEvents {
    private CyberwareEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0) {
            CyberwareManager.tickSecond(player);
            com.benjaamonti.ripperdoc.borg.FullBorg.tickSecond(player);
        }
    }

    // Attribute bonuses are transient, so they're reapplied whenever the player entity is (re)created.

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CyberwareManager.refresh(player);
            FieldManualItem.giveOnFirstJoin(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CyberwareManager.refresh(player);
            // Leaving the End also counts as a respawn, but it isn't a death.
            if (!event.isEndConquered()) CyberwareManager.startEmergencyPower(player);
        }
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) CyberwareManager.refresh(player);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        RipperdocCommand.register(event.getDispatcher(), event.getBuildContext());
    }
}
