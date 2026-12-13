package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.grapple.Grapple;
import com.benjaamonti.ripperdoc.grapple.MonowireHook;
import com.benjaamonti.ripperdoc.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Monowire controls: the monowire key fires or pulls back the line, jump lets go, and the mouse wheel
 * (or the optional reel keys) reels in and out while hanging.
 *
 * <p>Adapted from the client side of Yori3o's Grappling Hooks by yori3o (MIT).
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
public final class MonowireClient {
    private MonowireClient() {}

    /** Ticks the reel sound waits before playing again. */
    private static final int SOUND_TICKS = 20;

    private static boolean jumpWasDown;
    private static int soundCooldown;
    private static int scrollTicks;
    private static boolean scrollUp;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return;

        while (KeyBinds.MONOWIRE.consumeClick()) {
            if (mc.screen == null && (Grapple.canHold(player) || Grapple.state(player).hook != null)) {
                PacketDistributor.sendToServer(ModNetwork.Action.Kind.MONOWIRE_FIRE.payload());
            }
        }

        Grapple.State state = Grapple.state(player);
        if (soundCooldown > 0) soundCooldown--;
        boolean jumpDown = mc.options.keyJump.isDown();
        MonowireHook hook = Grapple.anchored(player);

        if (hook == null || !player.isAlive()) {
            state.climbingUp = false;
            scrollTicks = 0;
        } else if (jumpDown && !jumpWasDown && mc.screen == null) {
            PacketDistributor.sendToServer(ModNetwork.Action.Kind.MONOWIRE_RELEASE.payload());
            state.hook = null;
            state.climbingUp = false;
            scrollTicks = 0;
            if (state.jumpAllowed) {
                player.setDeltaMovement(Grapple.jumpImpulse(player.getLookAngle(), player.getDeltaMovement()));
            }
        } else {
            boolean up = KeyBinds.MONOWIRE_UP.isDown() || (scrollTicks > 0 && scrollUp);
            boolean down = KeyBinds.MONOWIRE_DOWN.isDown() || (scrollTicks > 0 && !scrollUp);
            if (up) {
                PacketDistributor.sendToServer(new ModNetwork.MonowireClimb(true, reelSound()));
            } else if (down) {
                PacketDistributor.sendToServer(new ModNetwork.MonowireClimb(false, reelSound()));
            }
            state.climbingUp = up;
            if (scrollTicks > 0) scrollTicks--;
        }
        jumpWasDown = jumpDown;
    }

    /** While hanging, the mouse wheel reels instead of changing the hotbar slot. */
    @SubscribeEvent
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || Grapple.anchored(mc.player) == null) return;
        double delta = event.getScrollDeltaY();
        if (delta == 0) return;
        event.setCanceled(true);
        boolean up = delta > 0;
        if (up != scrollUp) scrollTicks = 0;
        scrollUp = up;
        scrollTicks = Math.min(40, scrollTicks + (int) Math.ceil(Math.abs(delta) * 3));
    }

    private static boolean reelSound() {
        if (soundCooldown > 0) return false;
        soundCooldown = SOUND_TICKS;
        return true;
    }
}
