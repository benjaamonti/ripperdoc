package com.benjaamonti.ripperdoc.cyberware;

import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.RipperdocConfig.PsychosisMode;
import com.benjaamonti.ripperdoc.registry.ModDamageTypes;
import com.benjaamonti.ripperdoc.registry.ModEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * The server side of cyberpsychosis. Level 1 is only hallucinations, which the client draws on its own.
 * Penalties start at level 2, and in FULL mode the last stage can end in a breakdown.
 */
public final class Psychosis {
    private Psychosis() {}

    public static PsychosisMode mode() {
        return RipperdocConfig.PSYCHOSIS_MODE.get();
    }

    /** Runs once a second for every player. */
    public static void apply(ServerPlayer player, CyberwareData data) {
        int level = data.psychosisLevel();
        if (level < 3) {
            data.setBreakdownSeconds(data.breakdownSeconds() - 2);
        }
        if (level <= 1 || mode() != PsychosisMode.FULL) return;
        // The borg trial brings its own, worse psychosis (see Trial), in place of this one.
        if (player.getData(com.benjaamonti.ripperdoc.registry.ModAttachments.BORG).stage()
                == com.benjaamonti.ripperdoc.borg.BorgState.Stage.TRIAL) return;
        if (CyberwareManager.isProtected(player) || player.hasEffect(ModEffects.NEUROPOZYNE)) return;
        RandomSource random = player.getRandom();

        float nauseaChance = level == 2 ? 0.04f : 0.08f;
        if (random.nextFloat() < nauseaChance && !player.hasEffect(MobEffects.CONFUSION)) {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0, true, true));
        }
        refreshEffect(player, MobEffects.WEAKNESS);
        refreshEffect(player, MobEffects.HUNGER);

        if (level >= 3) {
            refreshEffect(player, MobEffects.MOVEMENT_SLOWDOWN);
            refreshEffect(player, ModEffects.REJECTION);
            if (random.nextFloat() < 0.05f) {
                player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0, true, true));
            }
            int interval = RipperdocConfig.REJECTION_INTERVAL.getAsInt();
            if ((player.tickCount / 20) % interval == 0) {
                player.hurt(ModDamageTypes.rejection(player.level()), (float) RipperdocConfig.REJECTION_DAMAGE.getAsDouble());
            }
            breakDown(player, data);
        }
    }

    /** Counts towards a full breakdown at the last stage, when the server turned that on. */
    private static void breakDown(ServerPlayer player, CyberwareData data) {
        if (!RipperdocConfig.LAST_STAGE_DEATH.getAsBoolean() || !player.isAlive()) return;
        int limit = RipperdocConfig.LAST_STAGE_SECONDS.getAsInt();
        int seconds = data.breakdownSeconds() + 1;
        data.setBreakdownSeconds(seconds);
        if (seconds >= limit) {
            data.setBreakdownSeconds(0);
            player.hurt(ModDamageTypes.source(player.level(), ModDamageTypes.CYBERPSYCHOSIS), Float.MAX_VALUE);
            return;
        }
        int left = limit - seconds;
        if (seconds == limit / 2 || seconds == limit * 4 / 5 || (left <= 10 && left > 0)) {
            player.displayClientMessage(Component.translatable("ripperdoc.psychosis.breakdown", left)
                    .withStyle(ChatFormatting.DARK_RED), true);
        }
    }

    private static void refreshEffect(ServerPlayer player, Holder<MobEffect> effect) {
        player.addEffect(new MobEffectInstance(effect, 60, 0, true, true));
    }
}
