package com.benjaamonti.ripperdoc.implant;

import com.benjaamonti.ripperdoc.registry.ModDataComponents;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.item.ItemStack;

/**
 * Recharge timers for implant abilities. They're kept on the installed implant, so they last
 * through relogging, respawning and server restarts, and stay with the implant if it comes out.
 */
public final class Cooldowns {
    private Cooldowns() {}

    /** Game time when the ability can be used again, or {@link Long#MIN_VALUE} if it's ready. */
    public static long readyAt(ItemStack implant, String ability) {
        Map<String, Long> cooldowns = implant.get(ModDataComponents.COOLDOWNS.get());
        return cooldowns == null ? Long.MIN_VALUE : cooldowns.getOrDefault(ability, Long.MIN_VALUE);
    }

    public static boolean isReady(ItemStack implant, String ability, long now) {
        return now >= readyAt(implant, ability);
    }

    /** Starts a cooldown, dropping the ones that are already over. */
    public static void start(ItemStack implant, String ability, long now, long ticks) {
        Map<String, Long> cooldowns = new HashMap<>(implant.getOrDefault(ModDataComponents.COOLDOWNS.get(), Map.of()));
        cooldowns.values().removeIf(readyAt -> readyAt <= now);
        cooldowns.put(ability, now + ticks);
        implant.set(ModDataComponents.COOLDOWNS.get(), Map.copyOf(cooldowns));
    }

    /** Ends every cooldown on the implant. */
    public static void reset(ItemStack implant) {
        implant.remove(ModDataComponents.COOLDOWNS.get());
    }
}
