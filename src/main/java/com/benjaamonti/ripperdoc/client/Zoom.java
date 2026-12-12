package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/** The distance enhancer's zoom: off, then 2x, 5x and 12x, like the original. */
public final class Zoom {
    private static final double[] FACTORS = {1.0, 2.0, 5.0, 12.0};
    private static int level;

    private Zoom() {}

    public static boolean available(Player player) {
        return player != null && Implants.isActive(player, ModItems.DISTANCE_ENHANCER);
    }

    /** Steps to the next zoom level, or the previous one when going back. */
    public static void cycle(boolean back) {
        level = (level + (back ? FACTORS.length - 1 : 1)) % FACTORS.length;
    }

    public static Component label() {
        return Component.translatable("ripperdoc.menu.zoom", (int) FACTORS[level]);
    }

    /** How much to divide the field of view by right now. */
    public static double factor() {
        Minecraft mc = Minecraft.getInstance();
        if (level == 0 || !available(mc.player) || !mc.options.getCameraType().isFirstPerson()) return 1.0;
        return FACTORS[level];
    }

    static void tick(Player player) {
        if (!available(player)) level = 0;
    }

    static void reset() {
        level = 0;
    }
}
