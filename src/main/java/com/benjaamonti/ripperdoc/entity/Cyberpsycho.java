package com.benjaamonti.ripperdoc.entity;

import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.fabrication.Components;
import com.benjaamonti.ripperdoc.netrun.Chromed;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import com.benjaamonti.ripperdoc.registry.ModItems;
import com.benjaamonti.ripperdoc.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Someone who took on more chrome than their mind could hold. One comes for a clinic's ripperdoc
 * once the clinic has done enough business. It's a boss: it lunges across the gap to whoever it's
 * fighting, and below half health it loses what restraint it had left. It always drops military-grade
 * implants, and now and then its psycho drive, which nothing else carries.
 */
public class Cyberpsycho extends Monster implements Chromed {
    public static final double MAX_HEALTH = 180.0;
    /** How many military-grade implants it always drops. */
    public static final int MILITARY_DROPS = 2;
    /** Chance it drops its psycho drive. */
    public static final float PSYCHO_DRIVE_CHANCE = 0.15f;
    /** Lunges only at targets this far away or further, and no further than {@link #LUNGE_MAX}. */
    public static final double LUNGE_MIN = 4.0;
    public static final double LUNGE_MAX = 14.0;
    public static final int LUNGE_COOLDOWN = 100;
    public static final int FRENZY_LUNGE_COOLDOWN = 50;

    private final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.RED,
            BossEvent.BossBarOverlay.NOTCHED_10);
    private List<ItemStack> implants = new ArrayList<>();
    private boolean equipped;
    private boolean frenzy;
    private int lungeCooldown = 40;
    /** A weaker one sent with a containment squad: half the health and nothing worth taking off it. */
    private boolean lesser;

    public Cyberpsycho(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 80;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, 9.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.7)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 12.0f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public List<ItemStack> implants() {
        return implants;
    }

    public boolean isLesser() {
        return lesser;
    }

    /** Makes this a lesser cyberpsycho. Call before {@link #equip()}. */
    public void makeLesser() {
        lesser = true;
        java.util.Objects.requireNonNull(getAttribute(Attributes.MAX_HEALTH)).setBaseValue(MAX_HEALTH / 2);
        xpReward = 20;
    }

    public boolean isFrenzied() {
        return frenzy;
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
            implants = ChromedMobs.stacks(ModItems.PSYCHO_DRIVE, ModItems.TITANIUM_MANTIS_BLADE, ModItems.SUBDERMAL_ARMOR,
                    ModItems.REINFORCED_TENDONS, ModItems.WIRED_REFLEXES);
        }
        ChromedMobs.applyBonuses(this, implants, "cyberpsycho");
        // The blades show in its hands; they're part of it, so they never drop.
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.TITANIUM_MANTIS_BLADE.get()));
        setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(ModItems.TITANIUM_MANTIS_BLADE.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0);
        setDropChance(EquipmentSlot.OFFHAND, 0);
        setHealth(getMaxHealth());
        equipped = true;
    }

    @Override
    public void tick() {
        if (!equipped && !level().isClientSide()) equip();
        super.tick();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bossBar.setProgress(getHealth() / getMaxHealth());
        if (!frenzy && getHealth() < getMaxHealth() / 2) enterFrenzy();
        if (lungeCooldown > 0) lungeCooldown--;
        LivingEntity target = getTarget();
        if (lungeCooldown == 0 && target != null && target.isAlive() && onGround() && hasLineOfSight(target)) {
            double distance = distanceTo(target);
            if (distance >= LUNGE_MIN && distance <= LUNGE_MAX) lungeAt(target);
        }
    }

    /** Throws itself across the gap at the target. */
    public void lungeAt(LivingEntity target) {
        Vec3 to = target.position().subtract(position());
        Vec3 flat = new Vec3(to.x, 0, to.z).normalize();
        double speed = Mth.clamp(to.horizontalDistance() * 0.16, 0.8, 1.8);
        setDeltaMovement(flat.x * speed, 0.42, flat.z * speed);
        hasImpulse = true;
        lungeCooldown = frenzy ? FRENZY_LUNGE_COOLDOWN : LUNGE_COOLDOWN;
        level().playSound(null, getX(), getY(), getZ(), ModSounds.SANDEVISTAN_ON.get(), SoundSource.HOSTILE, 0.8f, 1.3f);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1, getZ(), 12, 0.3, 0.5, 0.3, 0.1);
        }
    }

    /** Below half health it stops holding back: faster, and lunging twice as often. */
    private void enterFrenzy() {
        frenzy = true;
        ChromedMobs.addModifier(this, Attributes.MOVEMENT_SPEED, "cyberpsycho/frenzy", 0.25,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        ChromedMobs.addModifier(this, Attributes.ATTACK_DAMAGE, "cyberpsycho/frenzy", 3.0,
                AttributeModifier.Operation.ADD_VALUE);
        lungeCooldown = Math.min(lungeCooldown, 10);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.2f, 1.3f);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.ANGRY_VILLAGER, getX(), getY() + 2, getZ(), 6, 0.4, 0.3, 0.4, 0);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        // Now and then a piece of its own chrome comes off too; the psycho drive has its own chance below.
        ChromedMobs.dropExtras(this, implants.stream().filter(stack -> !stack.is(ModItems.PSYCHO_DRIVE.get())).toList(), source, random);
        if (lesser) return;
        // What's left of its mind: the way to the full borg conversion.
        spawnAtLocation(new ItemStack(ModItems.NEURAL_CORE.get()));
        for (ItemStack stack : militaryDrops(random)) spawnAtLocation(stack);
        if (random.nextFloat() < PSYCHO_DRIVE_CHANCE) spawnAtLocation(new ItemStack(ModItems.PSYCHO_DRIVE.get()));
        // Metal it tore out of the clinic, and the scrap of everything it ripped out of people:
        // what a ripperdoc takes as payment.
        spawnAtLocation(new ItemStack(ModItems.TITANIUM_INGOT.get(), 2 + random.nextInt(3)));
        spawnAtLocation(new ItemStack(ModItems.IRIDIUM_INGOT.get()));
        for (ItemStack scrap : scrapDrops(random)) spawnAtLocation(scrap);
    }

    /** 3 to 5 broken chips, 1 or 2 burnt circuits and a damaged core. */
    public static List<ItemStack> scrapDrops(RandomSource random) {
        return List.of(new ItemStack(ModItems.BROKEN_CHIP.get(), 3 + random.nextInt(3)),
                new ItemStack(ModItems.BURNT_CIRCUIT.get(), 1 + random.nextInt(2)),
                new ItemStack(ModItems.DAMAGED_CORE.get()));
    }

    /** Implants that can be built, picked at random, distinct, all military-grade and new. */
    public static List<ItemStack> militaryDrops(RandomSource random) {
        List<Item> pool = new ArrayList<>();
        for (Item item : Components.blueprintable()) {
            if (item instanceof ImplantItem implant && !implant.isMounted() && implant.essential() == null) pool.add(item);
        }
        List<ItemStack> drops = new ArrayList<>();
        for (int i = 0; i < MILITARY_DROPS && !pool.isEmpty(); i++) {
            drops.add(ImplantItem.militaryGrade(new ItemStack(pool.remove(random.nextInt(pool.size())))));
        }
        return drops;
    }

    /**
     * Brings a cyberpsycho to somewhere around {@code near}, on open ground 10 to 20 blocks away,
     * and warns players close by. Returns null if there's nowhere to put it.
     */
    @Nullable
    public static Cyberpsycho arrive(ServerLevel level, BlockPos near, RandomSource random) {
        for (int i = 0; i < 16; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            int r = 10 + random.nextInt(11);
            int x = near.getX() + (int) Math.round(Math.cos(angle) * r);
            int z = near.getZ() + (int) Math.round(Math.sin(angle) * r);
            Cyberpsycho psycho = spawnAt(level, new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z), near);
            if (psycho != null) return psycho;
        }
        return null;
    }

    /**
     * Brings a cyberpsycho in at a set spot, such as the entry hall of an underground clinic, or right
     * next to it if something is in the way, and warns players around {@code near}. Returns null if
     * there's no room there.
     */
    @Nullable
    public static Cyberpsycho arriveAt(ServerLevel level, BlockPos spot, BlockPos near, RandomSource random) {
        if (!level.isLoaded(spot)) return null;
        for (int i = 0; i < 9; i++) {
            BlockPos pos = i == 0 ? spot : spot.offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
            Cyberpsycho psycho = spawnAt(level, pos, near);
            if (psycho != null) return psycho;
        }
        return null;
    }

    @Nullable
    private static Cyberpsycho spawnAt(ServerLevel level, BlockPos pos, BlockPos near) {
        if (!SpawnPlacementTypes.ON_GROUND.isSpawnPositionOk(level, pos, ModEntities.CYBERPSYCHO.get())) return null;
        if (!level.noCollision(ModEntities.CYBERPSYCHO.get().getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) return null;
        Cyberpsycho psycho = ModEntities.CYBERPSYCHO.get().spawn(level, pos, MobSpawnType.EVENT);
        if (psycho == null) return null;
        for (ServerPlayer player : level.getPlayers(p -> p.distanceToSqr(Vec3.atCenterOf(near)) < 64 * 64)) {
            player.sendSystemMessage(Component.translatable("ripperdoc.cyberpsycho.arrives")
                    .withStyle(net.minecraft.ChatFormatting.RED));
        }
        level.playSound(null, pos, SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 2.0f, 0.8f);
        return psycho;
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
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        bossBar.setName(getDisplayName());
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PIGLIN_BRUTE_ANGRY;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Equipped", equipped);
        tag.putBoolean("Frenzy", frenzy);
        if (lesser) tag.putBoolean("Lesser", true);
        ChromedMobs.save(tag, "Implants", implants, registryAccess());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        equipped = tag.getBoolean("Equipped");
        frenzy = tag.getBoolean("Frenzy");
        lesser = tag.getBoolean("Lesser");
        implants = ChromedMobs.load(tag, "Implants", registryAccess());
        if (hasCustomName()) bossBar.setName(getDisplayName());
    }
}
