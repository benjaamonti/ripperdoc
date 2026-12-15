package com.benjaamonti.ripperdoc.entity;

import com.benjaamonti.ripperdoc.netrun.Chromed;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * A wither skeleton with a laced, titanium frame: tougher, hard to knock back, and its wither lasts
 * twice as long. Now and then it drops a piece of iridium scrap.
 */
public class ChromedWitherSkeleton extends WitherSkeleton implements Chromed {
    public static final double ARMOR = 6.0;
    public static final double HEALTH_BONUS = 10.0;
    public static final int WITHER_TICKS = 400;
    /** Percent chance of iridium scrap, plus 2 per looting level. */
    public static final double SCRAP_CHANCE = 8.0;

    private List<ItemStack> implants = new ArrayList<>();
    private boolean equipped;

    public ChromedWitherSkeleton(EntityType<? extends WitherSkeleton> type, Level level) {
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
        if (implants.isEmpty()) implants = ChromedMobs.stacks(ModItems.BONELACING, ModItems.FLEXIBLE_TITANIUM_SKELETON, ModItems.TITANIUM_SKULL);
        ChromedMobs.applyBonuses(this, implants, "chromed_wither_skeleton");
        ChromedMobs.addModifier(this, Attributes.ARMOR, "chromed_wither_skeleton/frame", ARMOR, AttributeModifier.Operation.ADD_VALUE);
        ChromedMobs.addModifier(this, Attributes.KNOCKBACK_RESISTANCE, "chromed_wither_skeleton/frame_weight", 0.5, AttributeModifier.Operation.ADD_VALUE);
        ChromedMobs.addModifier(this, Attributes.MAX_HEALTH, "chromed_wither_skeleton/lacing", HEALTH_BONUS, AttributeModifier.Operation.ADD_VALUE);
        setHealth(getMaxHealth());
        equipped = true;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.WITHER, WITHER_TICKS, 0), this);
        }
        return hit;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        ChromedMobs.dropScavenged(this, implants, source, random);
        if (random.nextDouble() * 100.0 < SCRAP_CHANCE + 2.0 * ChromedMobs.looting(this, source)) {
            spawnAtLocation(new ItemStack(ModItems.IRIDIUM_SCRAP.get()));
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
