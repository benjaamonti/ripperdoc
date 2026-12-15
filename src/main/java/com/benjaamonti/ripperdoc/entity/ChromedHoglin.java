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
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * A hoglin with titanium tusks and plated hide: it hits harder and takes more to bring down. Out of
 * the Nether it turns into a chromed zoglin.
 */
public class ChromedHoglin extends Hoglin implements Chromed {
    public static final double ARMOR = 6.0;
    public static final double TUSK_DAMAGE = 3.0;

    private List<ItemStack> implants = new ArrayList<>();
    private boolean equipped;

    public ChromedHoglin(EntityType<? extends Hoglin> type, Level level) {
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
        if (implants.isEmpty()) implants = ChromedMobs.stacks(ModItems.SUBDERMAL_ARMOR, ModItems.MYOMER_MUSCLE, ModItems.PET_TITANIUM_JAW);
        ChromedMobs.applyBonuses(this, implants, "chromed_hoglin");
        ChromedMobs.addModifier(this, Attributes.ARMOR, "chromed_hoglin/hide", ARMOR, AttributeModifier.Operation.ADD_VALUE);
        ChromedMobs.addModifier(this, Attributes.ATTACK_DAMAGE, "chromed_hoglin/tusks", TUSK_DAMAGE, AttributeModifier.Operation.ADD_VALUE);
        ChromedMobs.addModifier(this, Attributes.MAX_HEALTH, "chromed_hoglin/muscle", 10.0, AttributeModifier.Operation.ADD_VALUE);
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
