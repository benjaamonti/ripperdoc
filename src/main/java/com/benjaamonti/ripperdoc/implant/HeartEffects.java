package com.benjaamonti.ripperdoc.implant;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Internal defibrillator and stem cell synthesizer. */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class HeartEffects {
    private HeartEffects() {}

    /** Energy the defibrillator needs to bring someone back. */
    public static final int DEFIBRILLATOR_ENERGY = 500;

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player)) return;
        // Bodies that have lost a vital part can't be restarted.
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;

        CyberwareData data = CyberwareManager.data(player);
        CyberwareData.Entry defibrillator = null;
        for (CyberwareData.Entry entry : data.entries()) {
            if (entry.stack().is(ModItems.INTERNAL_DEFIBRILLATOR.get())) {
                defibrillator = entry;
                break;
            }
        }
        if (defibrillator == null || !CyberwareManager.drawEnergy(player, DEFIBRILLATOR_ENERGY)) return;

        // One use only: the defibrillator burns out.
        data.remove(defibrillator.slot(), defibrillator.index());
        CyberwareManager.refresh(player);

        event.setCanceled(true);
        player.setHealth(player.getMaxHealth() / 3.0f);
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + player.getBbHeight() / 2, player.getZ(),
                30, 0.3, 0.5, 0.3, 0.2);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.6f, 1.4f);
    }

    /** Remembers the last hit, after armor, for the stem cell synthesizer to heal later. */
    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ImplantState state = Implants.state(player);
        state.lastHurtTime = player.level().getGameTime();
        //? if >=26.3 {
        /*if (Implants.isInstalled(player, ModItems.STEM_CELL_SYNTHESIZER) && event.getHealthDamage() > 0) {
            state.stemCellDamage = event.getHealthDamage();
        *///?} else {
        if (Implants.isInstalled(player, ModItems.STEM_CELL_SYNTHESIZER) && event.getNewDamage() > 0) {
            state.stemCellDamage = event.getNewDamage();
        //?}
            state.stemCellHurtTime = player.level().getGameTime();
        }
    }
}
