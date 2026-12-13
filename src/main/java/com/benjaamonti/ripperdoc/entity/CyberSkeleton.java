package com.benjaamonti.ripperdoc.entity;

import com.benjaamonti.ripperdoc.netrun.Chromed;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A skeleton with targeting optics: it reloads faster, barely misses and aims where you're going,
 * not where you are. It may drop one of its optics, scavenged.
 */
public class CyberSkeleton extends Skeleton implements Chromed {
    /** Ticks between shots, against the skeleton's 20 on hard and 40 otherwise. */
    public static final int HARD_INTERVAL = 12;
    public static final int INTERVAL = 24;
    /** Spread of its arrows; a plain skeleton's is 14 minus 4 per difficulty level. */
    public static final float INACCURACY = 1.0f;

    private List<ItemStack> implants = new ArrayList<>();
    private boolean equipped;

    public CyberSkeleton(EntityType<? extends Skeleton> type, Level level) {
        super(type, level);
    }

    /** A containment squad is armored for the daylight: it doesn't catch fire in the sun. */
    //? if >=26.3 {
    /*@Override
    public void aiStep() {
        int fire = getRemainingFireTicks();
        super.aiStep();
        if (getTags().contains(com.benjaamonti.ripperdoc.borg.Trial.SQUAD_TAG) && getRemainingFireTicks() > fire) setRemainingFireTicks(fire);
    }
    *///?} else {
    @Override
    protected boolean isSunBurnTick() {
        return !getTags().contains(com.benjaamonti.ripperdoc.borg.Trial.SQUAD_TAG) && super.isSunBurnTick();
    }
    //?}

    @Override
    public List<ItemStack> implants() {
        return implants;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
                                        @Nullable SpawnGroupData groupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        equip();
        return data;
    }

    @Override
    public void tick() {
        if (!equipped && !level().isClientSide()) equip();
        super.tick();
    }

    public void equip() {
        if (equipped) return;
        if (implants.isEmpty()) {
            implants = ChromedMobs.stacks(ModItems.CYBEREYES, ModItems.HUDJACK, ModItems.TARGETING_OVERLAY,
                    ModItems.TRAJECTORY_CALCULATOR, ModItems.DISTANCE_ENHANCER);
        }
        ChromedMobs.applyBonuses(this, implants, "cyber_skeleton");
        equipped = true;
    }

    @Override
    protected int getHardAttackInterval() {
        return HARD_INTERVAL;
    }

    @Override
    protected int getAttackInterval() {
        return INTERVAL;
    }

    @Override
    public void performRangedAttack(LivingEntity target, float velocity) {
        ItemStack weapon = getItemInHand(ProjectileUtil.getWeaponHoldingHand(this, item -> item instanceof BowItem));
        ItemStack ammo = getProjectile(weapon);
        AbstractArrow arrow = getArrow(ammo, velocity, weapon);
        if (weapon.getItem() instanceof ProjectileWeaponItem bow) arrow = bow.customArrow(arrow, ammo, weapon);
        Vec3 aim = aim(this, target, arrow.position());
        arrow.shoot(aim.x, aim.y, aim.z, 1.6f, INACCURACY);
        playSound(SoundEvents.SKELETON_SHOOT, 1.0f, 1.0f / (getRandom().nextFloat() * 0.4f + 0.8f));
        level().addFreshEntity(arrow);
    }

    /**
     * Where to shoot from {@code from} to hit {@code target}: ahead of it by its current velocity over
     * the arrow's flight time, with the usual lift for the drop.
     */
    public static Vec3 aim(LivingEntity shooter, LivingEntity target, Vec3 from) {
        double dx = target.getX() - shooter.getX();
        double dz = target.getZ() - shooter.getZ();
        double flightTicks = Math.sqrt(dx * dx + dz * dz) / 1.6;
        Vec3 motion = target.getDeltaMovement();
        dx += motion.x * flightTicks;
        dz += motion.z * flightTicks;
        double dy = target.getY(1.0 / 3.0) - from.y;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        return new Vec3(dx, dy + horizontal * 0.2, dz);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        ChromedMobs.dropScavenged(this, implants, source, random);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Equipped", equipped);
        ChromedMobs.save(tag, "Implants", implants, registryAccess());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        equipped = tag.getBoolean("Equipped");
        implants = ChromedMobs.load(tag, "Implants", registryAccess());
    }
}
