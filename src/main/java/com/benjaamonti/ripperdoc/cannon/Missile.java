package com.benjaamonti.ripperdoc.cannon;

import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A missile from the arm cannon, or a mini missile from the arm machine gun. It flies straight, leaves a
 * smoke trail and blows up on whatever it hits, or when it runs out of fuel. The blast doesn't break
 * blocks or hurt the shooter unless the server config says so.
 */
public class Missile extends ThrowableItemProjectile {
    /** Ticks of flight before it blows up on its own. */
    private static final int FUEL = 80;

    public Missile(EntityType<? extends Missile> type, Level level) {
        super(type, level);
    }

    public Missile(Level level, LivingEntity shooter, ItemStack ammo) {
        //? if >=26.3 {
        /*super(ModEntities.MISSILE.get(), shooter, level, ammo.copyWithCount(1));
        *///?} else {
        super(ModEntities.MISSILE.get(), shooter, level);
        setItem(ammo.copyWithCount(1));
        //?}
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.MISSILE.get();
    }

    public boolean isMini() {
        return getItem().is(ModItems.MINI_MISSILE.get());
    }

    public float power() {
        return (isMini() ? RipperdocConfig.MINI_MISSILE_POWER : RipperdocConfig.MISSILE_POWER).get().floatValue();
    }

    @Override
    protected double getDefaultGravity() {
        return 0.0;
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) return;
        Level level = level();
        if (level.isClientSide()) {
            Vec3 motion = getDeltaMovement();
            for (int i = 0; i < (isMini() ? 1 : 2); i++) {
                double back = i * 0.5;
                level.addParticle(ParticleTypes.SMOKE, getX() - motion.x * back, getY() - motion.y * back, getZ() - motion.z * back,
                        0, 0.01, 0);
            }
            if (tickCount % 2 == 0) level.addParticle(ParticleTypes.FLAME, getX(), getY(), getZ(), 0, 0, 0);
        } else if (tickCount > FUEL) {
            explode();
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide() && !isRemoved()) explode();
    }

    private void explode() {
        Entity shooter = getOwner();
        boolean hurtShooter = RipperdocConfig.MISSILES_HURT_SHOOTER.get();
        ExplosionDamageCalculator calculator = new ExplosionDamageCalculator() {
            @Override
            public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
                return (hurtShooter || entity != shooter) && super.shouldDamageEntity(explosion, entity);
            }
        };
        Level.ExplosionInteraction blocks = RipperdocConfig.MISSILES_BREAK_BLOCKS.get()
                ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE;
        level().explode(this, damageSources().explosion(this, shooter), calculator, getX(), getY(), getZ(), power(), false, blocks);
        discard();
    }

    @Override
    public boolean isOnFire() {
        return false;
    }
}
