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
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * A zombified piglin with a copper cyberarm and a pneumatic wrist: its punches hit harder and throw
 * you back. Its pack still comes when it's angry.
 */
public class ChromedZombifiedPiglin extends ZombifiedPiglin implements Chromed {
    private List<ItemStack> implants = new ArrayList<>();
    private boolean equipped;

    public ChromedZombifiedPiglin(EntityType<? extends ZombifiedPiglin> type, Level level) {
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
        if (implants.isEmpty()) implants = ChromedMobs.stacks(ModItems.COPPER_CYBERARM_RIGHT, ModItems.PNEUMATIC_WRIST, ModItems.SUBDERMAL_ARMOR);
        ChromedMobs.applyBonuses(this, implants, "chromed_zombified_piglin");
        ChromedMobs.addModifier(this, Attributes.ATTACK_DAMAGE, "chromed_zombified_piglin/arm", 3.0, AttributeModifier.Operation.ADD_VALUE);
        ChromedMobs.addModifier(this, Attributes.ATTACK_KNOCKBACK, "chromed_zombified_piglin/wrist", 1.0, AttributeModifier.Operation.ADD_VALUE);
        ChromedMobs.addModifier(this, Attributes.ARMOR, "chromed_zombified_piglin/plating", 4.0, AttributeModifier.Operation.ADD_VALUE);
        setHealth(getMaxHealth());
        equipped = true;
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
