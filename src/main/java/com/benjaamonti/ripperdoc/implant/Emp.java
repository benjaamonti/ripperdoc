package com.benjaamonti.ripperdoc.implant;

import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.netrun.Chromed;
import com.benjaamonti.ripperdoc.netrun.Netrunning;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModDataComponents;
import com.benjaamonti.ripperdoc.registry.ModDamageTypes;
import com.benjaamonti.ripperdoc.registry.ModItems;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * An electromagnetic pulse, like the EMP creeper's. Implants in reach shut down for a while, their
 * stored energy drains and the wiring shorts out. EMP threading halves all of it.
 */
public final class Emp {
    public static final int SHUTDOWN_SECONDS = 8;
    public static final float DAMAGE = 4.0f;
    /** Share of stored energy a pulse drains. */
    public static final double DRAIN = 0.5;

    private Emp() {}

    public static void pulse(ServerLevel level, Vec3 center, double radius, @Nullable Entity source) {
        AABB box = new AABB(center, center).inflate(radius);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != source && e.isAlive() && e.position().distanceTo(center) <= radius)) {
            hit(entity, source);
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y + 0.5, center.z, 60, radius / 3, 0.6, radius / 3, 0.4);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 2.0f, 0.6f);
    }

    /** What a pulse does to one target. Only implanted players and mobs are touched. */
    public static void hit(LivingEntity target, @Nullable Entity source) {
        if (target instanceof ServerPlayer player) {
            CyberwareData data = CyberwareManager.data(player);
            if (!data.isInitialized() || Netrunning.implants(player).isEmpty()) return;
            boolean threaded = Implants.isActive(player, ModItems.EMP_THREADING);
            player.invulnerableTime = 0;
            player.hurt(ModDamageTypes.source(player.level(), ModDamageTypes.SHORT_CIRCUIT, source), DAMAGE);
            int seconds = threaded ? SHUTDOWN_SECONDS / 2 : SHUTDOWN_SECONDS;
            for (ItemStack stack : Netrunning.shutdownCandidates(player)) {
                if (stack.is(ModItems.EMP_THREADING.get())) continue;
                stack.set(ModDataComponents.JAMMED.get(), Math.max(seconds, stack.getOrDefault(ModDataComponents.JAMMED.get(), 0)));
            }
            double drain = threaded ? DRAIN / 2 : DRAIN;
            data.setStoredEnergy((int) Math.round(data.storedEnergy() * (1 - drain)));
            CyberwareManager.refresh(player);
            player.syncData(ModAttachments.CYBERWARE);
            player.displayClientMessage(Component.translatable("ripperdoc.emp.hit").withStyle(ChatFormatting.AQUA), true);
        } else if (target instanceof Chromed && !Netrunning.implants(target).isEmpty()) {
            target.invulnerableTime = 0;
            target.hurt(ModDamageTypes.source(target.level(), ModDamageTypes.SHORT_CIRCUIT, source), DAMAGE);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SHUTDOWN_SECONDS * 20, 3));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, SHUTDOWN_SECONDS * 20, 1));
            if (target instanceof Mob mob) mob.setTarget(null);
        }
    }
}
