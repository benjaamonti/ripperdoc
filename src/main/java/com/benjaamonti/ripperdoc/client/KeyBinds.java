package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.network.ModNetwork;
import com.benjaamonti.ripperdoc.registry.ModItems;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;

/** The cyberware menu key (R, like the original), the monowire (G), the arm cannon (V, B), netrunning (H), the Sandevistan (Z), plus optional keys for zoom, crafting, reeling and the HUD editor. */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
public final class KeyBinds {
    //? if >=26.3 {
    /*public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(Ripperdoc.id("ripperdoc"));
    *///?} else {
    public static final String CATEGORY = "key.categories.ripperdoc";
    //?}
    public static final KeyMapping MENU = new KeyMapping("key.ripperdoc.menu", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, InputConstants.KEY_R, CATEGORY);
    public static final KeyMapping ZOOM = new KeyMapping("key.ripperdoc.zoom", KeyConflictContext.IN_GAME,
            InputConstants.UNKNOWN, CATEGORY);
    public static final KeyMapping CRAFTING = new KeyMapping("key.ripperdoc.crafting", KeyConflictContext.IN_GAME,
            InputConstants.UNKNOWN, CATEGORY);

    public static final KeyMapping MONOWIRE = new KeyMapping("key.ripperdoc.monowire", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, InputConstants.KEY_G, CATEGORY);
    public static final KeyMapping MONOWIRE_UP = new KeyMapping("key.ripperdoc.monowire_up", KeyConflictContext.IN_GAME,
            InputConstants.UNKNOWN, CATEGORY);
    public static final KeyMapping MONOWIRE_DOWN = new KeyMapping("key.ripperdoc.monowire_down", KeyConflictContext.IN_GAME,
            InputConstants.UNKNOWN, CATEGORY);

    public static final KeyMapping ARM_CANNON_MAGAZINE = new KeyMapping("key.ripperdoc.arm_cannon_magazine", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, InputConstants.KEY_V, CATEGORY);
    public static final KeyMapping ARM_CANNON_CYCLE = new KeyMapping("key.ripperdoc.arm_cannon_cycle", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, InputConstants.KEY_B, CATEGORY);

    public static final KeyMapping NETRUN = new KeyMapping("key.ripperdoc.netrun", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, InputConstants.KEY_H, CATEGORY);

    public static final KeyMapping SANDEVISTAN = new KeyMapping("key.ripperdoc.sandevistan", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, InputConstants.KEY_Z, CATEGORY);

    public static final KeyMapping HUD_EDITOR = new KeyMapping("key.ripperdoc.hud_editor", KeyConflictContext.IN_GAME,
            InputConstants.UNKNOWN, CATEGORY);

    private KeyBinds() {}

    @EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
    public static final class Registration {
        private Registration() {}

        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            //? if >=26.3 {
            /*event.registerCategory(CATEGORY);
            *///?}
            event.register(MENU);
            event.register(ZOOM);
            event.register(CRAFTING);
            event.register(MONOWIRE);
            event.register(MONOWIRE_UP);
            event.register(MONOWIRE_DOWN);
            event.register(ARM_CANNON_MAGAZINE);
            event.register(ARM_CANNON_CYCLE);
            event.register(NETRUN);
            event.register(SANDEVISTAN);
            event.register(HUD_EDITOR);
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return;

        Zoom.tick(player);
        TargetingOverlay.tick(player);
        HudNotifications.tick(player);
        NetrunClient.tick(player);
        BiomonitorHud.tick(player);
        NavigationHud.tick(player);

        while (MENU.consumeClick()) {
            if (mc.screen != null) continue;
            if (CyberwareMenuScreen.hasOptions(player)) {
                mc.setScreen(new CyberwareMenuScreen(true));
            } else {
                player.displayClientMessage(Component.translatable("ripperdoc.menu.empty"), true);
            }
        }
        while (ZOOM.consumeClick()) {
            if (Zoom.available(player)) {
                Zoom.cycle(Screen.hasShiftDown());
                player.displayClientMessage(Zoom.label(), true);
            }
        }
        while (HUD_EDITOR.consumeClick()) {
            if (mc.screen == null) mc.setScreen(new HudEditorScreen(null));
        }
        while (SANDEVISTAN.consumeClick()) {
            if (Implants.isActive(player, ModItems.SANDEVISTAN)) {
                PacketDistributor.sendToServer(ModNetwork.Action.Kind.SANDEVISTAN_TOGGLE.payload());
            }
        }
        while (CRAFTING.consumeClick()) {
            if (Implants.isActive(player, ModItems.FINE_MANIPULATORS)) {
                PacketDistributor.sendToServer(ModNetwork.Action.Kind.OPEN_CRAFTING.payload());
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        Zoom.reset();
        TargetingOverlay.clear();
        HudNotifications.clear();
        NetrunClient.clear();
        BiomonitorHud.clear();
        NavigationHud.clear();
    }
}
