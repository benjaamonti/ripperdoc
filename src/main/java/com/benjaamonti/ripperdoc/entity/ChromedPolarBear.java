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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.PolarBear;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * A polar bear with retractable claws and plated hide. It hits harder and lasts longer, and like any
 * polar bear it leaves you alone unless you get close to its cubs or hit it.
 */
public class ChromedPolarBear extends PolarBear implements Chromed {
    private List<ItemStack> implants = new ArrayList<>();
    private boolean equipped;

    public ChromedPolarBear(EntityType<? extends PolarBear> type, Level level) {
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
        setAge(0);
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
        if (implants.isEmpty()) implants = ChromedMobs.stacks(ModItems.RETRACTABLE_CLAWS, ModItems.SUBDERMAL_ARMOR, ModItems.MYOMER_MUSCLE);
        ChromedMobs.applyBonuses(this, implants, "chromed_polar_bear");
        ChromedMobs.addModifier(this, Attributes.ATTACK_DAMAGE, "chromed_polar_bear/claws", 4.0, AttributeModifier.Operation.ADD_VALUE);
        ChromedMobs.addModifier(this, Attributes.ARMOR, "chromed_polar_bear/hide", 6.0, AttributeModifier.Operation.ADD_VALUE);
        ChromedMobs.addModifier(this, Attributes.MAX_HEALTH, "chromed_polar_bear/muscle", 10.0, AttributeModifier.Operation.ADD_VALUE);
        setHealth(getMaxHealth());
        equipped = true;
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
