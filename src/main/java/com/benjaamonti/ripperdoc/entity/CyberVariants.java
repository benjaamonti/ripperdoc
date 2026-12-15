package com.benjaamonti.ripperdoc.entity;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ServerLevelAccessor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The chromed variants of vanilla mobs. They never take an ordinary mob's place: when one of these
 * vanilla mobs spawns, now and then a chromed one spawns beside it as well. They have no spawn weight
 * of their own, so the ordinary spawns stay exactly as they were.
 *
 * <p>Also here: a chromed hoglin or scrap piglin that rots in the overworld keeps its chrome, a netrunner
 * evoker's vexes come as drones, and a cyber drowned's trident shocks what it hits.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class CyberVariants {
    public record Variant(Supplier<? extends EntityType<? extends Mob>> type, ModConfigSpec.DoubleValue chance) {}

    private record Pending(Mob original, EntityType<? extends Mob> type, MobSpawnType reason) {}

    private static final List<Pending> PENDING = new ArrayList<>();
    @Nullable
    private static Map<EntityType<?>, Variant> variants;

    private CyberVariants() {}

    /** The vanilla mob each variant goes with. */
    public static Map<EntityType<?>, Variant> variants() {
        if (variants == null) {
            variants = Map.ofEntries(
                    Map.entry(EntityType.HUSK, new Variant(ModEntities.CYBER_HUSK, RipperdocConfig.CYBER_HUSK_CHANCE)),
                    Map.entry(EntityType.DROWNED, new Variant(ModEntities.CYBER_DROWNED, RipperdocConfig.CYBER_DROWNED_CHANCE)),
                    Map.entry(EntityType.WITHER_SKELETON, new Variant(ModEntities.CHROMED_WITHER_SKELETON, RipperdocConfig.CHROMED_WITHER_SKELETON_CHANCE)),
                    Map.entry(EntityType.WITCH, new Variant(ModEntities.BIOHACKER_WITCH, RipperdocConfig.BIOHACKER_WITCH_CHANCE)),
                    Map.entry(EntityType.VINDICATOR, new Variant(ModEntities.MANTIS_VINDICATOR, RipperdocConfig.MANTIS_VINDICATOR_CHANCE)),
                    Map.entry(EntityType.EVOKER, new Variant(ModEntities.NETRUNNER_EVOKER, RipperdocConfig.NETRUNNER_EVOKER_CHANCE)),
                    Map.entry(EntityType.HOGLIN, new Variant(ModEntities.CHROMED_HOGLIN, RipperdocConfig.CHROMED_HOGLIN_CHANCE)),
                    Map.entry(EntityType.PIGLIN, new Variant(ModEntities.SCRAP_PIGLIN, RipperdocConfig.SCRAP_PIGLIN_CHANCE)),
                    Map.entry(EntityType.ZOMBIFIED_PIGLIN, new Variant(ModEntities.CHROMED_ZOMBIFIED_PIGLIN, RipperdocConfig.CHROMED_ZOMBIFIED_PIGLIN_CHANCE)),
                    Map.entry(EntityType.POLAR_BEAR, new Variant(ModEntities.CHROMED_POLAR_BEAR, RipperdocConfig.CHROMED_POLAR_BEAR_CHANCE)),
                    Map.entry(EntityType.IRON_GOLEM, new Variant(ModEntities.IRIDIUM_GOLEM, RipperdocConfig.IRIDIUM_GOLEM_CHANCE)));
        }
        return variants;
    }

    /**
     * Which spawns bring a variant along: natural ones, world generation and structures, raids, and for
     * the iron golem a village calling one up. Spawners, eggs, commands and breeding never do.
     */
    public static boolean bringsVariant(Mob mob, MobSpawnType reason) {
        if (reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION || reason == MobSpawnType.STRUCTURE) return true;
        if (reason == MobSpawnType.EVENT) return mob instanceof Raider raider && raider.getCurrentRaid() != null;
        return reason == MobSpawnType.MOB_SUMMONED && mob.getType() == EntityType.IRON_GOLEM;
    }

    @SubscribeEvent
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (event.isSpawnCancelled() || !RipperdocConfig.IMPLANTED_MOBS.get()) return;
        Mob mob = event.getEntity();
        Variant variant = variants().get(mob.getType());
        if (variant == null || !bringsVariant(mob, event.getSpawnType())) return;
        if (!MobReplacements.roll(mob.getRandom(), variant.chance().get())) return;
        if (event.getLevel() instanceof ServerLevel) {
            // In a running world the spawn may still fail its checks, so wait until the mob is really in.
            PENDING.add(new Pending(mob, variant.type().get(), event.getSpawnType()));
        } else {
            spawnBeside(event.getLevel(), mob, variant.type().get(), event.getSpawnType());
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) return;
        List<Pending> due = new ArrayList<>(PENDING);
        PENDING.clear();
        for (Pending pending : due) {
            Mob original = pending.original();
            if (original.isRemoved() || !(original.level() instanceof ServerLevel level) || level.getEntity(original.getId()) != original) continue;
            spawnBeside(level, original, pending.type(), pending.reason());
        }
    }

    /** Spawns a mob of the given type where {@code original} stands, joining its raid if it's in one. */
    @Nullable
    public static Mob spawnBeside(ServerLevelAccessor level, Mob original, EntityType<? extends Mob> type, MobSpawnType reason) {
        Mob variant = create(level.getLevel(), type, reason);
        if (variant == null) return null;
        variant.moveTo(original.getX(), original.getY(), original.getZ(), original.getRandom().nextFloat() * 360.0f, 0.0f);
        if (original.isPersistenceRequired()) variant.setPersistenceRequired();
        if (original instanceof Raider raider && raider.getCurrentRaid() != null && variant instanceof Raider joining) {
            Raid raid = raider.getCurrentRaid();
            BlockPos below = original.blockPosition().below();
            //? if >=26.3 {
            /*raid.joinRaid(level.getLevel(), raider.getWave(), joining, below, false);
            *///?} else {
            raid.joinRaid(raider.getWave(), joining, below, false);
            //?}
            return joining.getCurrentRaid() == raid ? joining : null;
        }
        EventHooks.finalizeMobSpawn(variant, level, level.getCurrentDifficultyAt(variant.blockPosition()), reason, null);
        level.addFreshEntityWithPassengers(variant);
        return variant;
    }

    @Nullable
    private static Mob create(ServerLevel level, EntityType<? extends Mob> type, MobSpawnType reason) {
        //? if >=26.3 {
        /*return type.create(level, reason);
        *///?} else {
        return type.create(level);
        //?}
    }

    /** A chromed hoglin rots into a chromed zoglin, a scrap piglin into a chromed zombified piglin. */
    @SubscribeEvent
    public static void onConvert(LivingConversionEvent.Post event) {
        LivingEntity from = event.getEntity();
        LivingEntity to = event.getOutcome();
        EntityType<? extends Mob> into = null;
        if (from instanceof ChromedHoglin && to.getType() == EntityType.ZOGLIN) into = ModEntities.CHROMED_ZOGLIN.get();
        if (from instanceof ScrapPiglin && to.getType() == EntityType.ZOMBIFIED_PIGLIN) into = ModEntities.CHROMED_ZOMBIFIED_PIGLIN.get();
        if (into == null || !(to instanceof Mob converted) || !(to.level() instanceof ServerLevel level)) return;
        Mob chromed = create(level, into, MobSpawnType.CONVERSION);
        if (chromed == null) return;
        chromed.moveTo(to.getX(), to.getY(), to.getZ(), to.getYRot(), to.getXRot());
        if (converted.isPersistenceRequired()) chromed.setPersistenceRequired();
        EventHooks.finalizeMobSpawn(chromed, level, level.getCurrentDifficultyAt(chromed.blockPosition()), MobSpawnType.CONVERSION, null);
        for (var effect : converted.getActiveEffects()) chromed.addEffect(new net.minecraft.world.effect.MobEffectInstance(effect));
        converted.discard();
        level.addFreshEntity(chromed);
    }

    /** The vexes a netrunner evoker calls up come as combat drones, with the same owner, area and lifetime. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getEntity() instanceof Vex vex) || vex.getType() != EntityType.VEX
                || !(vex.getOwner() instanceof NetrunnerEvoker owner) || !(event.getLevel() instanceof ServerLevel level)) return;
        DroneVex drone = (DroneVex) create(level, ModEntities.DRONE_VEX.get(), MobSpawnType.MOB_SUMMONED);
        if (drone == null) return;
        drone.moveTo(vex.getX(), vex.getY(), vex.getZ(), vex.getYRot(), vex.getXRot());
        EventHooks.finalizeMobSpawn(drone, level, level.getCurrentDifficultyAt(drone.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
        drone.setOwner(owner);
        drone.setBoundOrigin(vex.getBoundOrigin());
        drone.setLimitedLife(20 * (30 + level.getRandom().nextInt(90)));
        event.setCanceled(true);
        level.addFreshEntity(drone);
    }

    /** A cyber drowned's trident, thrown or held, carries a charge. */
    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (source.getEntity() instanceof CyberDrowned drowned
                && (source.getDirectEntity() instanceof ThrownTrident || drowned.getMainHandItem().is(Items.TRIDENT))) {
            event.setAmount(event.getAmount() + CyberDrowned.SHOCK_DAMAGE);
            CyberDrowned.shock(event.getEntity());
        }
    }
}
