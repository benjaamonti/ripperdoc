package com.benjaamonti.ripperdoc.implant;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.network.ModNetwork;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Neural processor, kerenzikov, berserk, eye of defender and IDEM, adapted from Cybernetics.
 * The ramdeck's RAM lives in {@link com.benjaamonti.ripperdoc.netrun.Netrunning}.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class BrainUpgrades {
    private BrainUpgrades() {}

    private static final String TAG = Ripperdoc.MOD_ID + "_brain";

    private static CompoundTag tag(Player player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(TAG)) data.put(TAG, new CompoundTag());
        return data.getCompound(TAG);
    }

    /** Hits a reflex or blink can get away from: someone or something did it, and it isn't the world. */
    public static boolean isAvoidable(DamageSource source) {
        if (source.getEntity() == null && source.getDirectEntity() == null) return false;
        return !source.is(DamageTypeTags.IS_FIRE) && !source.is(DamageTypeTags.IS_FALL) && !source.is(DamageTypeTags.IS_DROWNING)
                && !source.is(DamageTypeTags.IS_FREEZING) && !source.is(DamageTypeTags.IS_EXPLOSION)
                && !source.is(DamageTypeTags.IS_LIGHTNING) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    // ---- Neural processor ----

    public static final double LEARN_BONUS = 0.5;
    private static final Map<UUID, Long> PICKUP_TICK = new HashMap<>();

    @SubscribeEvent
    public static void onPickupXp(PlayerXpEvent.PickupXp event) {
        if (!event.getEntity().level().isClientSide()) {
            PICKUP_TICK.put(event.getEntity().getUUID(), event.getEntity().level().getGameTime());
        }
    }

    /** Experience from orbs is worth half again as much. */
    @SubscribeEvent
    public static void onXpChange(PlayerXpEvent.XpChange event) {
        Player player = event.getEntity();
        Long tick = PICKUP_TICK.remove(player.getUUID());
        if (tick == null || tick != player.level().getGameTime() || event.getAmount() <= 0) return;
        if (!Implants.isActive(player, ModItems.NEURAL_PROCESSOR)) return;
        event.setAmount(boosted(event.getAmount(), player.getRandom().nextDouble()));
    }

    /** The amount with the learning bonus, a fraction rounded up when the roll falls under it. */
    public static int boosted(int amount, double roll) {
        double bonus = amount * LEARN_BONUS;
        int whole = (int) bonus;
        return amount + whole + (roll < bonus - whole ? 1 : 0);
    }

    // ---- Kerenzikov ----

    public static final float KERENZIKOV_CHANCE = 0.25f;
    public static final int KERENZIKOV_COOLDOWN = 10;
    public static final double KERENZIKOV_PUSH = 0.65;

    @SubscribeEvent
    public static void onKerenzikov(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (kerenzikov(player, event.getSource(), player.getRandom().nextFloat())) event.setCanceled(true);
    }

    /** Sidesteps the hit if the reflexes fire. Returns true when the hit missed. */
    public static boolean kerenzikov(ServerPlayer player, DamageSource source, float roll) {
        if (!Implants.isActive(player, ModItems.KERENZIKOV) || !isAvoidable(source) || player.isPassenger()) return false;
        long now = player.level().getGameTime();
        CompoundTag tag = tag(player);
        if (now - tag.getLong("kerenzikov") < KERENZIKOV_COOLDOWN && tag.contains("kerenzikov")) return false;
        if (roll >= KERENZIKOV_CHANCE) return false;
        tag.putLong("kerenzikov", now);

        Entity attacker = source.getDirectEntity() != null ? source.getDirectEntity() : source.getEntity();
        Vec3 away = attacker == null ? player.getLookAngle() : player.position().subtract(attacker.position());
        away = new Vec3(away.x, 0, away.z);
        if (away.lengthSqr() < 1.0e-4) away = new Vec3(1, 0, 0);
        away = away.normalize();
        // Sideways out of the line of attack, a little back.
        Vec3 side = new Vec3(-away.z, 0, away.x);
        if (player.getRandom().nextBoolean()) side = side.reverse();
        Vec3 push = side.add(away.scale(0.4)).normalize().scale(KERENZIKOV_PUSH);
        player.push(push.x, 0.1, push.z);
        player.hurtMarked = true;
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.6f, 1.8f);
        ModNetwork.sendIfListening(player, ModNetwork.Dodged.INSTANCE);
        return true;
    }

    // ---- Berserk ----

    public static final float BERSERK_THRESHOLD = 0.25f;
    public static final int BERSERK_TICKS = 30 * 20;
    public static final int BERSERK_COOLDOWN = 4 * 60 * 20;
    /** Energy a rage burns each second, on top of the implant's idle draw. */
    public static final int BERSERK_ENERGY = 8;

    @SubscribeEvent
    public static void onBerserk(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.isAlive()) berserk(player);
    }

    /** Starts a rage when the player is badly hurt and the implant is ready. Returns true if it started. */
    public static boolean berserk(ServerPlayer player) {
        if (!Implants.isActive(player, ModItems.BERSERK)) return false;
        if (player.getHealth() > player.getMaxHealth() * BERSERK_THRESHOLD) return false;
        long now = player.level().getGameTime();
        CompoundTag tag = tag(player);
        if (tag.contains("berserk_ready") && now < tag.getLong("berserk_ready")) return false;
        tag.putLong("berserk_ready", now + BERSERK_COOLDOWN);
        tag.putLong("berserk_until", now + BERSERK_TICKS);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, BERSERK_TICKS, 1));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, BERSERK_TICKS, 1));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 0.7f, 1.3f);
        player.displayClientMessage(Component.translatable("ripperdoc.berserk.start"), true);
        return true;
    }

    public static boolean isRaging(Player player) {
        CompoundTag tag = tag(player);
        return tag.contains("berserk_until") && player.level().getGameTime() < tag.getLong("berserk_until");
    }

    /** A rage burns energy every second; without it the rage ends. */
    public static void berserkTick(ServerPlayer player, ItemStack stack, boolean active) {
        if (!isRaging(player)) return;
        if (active && CyberwareManager.drawEnergy(player, BERSERK_ENERGY)) return;
        endRage(player);
    }

    public static void endRage(ServerPlayer player) {
        tag(player).remove("berserk_until");
        player.removeEffect(MobEffects.DAMAGE_BOOST);
        player.removeEffect(MobEffects.MOVEMENT_SPEED);
    }

    // ---- Eye of defender ----

    public static final double BLINK_RANGE = 16.0;
    public static final int BLINK_ATTEMPTS = 32;
    public static final int BLINK_COOLDOWN = 20;

    @SubscribeEvent
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        HitResult hit = event.getRayTraceResult();
        if (hit.getType() != HitResult.Type.ENTITY || !(((EntityHitResult) hit).getEntity() instanceof ServerPlayer player)) return;
        Projectile projectile = event.getProjectile();
        if (projectile.getOwner() == player) return;
        if (blinkAway(player)) {
            event.setCanceled(true);
            projectile.discard();
        }
    }

    /** Projectiles that got through some other way, like a hit already in flight. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onProjectileHurt(LivingIncomingDamageEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(event.getSource().getDirectEntity() instanceof Projectile projectile) || projectile.getOwner() == player) return;
        if (blinkAway(player)) {
            event.setCanceled(true);
            projectile.discard();
        }
    }

    /** Blinks like an enderman to a safe spot nearby. Returns true if the player moved. */
    public static boolean blinkAway(ServerPlayer player) {
        if (!Implants.isActive(player, ModItems.EYE_OF_DEFENDER) || player.isPassenger()) return false;
        long now = player.level().getGameTime();
        CompoundTag tag = tag(player);
        if (tag.contains("blink") && now - tag.getLong("blink") < BLINK_COOLDOWN) return false;

        double fromX = player.getX(), fromY = player.getY(), fromZ = player.getZ();
        for (int i = 0; i < BLINK_ATTEMPTS; i++) {
            double x = fromX + (player.getRandom().nextDouble() - 0.5) * BLINK_RANGE;
            double y = fromY + player.getRandom().nextInt((int) BLINK_RANGE) - BLINK_RANGE / 2;
            double z = fromZ + (player.getRandom().nextDouble() - 0.5) * BLINK_RANGE;
            var teleport = EventHooks.onEnderTeleport(player, x, y, z);
            if (teleport.isCanceled()) return false;
            //? if >=26.3 {
            /*if (player.randomTeleport(teleport.getTargetX(), teleport.getTargetY(), teleport.getTargetZ(), true, net.minecraft.tags.BlockTags.CONSUMABLE_DOES_NOT_TELEPORT_TO)) {
            *///?} else {
            if (player.randomTeleport(teleport.getTargetX(), teleport.getTargetY(), teleport.getTargetZ(), true)) {
            //?}
                tag.putLong("blink", now);
                player.level().playSound(null, fromX, fromY, fromZ, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1f, 1f);
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1f, 1f);
                ModNetwork.sendIfListening(player, ModNetwork.Dodged.INSTANCE);
                return true;
            }
        }
        return false;
    }

    // ---- IDEM ----

    public static final int IDEM_ENERGY = 50;
    public static final int IDEM_RETURN = 15 * 20;
    public static final int IDEM_COOLDOWN = 30 * 20;
    /** Only a hit that would leave you this hurt, as a share of your maximum health, sends you out. */
    public static final float IDEM_THRESHOLD = 0.3f;
    private static final int IDEM_SEARCH = 16;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onIdem(LivingIncomingDamageEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.getHealth() - event.getAmount() > player.getMaxHealth() * IDEM_THRESHOLD) return;
        if (idem(player, event.getSource()) == IdemResult.SHIFTED) event.setCanceled(true);
    }

    public enum IdemResult { SHIFTED, NOT_ACTIVE, COOLDOWN, ALREADY_OUT, NO_ENERGY, NO_SPOT, UNAVOIDABLE }

    /** Shifts the player out of this dimension for a while, if it can. */
    public static IdemResult idem(ServerPlayer player, DamageSource source) {
        if (!Implants.isActive(player, ModItems.IDEM)) return IdemResult.NOT_ACTIVE;
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return IdemResult.UNAVOIDABLE;
        CompoundTag tag = tag(player);
        if (tag.contains("idem_origin")) return IdemResult.ALREADY_OUT;
        long now = player.level().getGameTime();
        if (tag.contains("idem_ready") && now < tag.getLong("idem_ready")) return IdemResult.COOLDOWN;

        ServerLevel from = player.serverLevel();
        ServerLevel to = player.level().getServer().getLevel(destination(from.dimension()));
        if (to == null) return IdemResult.NO_SPOT;
        double scale = from.dimensionType().coordinateScale() / to.dimensionType().coordinateScale();
        BlockPos spot = findSpot(to, BlockPos.containing(player.getX() * scale, player.getY(), player.getZ() * scale));
        if (spot == null) return IdemResult.NO_SPOT;
        if (!CyberwareManager.drawEnergy(player, IDEM_ENERGY)) return IdemResult.NO_ENERGY;

        CompoundTag origin = new CompoundTag();
        origin.putString("dimension", from.dimension().location().toString());
        origin.putDouble("x", player.getX());
        origin.putDouble("y", player.getY());
        origin.putDouble("z", player.getZ());
        tag.put("idem_origin", origin);
        tag.putInt("idem_return", IDEM_RETURN);
        tag.putLong("idem_ready", now + IDEM_COOLDOWN);

        from.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.25f, 1.6f);
        //? if >=26.3 {
        /*player.teleportTo(to, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, java.util.Set.of(), player.getYRot(), player.getXRot(), true);
        *///?} else {
        player.teleportTo(to, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, player.getYRot(), player.getXRot());
        //?}
        player.invulnerableTime = 40;
        player.displayClientMessage(Component.translatable("ripperdoc.idem.out"), true);
        return IdemResult.SHIFTED;
    }

    /** The overworld sends you to the Nether; anywhere else sends you to the overworld. */
    public static ResourceKey<Level> destination(ResourceKey<Level> from) {
        return from == Level.OVERWORLD ? Level.NETHER : Level.OVERWORLD;
    }

    public static boolean isOut(Player player) {
        return tag(player).contains("idem_origin");
    }

    /** Ticks left before IDEM brings the player back, or 0 when they're home. */
    public static int ticksUntilReturn(Player player) {
        return isOut(player) ? tag(player).getInt("idem_return") : 0;
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isOut(player)) return;
        CompoundTag tag = tag(player);
        int left = tag.getInt("idem_return") - 1;
        if (left > 0) {
            tag.putInt("idem_return", left);
        } else {
            bringBack(player);
        }
    }

    /** Puts the player back where IDEM took them from. */
    public static void bringBack(ServerPlayer player) {
        CompoundTag tag = tag(player);
        CompoundTag origin = tag.getCompound("idem_origin");
        tag.remove("idem_origin");
        tag.remove("idem_return");
        ResourceLocation id = ResourceLocation.tryParse(origin.getString("dimension"));
        ServerLevel level = id == null ? null : player.level().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (level == null) level = player.level().getServer().overworld();
        //? if >=26.3 {
        /*player.teleportTo(level, origin.getDouble("x"), origin.getDouble("y"), origin.getDouble("z"), java.util.Set.of(), player.getYRot(), player.getXRot(), true);
        *///?} else {
        player.teleportTo(level, origin.getDouble("x"), origin.getDouble("y"), origin.getDouble("z"), player.getYRot(), player.getXRot());
        //?}
        player.invulnerableTime = 20;
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.25f, 0.8f);
        player.displayClientMessage(Component.translatable("ripperdoc.idem.back"), true);
    }

    /** Dying out there ends the trip; you respawn as usual. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isOut(player)) {
            tag(player).remove("idem_origin");
            tag(player).remove("idem_return");
        }
    }

    /** The nearest place to stand around the point, or null if there's none close by. */
    @Nullable
    public static BlockPos findSpot(ServerLevel level, BlockPos around) {
        int minY = level.getMinBuildHeight() + 1;
        // The Nether's roof is solid bedrock; stay under it.
        int maxY = level.dimensionType().hasCeiling() ? level.getMinBuildHeight() + level.getLogicalHeight() - 3 : level.getMaxBuildHeight() - 2;
        for (int r = 0; r <= IDEM_SEARCH; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int x = around.getX() + dx, z = around.getZ() + dz;
                    BlockPos found = level.dimensionType().hasCeiling()
                            ? nearestInColumn(level, x, z, Math.min(maxY, Math.max(minY, around.getY())), minY, maxY)
                            : surface(level, x, z, minY, maxY);
                    if (found != null) return found;
                }
            }
        }
        return null;
    }

    @Nullable
    private static BlockPos surface(ServerLevel level, int x, int z, int minY, int maxY) {
        level.getChunk(x >> 4, z >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y < minY || y > maxY) return null;
        BlockPos pos = new BlockPos(x, y, z);
        return canStand(level, pos) ? pos : null;
    }

    @Nullable
    private static BlockPos nearestInColumn(ServerLevel level, int x, int z, int startY, int minY, int maxY) {
        level.getChunk(x >> 4, z >> 4);
        for (int d = 0; d <= maxY - minY; d++) {
            int up = startY + d, down = startY - d;
            if (up <= maxY && canStand(level, new BlockPos(x, up, z))) return new BlockPos(x, up, z);
            if (d > 0 && down >= minY && canStand(level, new BlockPos(x, down, z))) return new BlockPos(x, down, z);
            if (up > maxY && down < minY) break;
        }
        return null;
    }

    /** Solid ground below, room for a player, and nothing that burns or drowns. */
    public static boolean canStand(Level level, BlockPos feet) {
        BlockPos below = feet.below();
        BlockState ground = level.getBlockState(below);
        if (!ground.isFaceSturdy(level, below, net.minecraft.core.Direction.UP)) return false;
        if (ground.is(Blocks.MAGMA_BLOCK) || ground.is(Blocks.CAMPFIRE) || ground.is(Blocks.SOUL_CAMPFIRE)
                || ground.is(Blocks.BEDROCK)) return false;
        for (BlockPos pos : new BlockPos[] {feet, feet.above()}) {
            BlockState state = level.getBlockState(pos);
            if (!state.getCollisionShape(level, pos).isEmpty() || !state.getFluidState().isEmpty()) return false;
            if (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)) return false;
        }
        return !level.getFluidState(below).is(FluidTags.LAVA);
    }
}
