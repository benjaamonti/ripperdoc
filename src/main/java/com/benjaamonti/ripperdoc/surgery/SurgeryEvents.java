package com.benjaamonti.ripperdoc.surgery;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.mixin.PlayerAccessor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CanContinueSleepingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class SurgeryEvents {
    private SurgeryEvents() {}

    /** A patient on the operating table stays there in daylight too, until the operation ends. */
    @SubscribeEvent
    public static void onCanContinueSleeping(CanContinueSleepingEvent event) {
        //? if >=26.3 {
        /*// The table isn't a vanilla bed, so lying on it always reads as a problem.
        if (event.getProblem() != Player.BedSleepingProblem.OTHER_PROBLEM) return;
        *///?} else {
        if (event.getProblem() != Player.BedSleepingProblem.NOT_POSSIBLE_NOW) return;
        //?}
        LivingEntity sleeper = event.getEntity();
        sleeper.getSleepingPos().ifPresent(pos -> {
            if (sleeper.level().getBlockState(pos).getBlock() instanceof SurgeryChamberBlock) event.setContinueSleeping(true);
        });
    }

    /**
     * The table is not a bed: lying on it never adds up to sleep, so it can't help skip the night,
     * and the screen doesn't fade to black over the robot at work.
     */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.isSleeping() && SurgeryChamberBlockEntity.onTable(player)) {
            ((PlayerAccessor) player).ripperdoc$setSleepCounter(0);
        }
    }

    /**
     * The patient can't move or fight back, so an attack, fire or an explosion stops the surgery
     * and frees them. Pain from inside the body (the robot's cuts, rejection, psychosis) doesn't.
     */
    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && fromOutside(event.getSource())) {
            SurgeryChamberBlockEntity.patientHurt(player);
        }
    }

    /** Any hit wakes a sleeper; a patient who wasn't freed goes straight back onto the table. */
    @SubscribeEvent
    public static void afterDamage(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) SurgeryChamberBlockEntity.afterHurt(player);
    }

    static boolean fromOutside(DamageSource source) {
        return source.getEntity() != null || source.getDirectEntity() != null
                || source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_EXPLOSION)
                || source.is(DamageTypeTags.IS_DROWNING) || source.is(DamageTypeTags.IS_FREEZING)
                || source.is(DamageTypeTags.IS_LIGHTNING) || source.is(DamageTypeTags.IS_FALL);
    }
}
