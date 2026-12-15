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
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * An elite guard: an iron golem rebuilt around an iridium frame. Forty percent bigger, slow, with twice
 * the health and a crushing blow. It guards villages, and in a clinic bunker it's the security guard
 * and attacks anyone who comes in. It always drops iridium scrap.
 */
public class IridiumGolem extends IronGolem implements Chromed {
    /** 40% bigger: big enough to stand out, small enough for a four-block room. */
    public static final double SCALE_BONUS = 0.4;

    /** True for the guard of a clinic bunker, which attacks anyone who comes in. */
    private boolean guard;

    private List<ItemStack> implants = new ArrayList<>();
    private boolean equipped;

    public IridiumGolem(EntityType<? extends IronGolem> type, Level level) {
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
        if (implants.isEmpty()) implants = ChromedMobs.stacks(ModItems.LINEAR_FRAME, ModItems.METAL_PLATING, ModItems.BALLISTIC_GEL);
        ChromedMobs.applyBonuses(this, implants, "iridium_golem");
        ChromedMobs.addModifier(this, Attributes.SCALE, "iridium_golem/frame", SCALE_BONUS, AttributeModifier.Operation.ADD_VALUE);
        ChromedMobs.addModifier(this, Attributes.MAX_HEALTH, "iridium_golem/frame_health", 100.0, AttributeModifier.Operation.ADD_VALUE);
        ChromedMobs.addModifier(this, Attributes.ARMOR, "iridium_golem/plating", 10.0, AttributeModifier.Operation.ADD_VALUE);
        ChromedMobs.addModifier(this, Attributes.ATTACK_DAMAGE, "iridium_golem/fists", 5.0, AttributeModifier.Operation.ADD_VALUE);
        ChromedMobs.addModifier(this, Attributes.MOVEMENT_SPEED, "iridium_golem/weight", -0.3, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        setHealth(getMaxHealth());
        equipped = true;
    }

    /** Makes it a bunker's security guard: it goes after players, not only monsters. */
    public void setGuard() {
        if (guard) return;
        guard = true;
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        setPersistenceRequired();
    }

    public boolean isGuard() {
        return guard;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        ChromedMobs.dropScavenged(this, implants, source, random);
        spawnAtLocation(new ItemStack(ModItems.IRIDIUM_SCRAP.get(), 1 + random.nextInt(2)));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Equipped", equipped);
        tag.putBoolean("Guard", guard);
        ChromedMobs.save(tag, "Implants", implants, registryAccess());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        equipped = tag.getBoolean("Equipped");
        if (tag.getBoolean("Guard")) setGuard();
        implants = ChromedMobs.load(tag, "Implants", registryAccess());
    }
}
