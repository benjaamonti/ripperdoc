package com.benjaamonti.ripperdoc.implant;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** The psycho drive: every kill heals you and drives you on, stronger and faster for a while. */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class PsychoDrive {
    /** Health a kill gives back. */
    public static final float HEAL = 4.0f;
    /** How long the rush lasts, in ticks; another kill starts it over. */
    public static final int RUSH_TICKS = 120;

    private PsychoDrive() {}

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        LivingEntity victim = event.getEntity();
        if (victim == player || !player.isAlive()) return;
        if (CyberwareManager.active(player, ModItems.PSYCHO_DRIVE.get()) == 0) return;
        rush(player);
    }

    /** What a kill does for someone with a psycho drive. */
    public static void rush(Player player) {
        player.heal(HEAL);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, RUSH_TICKS, 0, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, RUSH_TICKS, 0, false, false, true));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_HEARTBEAT,
                SoundSource.PLAYERS, 0.8f, 1.4f);
    }
}
