package com.benjaamonti.ripperdoc.surgery;

import com.benjaamonti.ripperdoc.Ripperdoc;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.CanContinueSleepingEvent;

@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class SurgeryEvents {
    private SurgeryEvents() {}

    /** A patient on the operating table stays there in daylight too, until the operation ends or they get up. */
    @SubscribeEvent
    public static void onCanContinueSleeping(CanContinueSleepingEvent event) {
        if (event.getProblem() != Player.BedSleepingProblem.NOT_POSSIBLE_NOW) return;
        LivingEntity sleeper = event.getEntity();
        sleeper.getSleepingPos().ifPresent(pos -> {
            if (sleeper.level().getBlockState(pos).getBlock() instanceof SurgeryChamberBlock) event.setContinueSleeping(true);
        });
    }
}
