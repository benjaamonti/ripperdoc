package com.benjaamonti.ripperdoc.grapple;

import com.benjaamonti.ripperdoc.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The tip of the monowire. It flies like a thrown item until it hits a block, then anchors there
 * and holds the line at a set length. {@link Grapple} does the swinging and climbing.
 *
 * <p>The anchoring and line handling are adapted from Yori3o's Grappling Hooks by yori3o (MIT).
 */
public class MonowireHook extends ThrowableProjectile {
    private static final EntityDataAccessor<Boolean> ANCHORED =
            SynchedEntityData.defineId(MonowireHook.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> LENGTH =
            SynchedEntityData.defineId(MonowireHook.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> RANGE =
            SynchedEntityData.defineId(MonowireHook.class, EntityDataSerializers.INT);

    /** Fired with no block below this means the anchor block is gone. */
    private static final BlockPos NO_BLOCK = new BlockPos(0, Integer.MIN_VALUE / 2, 0);
    private static final double SPEED = 2.4;

    private BlockPos anchorBlock = NO_BLOCK;
    private float hitDamage;

    public MonowireHook(EntityType<? extends MonowireHook> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public MonowireHook(Level level, Player owner, int range, float hitDamage) {
        this(ModEntities.MONOWIRE_HOOK.get(), level);
        setOwner(owner);
        setPos(owner.getX(), owner.getEyeY() - 0.1, owner.getZ());
        entityData.set(RANGE, range);
        this.hitDamage = hitDamage;
        setDeltaMovement(owner.getLookAngle().scale(SPEED));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ANCHORED, false);
        builder.define(LENGTH, 0.0f);
        builder.define(RANGE, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved() || level().isClientSide()) return;

        Player owner = playerOwner();
        if (owner == null || !owner.isAlive() || owner.isRemoved() || owner.level() != level()
                || !Grapple.canHold(owner) || distanceTo(owner) > range() + 2) {
            discard();
            return;
        }
        if (isAnchored() && anchorBlock != NO_BLOCK && level().getBlockState(anchorBlock).isAir()) {
            // The block it held on to was broken.
            discard();
            return;
        }
        if (!isAnchored() && tickCount > 40) {
            // Flew its whole range without catching anything.
            Grapple.retract(owner);
        }
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        if (isAnchored() || entity == getOwner() || !entity.isAlive()) return false;
        if (entity.getFirstPassenger() == getOwner()) return false;
        return entity instanceof LivingEntity;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!level().isClientSide() && result.getEntity() instanceof LivingEntity living) {
            living.hurt(damageSources().thrown(this, getOwner()), hitDamage);
            setDeltaMovement(getDeltaMovement().scale(0.25));
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (level().isClientSide()) return;
        Player owner = playerOwner();
        if (owner == null) return;

        anchorBlock = result.getBlockPos();
        BlockState state = level().getBlockState(anchorBlock);
        level().playSound(null, getX(), getY(), getZ(), state.getSoundType().getHitSound(), SoundSource.PLAYERS, 0.3f, 1.2f);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.5f, 1.8f);

        setDeltaMovement(Vec3.ZERO);
        setPos(result.getLocation());
        setNoGravity(true);
        entityData.set(ANCHORED, true);
        setLength((float) owner.getEyePosition().distanceTo(result.getLocation()));
    }

    public boolean isAnchored() {
        return entityData.get(ANCHORED);
    }

    public float length() {
        return entityData.get(LENGTH);
    }

    public void setLength(float length) {
        entityData.set(LENGTH, length);
    }

    public int range() {
        return entityData.get(RANGE);
    }

    @Nullable
    public Player playerOwner() {
        return getOwner() instanceof Player player ? player : null;
    }

    @Override
    public void setOwner(@Nullable Entity owner) {
        super.setOwner(owner);
        if (owner instanceof Player player) Grapple.state(player).hook = this;
    }

    @Override
    public void remove(RemovalReason reason) {
        Player owner = playerOwner();
        if (owner != null && Grapple.state(owner).hook == this) Grapple.state(owner).hook = null;
        super.remove(reason);
    }

    /** The line is part of the player's body, so it never stays in the world on its own. */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    protected Entity.MovementEmission getMovementEmission() {
        return Entity.MovementEmission.NONE;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}
}
