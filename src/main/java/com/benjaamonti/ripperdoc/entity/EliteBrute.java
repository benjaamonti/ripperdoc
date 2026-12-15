package com.benjaamonti.ripperdoc.entity;

import com.benjaamonti.ripperdoc.netrun.Chromed;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * A bastion's elite guard, chromed for the job: two cyberarms with either heavy knuckles, which hit
 * hard and throw you back, or mantis blades, which cut deep and leave you bleeding (wither). It may
 * drop its arm weapon, scavenged, and rarely its other implants.
 */
public class EliteBrute extends PiglinBrute implements Chromed {
    private static final EntityDataAccessor<Boolean> BLADES = SynchedEntityData.defineId(EliteBrute.class, EntityDataSerializers.BOOLEAN);
    public static final double HEALTH_BONUS = 30.0;
    public static final double ARMOR = 6.0;
    public static final double KNUCKLE_DAMAGE = 4.0;
    public static final double KNUCKLE_KNOCKBACK = 1.5;
    public static final double BLADE_DAMAGE = 6.0;
    public static final int BLEED_TICKS = 60;

    private List<ItemStack> implants = new ArrayList<>();
    private boolean equipped;

    public EliteBrute(EntityType<? extends PiglinBrute> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BLADES, false);
    }

    /** True for mantis blades, false for heavy knuckles. */
    public boolean hasBlades() {
        return entityData.get(BLADES);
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
        equip(level.getRandom().nextBoolean());
        return data;
    }

    @Override
    public void tick() {
        if (!equipped && !level().isClientSide()) equip(getRandom().nextBoolean());
        super.tick();
    }

    /** Picks the arm weapon and applies the chrome. Runs once. */
    public void equip(boolean blades) {
        if (equipped) return;
        if (implants.isEmpty()) {
            entityData.set(BLADES, blades);
            implants = blades
                    ? ChromedMobs.stacks(ModItems.IRON_MANTIS_BLADE, ModItems.SUBDERMAL_ARMOR, ModItems.WIRED_REFLEXES)
                    : ChromedMobs.stacks(ModItems.HEAVY_KNUCKLES, ModItems.SUBDERMAL_ARMOR, ModItems.MYOMER_MUSCLE);
        }
        ChromedMobs.applyBonuses(this, implants, "elite_brute");
        ChromedMobs.addModifier(this, Attributes.MAX_HEALTH, "elite_brute/health", HEALTH_BONUS, AttributeModifier.Operation.ADD_VALUE);
        ChromedMobs.addModifier(this, Attributes.ARMOR, "elite_brute/plating", ARMOR, AttributeModifier.Operation.ADD_VALUE);
        if (hasBlades()) {
            ChromedMobs.addModifier(this, Attributes.ATTACK_DAMAGE, "elite_brute/blades", BLADE_DAMAGE, AttributeModifier.Operation.ADD_VALUE);
        } else {
            ChromedMobs.addModifier(this, Attributes.ATTACK_DAMAGE, "elite_brute/knuckles", KNUCKLE_DAMAGE, AttributeModifier.Operation.ADD_VALUE);
            ChromedMobs.addModifier(this, Attributes.ATTACK_KNOCKBACK, "elite_brute/knuckles_knockback", KNUCKLE_KNOCKBACK,
                    AttributeModifier.Operation.ADD_VALUE);
        }
        setHealth(getMaxHealth());
        equipped = true;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && hasBlades() && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.WITHER, BLEED_TICKS, 0), this);
        }
        return hit;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        // The arm weapon is the prize, so it's the part that usually drops; the rest only now and then.
        ChromedMobs.dropScavenged(this, implants.subList(0, Math.min(1, implants.size())), source, random);
        if (implants.size() > 1) ChromedMobs.dropExtras(this, implants.subList(1, implants.size()), source, random);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Blades", hasBlades());
        tag.putBoolean("Equipped", equipped);
        ChromedMobs.save(tag, "Implants", implants, registryAccess());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(BLADES, tag.getBoolean("Blades"));
        equipped = tag.getBoolean("Equipped");
        implants = ChromedMobs.load(tag, "Implants", registryAccess());
    }
}
