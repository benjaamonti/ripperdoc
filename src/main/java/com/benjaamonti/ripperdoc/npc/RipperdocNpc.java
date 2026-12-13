package com.benjaamonti.ripperdoc.npc;

import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.entity.CyberZombie;
import com.benjaamonti.ripperdoc.entity.Cyberpsycho;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.InteractGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;

/**
 * A street doctor who sells parts and puts small implants in for scrap. Talk to them for their wares;
 * talk to them with an implant in hand for a quote on installing it. A visiting ripperdoc moves on
 * after a while; a resident one stays put.
 */
public class RipperdocNpc extends AbstractVillager {
    private int despawnDelay;
    private boolean resident;
    private int sales;

    /** How far from their clinic a resident ripperdoc wanders. */
    public static final int HOME_RADIUS = 5;
    /** A resident ripperdoc restocks once a day. */
    public static final int RESTOCK_TICKS = 24000;
    /** How long after the warning the cyberpsycho turns up. */
    public static final int PSYCHO_DELAY = 600;
    private static final int PSYCHO_RETRY = 200;

    @Nullable
    private BlockPos home;
    /** Where a cyberpsycho comes in, for a ripperdoc whose clinic has a way in of its own. */
    @Nullable
    private BlockPos psychoArrival;
    private int restockIn;
    private int psychoIn;

    public RipperdocNpc(EntityType<? extends RipperdocNpc> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 30.0).add(Attributes.MOVEMENT_SPEED, 0.5);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Zombie.class, 8.0f, 0.5, 0.5));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, CyberZombie.class, 10.0f, 0.5, 0.5));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Cyberpsycho.class, 16.0f, 0.5, 0.6));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Vindicator.class, 8.0f, 0.5, 0.5));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Pillager.class, 15.0f, 0.5, 0.5));
        goalSelector.addGoal(1, new PanicGoal(this, 0.5));
        goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.35));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.35));
        goalSelector.addGoal(9, new InteractGoal(this, Player.class, 3.0f, 1.0f));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Mob.class, 8.0f));
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isAlive() || isTrading() || isBaby()) return super.mobInteract(player, hand);
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof ImplantItem implant && !implant.isNatural()) {
            if (player instanceof ServerPlayer serverPlayer) RipperdocService.offerQuote(serverPlayer, this, hand);
            //? if >=26.3 {
            /*return InteractionResult.SUCCESS;
        }
            *///?} else {
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
            //?}
        if (hand == InteractionHand.MAIN_HAND) player.awardStat(Stats.TALKED_TO_VILLAGER);
        if (!level().isClientSide()) {
            if (getOffers().isEmpty()) return InteractionResult.CONSUME;
            setTradingPlayer(player);
            openTradingScreen(player, getDisplayName(), 1);
        }
        //? if >=26.3 {
        /*return InteractionResult.SUCCESS;
    }

    @Override
    protected void updateTrades(ServerLevel level) {
        *///?} else {
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override
    protected void updateTrades() {
        //?}
        RipperdocTrades.fill(getOffers(), random);
    }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
        recordSale();
        if (offer.shouldRewardExp()) {
            level().addFreshEntity(new ExperienceOrb(level(), getX(), getY() + 0.5, getZ(), 3 + random.nextInt(4)));
        }
    }

    /** Counts a trade or an install; at a clinic, every so many of them bring a cyberpsycho. */
    public void recordSale() {
        sales++;
        int every = RipperdocConfig.CYBERPSYCHO_AFTER_SALES.getAsInt();
        if (resident && every > 0 && sales % every == 0 && psychoIn == 0) {
            psychoIn = PSYCHO_DELAY;
            for (ServerPlayer player : level().getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(16))) {
                player.sendSystemMessage(Component.translatable("ripperdoc.npc.cyberpsycho_warning")
                        .withStyle(ChatFormatting.GOLD));
            }
        }
    }

    /** Ticks until a cyberpsycho comes for this ripperdoc's chrome, or 0 if none is on the way. */
    public int psychoIn() {
        return psychoIn;
    }

    public void setPsychoIn(int ticks) {
        psychoIn = ticks;
    }

    /** Trades and installs this ripperdoc has made. */
    public int sales() {
        return sales;
    }

    public boolean isResident() {
        return resident;
    }

    public void setResident(boolean resident) {
        this.resident = resident;
        if (resident) despawnDelay = 0;
    }

    /** Makes this ripperdoc live at {@code home}: they stay for good, keep near it and restock every day. */
    public void settle(BlockPos home) {
        setResident(true);
        setPersistenceRequired();
        this.home = home.immutable();
        restrictTo(this.home, HOME_RADIUS);
    }

    @Nullable
    public BlockPos home() {
        return home;
    }

    /** Has a cyberpsycho come in at {@code pos}, such as a bunker's entry hall, instead of somewhere around home. */
    public void setPsychoArrival(@Nullable BlockPos pos) {
        psychoArrival = pos == null ? null : pos.immutable();
    }

    @Nullable
    public BlockPos psychoArrival() {
        return psychoArrival;
    }

    private void sendForCyberpsycho() {
        if (!(level() instanceof ServerLevel server)) return;
        BlockPos near = home != null ? home : blockPosition();
        // One at a time: if one is already around, it's the one that was coming.
        if (!server.getEntitiesOfClass(Cyberpsycho.class, getBoundingBox().inflate(64)).isEmpty()) return;
        Cyberpsycho psycho = psychoArrival != null ? Cyberpsycho.arriveAt(server, psychoArrival, near, random) : null;
        if (psycho == null) psycho = Cyberpsycho.arrive(server, near, random);
        if (psycho == null) psychoIn = PSYCHO_RETRY;
    }

    /** Puts every trade back to unused. */
    public void restock() {
        getOffers().forEach(MerchantOffer::resetUses);
    }

    public void setDespawnDelay(int ticks) {
        despawnDelay = ticks;
    }

    public int despawnDelay() {
        return despawnDelay;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("DespawnDelay", despawnDelay);
        tag.putBoolean("Resident", resident);
        tag.putInt("Sales", sales);
        if (home != null) tag.putLong("Home", home.asLong());
        if (psychoArrival != null) tag.putLong("PsychoArrival", psychoArrival.asLong());
        tag.putInt("Restock", restockIn);
        tag.putInt("PsychoIn", psychoIn);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        despawnDelay = tag.getInt("DespawnDelay");
        resident = tag.getBoolean("Resident");
        sales = tag.getInt("Sales");
        //? if >=26.3 {
        /*tag.read("Home", com.mojang.serialization.Codec.LONG).ifPresent(packed -> {
            home = BlockPos.of(packed);
            restrictTo(home, HOME_RADIUS);
        });
        *///?} else {
        if (tag.contains("Home")) {
            home = BlockPos.of(tag.getLong("Home"));
            restrictTo(home, HOME_RADIUS);
        }
        //?}
        //? if >=26.3 {
        /*psychoArrival = tag.read("PsychoArrival", com.mojang.serialization.Codec.LONG).map(BlockPos::of).orElse(null);
        *///?} else {
        psychoArrival = tag.contains("PsychoArrival") ? BlockPos.of(tag.getLong("PsychoArrival")) : null;
        //?}
        restockIn = tag.getInt("Restock");
        psychoIn = tag.getInt("PsychoIn");
        // Doctors saved while they still dealt in emeralds or metal get a fresh table in scrap.
        if (offers != null && RipperdocTrades.outdated(offers)) offers = null;
        setAge(Math.max(0, getAge()));
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) return;
        if (!resident && despawnDelay > 0 && !isTrading() && --despawnDelay == 0) discard();
        if (psychoIn > 0 && --psychoIn == 0) sendForCyberpsycho();
        if (resident && !isTrading() && ++restockIn >= RESTOCK_TICKS) {
            restockIn = 0;
            restock();
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isTrading() ? SoundEvents.WANDERING_TRADER_TRADE : SoundEvents.WANDERING_TRADER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WANDERING_TRADER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WANDERING_TRADER_DEATH;
    }

    @Override
    protected SoundEvent getTradeUpdatedSound(boolean yes) {
        return yes ? SoundEvents.WANDERING_TRADER_YES : SoundEvents.WANDERING_TRADER_NO;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.WANDERING_TRADER_YES;
    }
}
