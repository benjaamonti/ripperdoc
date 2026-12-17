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
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A missile from the arm cannon, or a mini missile from the arm machine gun. It flies straight, leaves a
 * smoke trail and blows up on whatever it hits, or when it runs out of fuel. A mini missile also hits what it
 * strikes before blowing up, and its blast breaks blocks, but doesn't hurt more than the config allows nor throw
 * creatures far, so a burst keeps them in the line of fire. Neither kind hurts the shooter unless the server
 * config says so, and a full missile breaks no blocks unless it says so either.
 */
public class Missile extends ThrowableItemProjectile {
    /** Ticks of flight before it blows up on its own. */
    private static final int FUEL = 80;
    /** How hard a mini missile's blast pushes creatures, against a full blast of the same size. */
    private static final float MINI_KNOCKBACK = 0.35f;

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
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        if (level().isClientSide() || !isMini() || target == getOwner()) return;
        float damage = RipperdocConfig.MINI_MISSILE_HIT_DAMAGE.get().floatValue();
        if (damage > 0 && target instanceof LivingEntity living) living.hurt(damageSources().thrown(this, getOwner()), damage);
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide() && !isRemoved()) explode();
    }

    private void explode() {
        Entity shooter = getOwner();
        boolean hurtShooter = RipperdocConfig.MISSILES_HURT_SHOOTER.get();
        boolean mini = isMini();
        ExplosionDamageCalculator calculator = new ExplosionDamageCalculator() {
            @Override
            public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
                return (hurtShooter || entity != shooter) && super.shouldDamageEntity(explosion, entity);
            }

            //? if >=26.3 {
            /*@Override
            public float getEntityDamageAmount(Explosion explosion, Entity entity, float exposure) {
                float full = super.getEntityDamageAmount(explosion, entity, exposure);
                return mini ? miniBlastDamage(full, explosion.radius()) : full;
            }
            *///?} else {
            @Override
            public float getEntityDamageAmount(Explosion explosion, Entity entity) {
                float full = super.getEntityDamageAmount(explosion, entity);
                return mini ? miniBlastDamage(full, explosion.radius()) : full;
            }
            //?}

            @Override
            public float getKnockbackMultiplier(Entity entity) {
                return mini ? MINI_KNOCKBACK : super.getKnockbackMultiplier(entity);
            }
        };
        Level.ExplosionInteraction blocks;
        if (mini) {
            blocks = RipperdocConfig.MINI_MISSILES_BREAK_BLOCKS.get() ? Level.ExplosionInteraction.BLOCK : Level.ExplosionInteraction.NONE;
        } else {
            blocks = RipperdocConfig.MISSILES_BREAK_BLOCKS.get() ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE;
        }
        level().explode(this, damageSources().explosion(this, shooter), calculator, getX(), getY(), getZ(), power(), false, blocks);
        discard();
    }

    /**
     * A mini missile's blast damage: the configured most at the middle, falling off in a straight line to nothing
     * at the edge. The vanilla amount it starts from is (i² + i) / 2 * 7 * 2r + 1, where i is how close the
     * creature is to the middle (0 to 1) after cover; this works i back out of it.
     */
    static float miniBlastDamage(float vanilla, float radius) {
        if (radius <= 0) return 0;
        double i = (-1 + Math.sqrt(1 + 8 * (vanilla - 1) / (14.0 * radius))) / 2;
        if (!(i > 0)) return 0;
        return (float) (Math.min(i, 1.0) * RipperdocConfig.MINI_MISSILE_BLAST_DAMAGE.get());
    }

    @Override
    public boolean isOnFire() {
        return false;
    }
}
