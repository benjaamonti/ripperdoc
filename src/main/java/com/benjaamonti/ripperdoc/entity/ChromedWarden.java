package com.benjaamonti.ripperdoc.entity;

import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.netrun.Chromed;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * A rare warden that someone chromed. Its sensor array finds you even when you make no sound or
 * can't be seen: chromatophores, invisibility, sneaking and ocelot paws don't hide you within
 * {@link #SENSOR_RANGE} blocks. It's a boss, with a boss bar, and always drops its sonar implant,
 * which nothing else carries.
 */
public class ChromedWarden extends Warden implements Chromed {
    public static final double HEALTH_BONUS = 250.0;
    public static final double ARMOR = 10.0;
    public static final double SENSOR_RANGE = 16.0;
    /** Anger added each second to every player its sensors pick up; 80 or more is angry. */
    public static final int SENSOR_ANGER = 20;

    private final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.BLUE,
            BossEvent.BossBarOverlay.NOTCHED_10);
    private List<ItemStack> implants = new ArrayList<>();
    private boolean equipped;

    public ChromedWarden(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 60;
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

    public void equip() {
        if (equipped) return;
        if (implants.isEmpty()) {
            implants = ChromedMobs.stacks(ModItems.SONAR_IMPLANT, ModItems.SUBDERMAL_ARMOR, ModItems.BALLISTIC_GEL,
                    ModItems.REINFORCED_TENDONS, ModItems.EMP_THREADING);
        }
        ChromedMobs.applyBonuses(this, implants, "chromed_warden");
        ChromedMobs.addModifier(this, Attributes.MAX_HEALTH, "chromed_warden/health", HEALTH_BONUS, AttributeModifier.Operation.ADD_VALUE);
        ChromedMobs.addModifier(this, Attributes.ARMOR, "chromed_warden/plating", ARMOR, AttributeModifier.Operation.ADD_VALUE);
        setHealth(getMaxHealth());
        equipped = true;
    }

    @Override
    public void tick() {
        if (!equipped && !level().isClientSide) equip();
        super.tick();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 20 == 0 && !isNoAi()) sense();
        bossBar.setProgress(getHealth() / getMaxHealth());
    }

    /** The sensor sweep: every player in range counts as heard, however quiet or hidden. */
    public void sense() {
        for (Player player : sensed()) {
            if (canTargetEntity(player)) increaseAngerAt(player, SENSOR_ANGER, false);
        }
    }

    /** The players in sensor range, seen or not. */
    public List<Player> sensed() {
        return level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(SENSOR_RANGE),
                p -> p.distanceTo(this) <= SENSOR_RANGE);
    }

    /** Other wardens are kin, chromed or not. */
    @Override
    public boolean canTargetEntity(@Nullable Entity entity) {
        return super.canTargetEntity(entity) && !(entity instanceof Warden);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override
    public void setCustomName(@Nullable net.minecraft.network.chat.Component name) {
        super.setCustomName(name);
        bossBar.setName(getDisplayName());
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        // The sonar always drops, clean: it's the trophy. One of the rest may come along, scavenged.
        List<ItemStack> rest = new ArrayList<>();
        for (ItemStack stack : implants) {
            if (stack.is(ModItems.SONAR_IMPLANT.get())) spawnAtLocation(stack.copyWithCount(1));
            else if (stack.getItem() instanceof ImplantItem) rest.add(stack);
        }
        ChromedMobs.dropScavenged(this, rest, source, random);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Equipped", equipped);
        tag.put("Implants", ChromedMobs.save(implants, registryAccess()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        equipped = tag.getBoolean("Equipped");
        implants = ChromedMobs.load(tag, "Implants", registryAccess());
        if (hasCustomName()) bossBar.setName(getDisplayName());
    }
}
