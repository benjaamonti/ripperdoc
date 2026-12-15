package com.benjaamonti.ripperdoc.implant;

import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.registry.ModDamageTypes;
import com.benjaamonti.ripperdoc.registry.ModEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;

/**
 * Effects that run once per second for an installed implant. Referenced from the item definitions.
 */
public final class ImplantTickers {
    private ImplantTickers() {}

    /** Night vision lasts this long and is topped up before it starts flickering. */
    private static final int NIGHT_VISION_TICKS = 300;
    private static final int NIGHT_VISION_REFRESH_BELOW = 220;

    public static void cybereyes(ServerPlayer player, ItemStack stack, boolean active) {
        if (active) player.removeEffect(MobEffects.BLINDNESS);
    }

    /** Monovision and multioptics filter out darkness as well as blindness. */
    public static void optics(ServerPlayer player, ItemStack stack, boolean active) {
        if (!active) return;
        player.removeEffect(MobEffects.BLINDNESS);
        player.removeEffect(MobEffects.DARKNESS);
    }

    public static void nightVision(ServerPlayer player, ItemStack stack, boolean active) {
        if (!active || !CyberwareManager.data(player).isActive(stack)) return;
        MobEffectInstance current = player.getEffect(MobEffects.NIGHT_VISION);
        if (current == null || current.getDuration() < NIGHT_VISION_REFRESH_BELOW) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, NIGHT_VISION_TICKS, 0, true, false, false));
        }
    }

    /** A linear frame without power is dead weight. */
    public static void linearFrame(ServerPlayer player, ItemStack stack, boolean active) {
        if (active) return;
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0, true, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0, true, false, true));
    }

    public static void cyberheart(ServerPlayer player, ItemStack stack, boolean active) {
        if (active) player.removeEffect(MobEffects.WEAKNESS);
    }

    /** Heals half a heart every two seconds while health is above 80% but not full. */
    public static void platelets(ServerPlayer player, ItemStack stack, boolean active) {
        ImplantState state = Implants.state(player);
        float health = player.getHealth();
        float max = player.getMaxHealth();
        if (!active || health < max * 0.8f || health >= max) {
            state.plateletSeconds = 0;
            return;
        }
        if (++state.plateletSeconds >= 2) {
            state.plateletSeconds = 0;
            player.heal(1.0f);
        }
    }

    /** Heals the last hit taken, five seconds after it landed. */
    public static void stemCells(ServerPlayer player, ItemStack stack, boolean active) {
        ImplantState state = Implants.state(player);
        if (!active || state.stemCellDamage <= 0) return;
        if (player.level().getGameTime() - state.stemCellHurtTime >= 100) {
            player.heal(state.stemCellDamage);
            state.stemCellDamage = 0;
        }
    }

    // ---- Metabolic generator ----

    /** Energy a second while there's food to burn. */
    public static final int METABOLIC_OUTPUT = 40;
    /** Energy a second on an empty stomach: a trickle, so a starving body isn't left with nothing. */
    public static final int METABOLIC_STARVING_OUTPUT = 4;
    /** Energy the body gets out of one point of food (or saturation). */
    public static final int METABOLIC_ENERGY_PER_FOOD = 2000;

    public static int metabolicProduction(Player player, ItemStack stack) {
        return player.getFoodData().getFoodLevel() <= 0 ? METABOLIC_STARVING_OUTPUT : METABOLIC_OUTPUT;
    }

    /**
     * Burns food for the energy the body actually took from the generator in the last second, like hunger does for
     * running and fighting: saturation first, then the food bar. What had nowhere to go costs nothing, and the free
     * sources (sunlight, turbines) are counted as used first.
     */
    public static void metabolic(ServerPlayer player, ItemStack stack, boolean active) {
        if (!active || player.getAbilities().invulnerable) return;
        int given = metabolicProduction(player, stack);
        if (given < METABOLIC_OUTPUT) return;
        int used = Math.max(0, given - Implants.state(player).lastWastedEnergy);
        if (used > 0) player.causeFoodExhaustion(used * 4.0f / METABOLIC_ENERGY_PER_FOOD);
    }

    // ---- Others ----

    /** Lets health dropping back above the threshold recharge the adrenaline pump. */
    public static void adrenaline(ServerPlayer player, ItemStack stack, boolean active) {
        if (player.getHealth() >= OrganEffects.ADRENALINE_BELOW) Implants.state(player).adrenalineSpent = false;
    }

    public static boolean inSunlight(Player player, ItemStack stack) {
        BlockPos head = BlockPos.containing(player.getEyePosition());
        return player.level().isDay() && !player.level().isRaining() && player.level().canSeeSky(head);
    }

    /** Without power, the suppressed immune system turns on the body. */
    public static void immunosuppressant(ServerPlayer player, ItemStack stack, boolean active) {
        if (active || player.getAbilities().invulnerable || player.hasEffect(ModEffects.NEUROPOZYNE)
                || com.benjaamonti.ripperdoc.cyberware.CyberwareManager.data(player).isBorg()) return;
        if ((player.tickCount / 20) % 5 == 0) {
            player.hurt(ModDamageTypes.rejection(player.level()), 2.0f);
        }
    }
}
