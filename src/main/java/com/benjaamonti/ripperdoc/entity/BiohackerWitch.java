package com.benjaamonti.ripperdoc.entity;

import com.benjaamonti.ripperdoc.netrun.Chromed;
import com.benjaamonti.ripperdoc.netrun.Netrunning;
import com.benjaamonti.ripperdoc.registry.ModEffects;
import com.benjaamonti.ripperdoc.registry.ModItems;
import com.benjaamonti.ripperdoc.registry.ModPotions;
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
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A witch who brews against chrome. Against a target with implants she often throws a splash potion of
 * rejection, which makes the body fight its implants until it wears off or neuropozyne holds it back.
 * She may drop a dose of neuropozyne.
 */
public class BiohackerWitch extends Witch implements Chromed {
    public static final float REJECTION_CHANCE = 0.5f;
    /** Percent chance of neuropozyne, plus 2 per looting level. */
    public static final double NEUROPOZYNE_CHANCE = 10.0;

    private List<ItemStack> implants = new ArrayList<>();
    private boolean equipped;

    public BiohackerWitch(EntityType<? extends Witch> type, Level level) {
        super(type, level);
    }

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

    /** Applies the chrome. Runs once. */
    public void equip() {
        if (equipped) return;
        if (implants.isEmpty()) implants = ChromedMobs.stacks(ModItems.LIVER_FILTER, ModItems.BIOMONITOR, ModItems.STEM_CELL_SYNTHESIZER);
        ChromedMobs.applyBonuses(this, implants, "biohacker_witch");
        ChromedMobs.addModifier(this, Attributes.MAX_HEALTH, "biohacker_witch/synthesizer", 6.0, AttributeModifier.Operation.ADD_VALUE);
        setHealth(getMaxHealth());
        equipped = true;
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (!isDrinkingPotion() && !(target instanceof Raider) && Netrunning.isImplanted(target)
                && !target.hasEffect(ModEffects.REJECTION) && random.nextFloat() < REJECTION_CHANCE) {
            throwRejection(target);
        } else {
            super.performRangedAttack(target, power);
        }
    }

    /** Throws a splash potion of rejection the way a witch throws any potion. */
    public void throwRejection(LivingEntity target) {
        Vec3 motion = target.getDeltaMovement();
        double dx = target.getX() + motion.x - getX();
        double dy = target.getEyeY() - 1.1 - getY();
        double dz = target.getZ() + motion.z - getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        ItemStack potion = PotionContents.createItemStack(Items.SPLASH_POTION, ModPotions.REJECTION);
        //? if >=26.3 {
        /*if (level() instanceof ServerLevel server) {
            net.minecraft.world.entity.projectile.Projectile.spawnProjectileUsingShoot(
                    net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion::new,
                    server, potion, this, dx, dy + dist * 0.2, dz, 0.75f, 8.0f);
        }
        *///?} else {
        net.minecraft.world.entity.projectile.ThrownPotion thrown = new net.minecraft.world.entity.projectile.ThrownPotion(level(), this);
        thrown.setItem(potion);
        thrown.setXRot(thrown.getXRot() + 20.0f);
        thrown.shoot(dx, dy + dist * 0.2, dz, 0.75f, 8.0f);
        level().addFreshEntity(thrown);
        //?}
        if (!isSilent()) {
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.WITCH_THROW, getSoundSource(), 1.0f,
                    0.8f + random.nextFloat() * 0.4f);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        ChromedMobs.dropScavenged(this, implants, source, random);
        if (random.nextDouble() * 100.0 < NEUROPOZYNE_CHANCE + 2.0 * ChromedMobs.looting(this, source)) {
            spawnAtLocation(new ItemStack(ModItems.NEUROPOZYNE.get()));
        }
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
