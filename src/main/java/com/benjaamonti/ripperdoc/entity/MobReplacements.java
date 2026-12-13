package com.benjaamonti.ripperdoc.entity;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.level.ServerLevelAccessor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

/**
 * Elite brutes and chromed wardens take the place of some ordinary ones: a share of the brutes a
 * bastion places, and a share of the wardens a shrieker calls up.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class MobReplacements {
    private static final String CHROME_TAG = "ripperdoc_chromed_warden";

    private MobReplacements() {}

    public static boolean roll(RandomSource random, double percent) {
        return random.nextDouble() * 100.0 < percent;
    }

    @SubscribeEvent
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        Mob mob = event.getEntity();
        MobSpawnType type = event.getSpawnType();
        if (mob.getType() == EntityType.PIGLIN_BRUTE && mob instanceof PiglinBrute brute
                && (type == MobSpawnType.STRUCTURE || type == MobSpawnType.NATURAL || type == MobSpawnType.CHUNK_GENERATION)
                && roll(mob.getRandom(), RipperdocConfig.ELITE_BRUTE_CHANCE.get())) {
            if (replaceBrute(event.getLevel(), brute, type) != null) event.setSpawnCancelled(true);
        } else if (mob.getType() == EntityType.WARDEN && type == MobSpawnType.TRIGGERED
                && roll(mob.getRandom(), RipperdocConfig.CHROMED_WARDEN_CHANCE.get())) {
            // The shrieker's spawn loop needs its warden to arrive, so the swap waits until it joins.
            mob.getPersistentData().putBoolean(CHROME_TAG, true);
        }
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.loadedFromDisk() && event.getEntity() instanceof Warden warden && warden.getType() == EntityType.WARDEN
                && warden.getPersistentData().getBoolean(CHROME_TAG) && event.getLevel() instanceof ServerLevel level) {
            warden.getPersistentData().remove(CHROME_TAG);
            if (replaceWarden(level, warden) != null) event.setCanceled(true);
        }
    }

    /** Puts an elite brute where the brute stands and adds it. The brute itself isn't touched. */
    @Nullable
    public static EliteBrute replaceBrute(ServerLevelAccessor level, PiglinBrute brute, MobSpawnType type) {
        //? if >=26.3 {
        /*EliteBrute elite = ModEntities.ELITE_PIGLIN_BRUTE.get().create(level.getLevel(), MobSpawnType.CONVERSION);
        *///?} else {
        EliteBrute elite = ModEntities.ELITE_PIGLIN_BRUTE.get().create(level.getLevel());
        //?}
        if (elite == null) return null;
        elite.moveTo(brute.getX(), brute.getY(), brute.getZ(), brute.getYRot(), brute.getXRot());
        elite.setYHeadRot(brute.getYHeadRot());
        if (brute.isPersistenceRequired()) elite.setPersistenceRequired();
        EventHooks.finalizeMobSpawn(elite, level, level.getCurrentDifficultyAt(elite.blockPosition()), type, null);
        level.addFreshEntityWithPassengers(elite);
        return elite;
    }

    /** Puts a chromed warden, rising out of the ground, where the warden would have. */
    @Nullable
    public static ChromedWarden replaceWarden(ServerLevel level, Warden warden) {
        //? if >=26.3 {
        /*ChromedWarden chromed = ModEntities.CHROMED_WARDEN.get().create(level, MobSpawnType.CONVERSION);
        *///?} else {
        ChromedWarden chromed = ModEntities.CHROMED_WARDEN.get().create(level);
        //?}
        if (chromed == null) return null;
        chromed.moveTo(warden.getX(), warden.getY(), warden.getZ(), warden.getYRot(), warden.getXRot());
        chromed.yHeadRot = warden.getYRot();
        chromed.yBodyRot = warden.getYRot();
        EventHooks.finalizeMobSpawn(chromed, level, level.getCurrentDifficultyAt(chromed.blockPosition()), MobSpawnType.TRIGGERED, null);
        level.addFreshEntity(chromed);
        return chromed;
    }
}
