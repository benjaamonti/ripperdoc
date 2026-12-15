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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * A husk in isothermal plating: fire and lava don't hurt it, its hits set you alight and water doesn't
 * turn it into a zombie.
 */
public class CyberHusk extends Husk implements Chromed {
    public static final double ARMOR = 4.0;
    public static final int BURN_SECONDS = 4;

    private List<ItemStack> implants = new ArrayList<>();
    private boolean equipped;

    public CyberHusk(EntityType<? extends Husk> type, Level level) {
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
        if (implants.isEmpty()) implants = ChromedMobs.stacks(ModItems.ISOTHERMAL_PLATING, ModItems.SOLARSKIN, ModItems.SUBDERMAL_ARMOR);
        ChromedMobs.applyBonuses(this, implants, "cyber_husk");
        ChromedMobs.addModifier(this, Attributes.ARMOR, "cyber_husk/plating", ARMOR, AttributeModifier.Operation.ADD_VALUE);
        setHealth(getMaxHealth());
        equipped = true;
    }

        @Override
        public boolean doHurtTarget(Entity target) {
            boolean hit = super.doHurtTarget(target);
            if (hit) target.igniteForSeconds(BURN_SECONDS);
            return hit;
        }

        /** The plating is sealed: water doesn't turn it into a zombie. */
        @Override
        protected boolean convertsInWater() {
            return false;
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
