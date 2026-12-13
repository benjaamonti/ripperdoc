package com.benjaamonti.ripperdoc.cannon;

import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.implant.Cooldowns;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.registry.ModDamageTypes;
import com.benjaamonti.ripperdoc.registry.ModItems;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * An arc of lightning from a cyberarm to the creature closest to where the player aims. It costs a
 * lot of energy and recharges slowly. Range, aim tolerance and recharge follow Cybernetics' electric
 * arc cannon by Perigrine33 (MIT).
 */
public final class ArcCannon {
    private ArcCannon() {}

    public enum Shot { FIRED, NOT_INSTALLED, COOLING_DOWN, NO_ENERGY, NO_TARGET }

    public static final String COOLDOWN_KEY = "arc";
    private static final double AIM_ERROR_AT_ONE_BLOCK = 0.45;
    private static final double AIM_ERROR_PER_BLOCK = 0.085;

    public static Shot fire(ServerPlayer player) {
        if (!Implants.isActive(player, ModItems.ARC_CANNON)) return Shot.NOT_INSTALLED;
        long now = player.level().getGameTime();
        ItemStack implant = CyberwareManager.data(player).findInstalled(ModItems.ARC_CANNON.get());
        if (!Cooldowns.isReady(implant, COOLDOWN_KEY, now)) {
            player.displayClientMessage(Component.translatable("ripperdoc.arc_cannon.charging"), true);
            return Shot.COOLING_DOWN;
        }
        boolean free = player.getAbilities().instabuild;
        int energy = RipperdocConfig.ARC_CANNON_ENERGY.get();
        if (!free && CyberwareManager.data(player).storedEnergy() < energy) {
            player.displayClientMessage(Component.translatable("ripperdoc.arc_cannon.no_energy"), true);
            return Shot.NO_ENERGY;
        }
        LivingEntity target = target(player, RipperdocConfig.ARC_CANNON_RANGE.get());
        if (target == null) {
            player.displayClientMessage(Component.translatable("ripperdoc.arc_cannon.no_target"), true);
            return Shot.NO_TARGET;
        }
        if (!free) CyberwareManager.drawEnergy(player, energy);
        Cooldowns.start(implant, COOLDOWN_KEY, now, RipperdocConfig.ARC_CANNON_COOLDOWN.get() * 20L);
        strike(player, target);
        return Shot.FIRED;
    }

    /** The living thing nearest the line of aim, within range and in sight. */
    @Nullable
    public static LivingEntity target(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1f).normalize();
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity entity : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range),
                e -> e != player && e.isAlive() && !e.isSpectator() && e.isPickable())) {
            Vec3 center = entity.getBoundingBox().getCenter();
            Vec3 toTarget = center.subtract(eye);
            double along = toTarget.dot(look);
            if (along <= 0 || along > range) continue;
            double offAxis = toTarget.subtract(look.scale(along)).length();
            double allowed = AIM_ERROR_AT_ONE_BLOCK + along * AIM_ERROR_PER_BLOCK + entity.getBbWidth() / 2;
            if (offAxis > allowed) continue;
            double score = offAxis / allowed + along / range * 0.25;
            if (score < bestScore && inSight(player, eye, center)) {
                bestScore = score;
                best = entity;
            }
        }
        return best;
    }

    private static boolean inSight(ServerPlayer player, Vec3 from, Vec3 to) {
        var hit = player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceToSqr(from) >= from.distanceToSqr(to) - 0.25;
    }

    private static void strike(ServerPlayer player, LivingEntity target) {
        ServerLevel level = player.serverLevel();
        Vec3 end = target.position().add(0, target.getBbHeight() * 0.55, 0);
        Vec3 start = muzzle(player);

        // A jagged trail of sparks along the arc.
        Vec3 path = end.subtract(start);
        int steps = Math.max(4, (int) (path.length() * 3));
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            double jitter = Math.sin(t * Math.PI) * 0.35;
            Vec3 point = start.add(path.scale(t)).add((level.getRandom().nextDouble() - 0.5) * jitter,
                    (level.getRandom().nextDouble() - 0.5) * jitter, (level.getRandom().nextDouble() - 0.5) * jitter);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, point.x, point.y, point.z, 2, 0.02, 0.02, 0.02, 0.0);
        }

        //? if >=26.3 {
        /*LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, net.minecraft.world.entity.MobSpawnType.TRIGGERED);
        *///?} else {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        //?}
        if (bolt != null) {
            bolt.moveTo(target.getX(), target.getY(), target.getZ());
            bolt.setVisualOnly(true);
            bolt.setCause(player);
            level.addFreshEntity(bolt);
        }
        target.hurt(ModDamageTypes.source(level, DamageTypes.LIGHTNING_BOLT, player), RipperdocConfig.ARC_CANNON_DAMAGE.get().floatValue());
        if (!target.fireImmune()) target.igniteForSeconds(8);

        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.8f, 1.25f);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 2.0f, 1.0f);
    }

    /** Roughly where the cyberarm on the main-hand side ends, in front of the player. */
    private static Vec3 muzzle(ServerPlayer player) {
        Vec3 look = player.getViewVector(1f).normalize();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1.0e-6) right = new Vec3(1, 0, 0);
        double side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        return player.getEyePosition().add(look.scale(0.65)).add(right.normalize().scale(0.28 * side)).add(0, -0.35, 0);
    }
}
