package com.benjaamonti.ripperdoc.entity;

import com.benjaamonti.ripperdoc.netrun.Chromed;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * A vindicator that traded its axe for mantis blades: it fights with both arms, a little faster, and
 * its cuts leave you bleeding (wither). In a raid it still comes without an axe.
 */
public class MantisVindicator extends Vindicator implements Chromed {
    public static final double BLADE_DAMAGE = 4.0;
    public static final int BLEED_TICKS = 60;

    private List<ItemStack> implants = new ArrayList<>();
    private boolean equipped;

    public MantisVindicator(EntityType<? extends Vindicator> type, Level level) {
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
        if (implants.isEmpty()) implants = ChromedMobs.stacks(ModItems.IRON_MANTIS_BLADE, ModItems.CYBERARM_RIGHT, ModItems.WIRED_REFLEXES);
        ChromedMobs.applyBonuses(this, implants, "mantis_vindicator");
        ChromedMobs.addModifier(this, Attributes.ATTACK_DAMAGE, "mantis_vindicator/blades", BLADE_DAMAGE, AttributeModifier.Operation.ADD_VALUE);
        ChromedMobs.addModifier(this, Attributes.MOVEMENT_SPEED, "mantis_vindicator/reflexes", 0.1, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        setHealth(getMaxHealth());
        equipped = true;
    }

    /** No axe: the blades are its weapon. */
    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
    }

    /** A raid hands its vindicators an axe; this one keeps its blades. */
    @Override
    public void applyRaidBuffs(ServerLevel level, int wave, boolean unused) {
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.WITHER, BLEED_TICKS, 0), this);
        }
        return hit;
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
