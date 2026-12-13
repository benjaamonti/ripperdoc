package com.benjaamonti.ripperdoc.netrun;

import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Intrusion countermeasures: brain implants that slow quickhacks down, sometimes stop them, and
 * with black ICE burn the hacker who fails. Tier 0 is no ICE, then firewall, military ICE and black ICE.
 */
public final class Ice {
    public static final int NONE = 0, FIREWALL = 1, MILITARY = 2, BLACK = 3;

    /** Chance each tier stops a finished upload. */
    private static final float[] BLOCK_CHANCE = {0.0f, 0.15f, 0.30f, 0.45f};

    /** Damage black ICE does to a hacker it catches. */
    public static final float FEEDBACK_DAMAGE = 4.0f;

    private Ice() {}

    /** The working ICE tier of a player or implanted mob. */
    public static int tier(LivingEntity entity) {
        if (entity instanceof Player player) {
            if (Implants.isActive(player, ModItems.BLACK_ICE)) return BLACK;
            if (Implants.isActive(player, ModItems.MILITARY_ICE)) return MILITARY;
            if (Implants.isActive(player, ModItems.FIREWALL)) return FIREWALL;
            return NONE;
        }
        if (entity instanceof Chromed chromed) {
            int tier = NONE;
            for (ItemStack stack : chromed.implants()) {
                if (stack.is(ModItems.BLACK_ICE.get())) tier = Math.max(tier, BLACK);
                else if (stack.is(ModItems.MILITARY_ICE.get())) tier = Math.max(tier, MILITARY);
                else if (stack.is(ModItems.FIREWALL.get())) tier = Math.max(tier, FIREWALL);
            }
            return tier;
        }
        return NONE;
    }

    /** Each tier makes an upload take half again as long. */
    public static int uploadTicks(int baseTicks, int tier) {
        return baseTicks * (2 + tier) / 2;
    }

    /** True if ICE of this tier stops an upload, given a roll from 0 to 1. */
    public static boolean blocks(int tier, float roll) {
        return roll < BLOCK_CHANCE[Math.max(0, Math.min(tier, BLACK))];
    }

    /** Seconds a hacker gets to solve the breach puzzle. */
    public static int breachSeconds(int tier) {
        return 20 - 3 * Math.max(0, Math.min(tier, BLACK));
    }
}
