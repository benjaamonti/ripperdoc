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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * A drowned with an aquatic propulsion rig: it swims faster, half of them carry a trident and every
 * hit of that trident, thrown or held, gives a shock.
 */
public class CyberDrowned extends Drowned implements Chromed {
    public static final float TRIDENT_CHANCE = 0.5f;
    /** Its tridents drop less often than a drowned's, so they don't flood the game. */
    public static final float TRIDENT_DROP_CHANCE = 0.03f;
    public static final double SPEED_BONUS = 0.2;
    public static final float SHOCK_DAMAGE = 3.0f;
    public static final int SHOCK_TICKS = 40;

    private List<ItemStack> implants = new ArrayList<>();
    private boolean equipped;

    public CyberDrowned(EntityType<? extends Drowned> type, Level level) {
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
        if (implants.isEmpty()) implants = ChromedMobs.stacks(ModItems.COMPRESSED_OXYGEN, ModItems.LIQUID_REFRACTION_CALIBRATOR, ModItems.AQUATIC_PROPULSION);
        ChromedMobs.applyBonuses(this, implants, "cyber_drowned");
        ChromedMobs.addModifier(this, Attributes.MOVEMENT_SPEED, "cyber_drowned/propulsion", SPEED_BONUS, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        ChromedMobs.addModifier(this, Attributes.ATTACK_DAMAGE, "cyber_drowned/grip", 1.0, AttributeModifier.Operation.ADD_VALUE);
        setHealth(getMaxHealth());
        equipped = true;
    }

        @Override
        protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
            super.populateDefaultEquipmentSlots(random, difficulty);
            if (random.nextFloat() < TRIDENT_CHANCE) {
                setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TRIDENT));
                setDropChance(EquipmentSlot.MAINHAND, TRIDENT_DROP_CHANCE);
            }
        }

        /** The trident's charge: slows the target for a moment. The extra damage is added where the hit lands. */
        public static void shock(LivingEntity target) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SHOCK_TICKS, 1));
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
