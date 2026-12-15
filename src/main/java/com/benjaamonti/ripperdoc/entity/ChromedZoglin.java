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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zoglin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * A failed experiment: a chromed hoglin that rotted around its implants. Badly hurt, its adrenaline
 * pump kicks in and it gets faster and stronger.
 */
public class ChromedZoglin extends Zoglin implements Chromed {
    /** Below this share of its health it goes berserk. */
    public static final float BERSERK_HEALTH = 0.4f;

    private List<ItemStack> implants = new ArrayList<>();
    private boolean equipped;

    public ChromedZoglin(EntityType<? extends Zoglin> type, Level level) {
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
        if (implants.isEmpty()) implants = ChromedMobs.stacks(ModItems.MYOMER_MUSCLE, ModItems.ADRENALINE_PUMP, ModItems.SUBDERMAL_ARMOR);
        ChromedMobs.applyBonuses(this, implants, "chromed_zoglin");
        ChromedMobs.addModifier(this, Attributes.ARMOR, "chromed_zoglin/hide", 6.0, AttributeModifier.Operation.ADD_VALUE);
        ChromedMobs.addModifier(this, Attributes.ATTACK_DAMAGE, "chromed_zoglin/tusks", 2.0, AttributeModifier.Operation.ADD_VALUE);
        setHealth(getMaxHealth());
        equipped = true;
    }

        @Override
        protected void customServerAiStep() {
            super.customServerAiStep();
            if (isBerserk() && tickCount % 20 == 0) {
                addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1, false, true));
                addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 0, false, true));
            }
        }

        public boolean isBerserk() {
            return getHealth() < getMaxHealth() * BERSERK_HEALTH;
        }

    /** Always grown: the chrome only fits an adult. */
    @Override
    public void setBaby(boolean baby) {
        super.setBaby(false);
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
