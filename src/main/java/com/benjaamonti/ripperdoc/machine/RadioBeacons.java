package com.benjaamonti.ripperdoc.machine;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.entity.CyberZombie;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Radio beacons draw Cyberzombies: a zombie that spawns in range of one may come back as a
 * Cyberzombie instead. The Cranial Broadcaster implant does the same, weaker, around its owner.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class RadioBeacons {
    /** Range in blocks and chance in percent for each kind of beacon, from the original. */
    public enum Tier {
        BROADCASTER(32, 5f),
        RADIO(64, 10f),
        LARGE_RADIO(128, 20f);

        public final int range;
        public final float chance;

        Tier(int range, float chance) {
            this.range = range;
            this.chance = chance;
        }
    }

    public static final float BRUTE_CHANCE = 50f;

    private static final Map<ResourceKey<Level>, Map<BlockPos, Tier>> ACTIVE = new HashMap<>();

    private RadioBeacons() {}

    public static void set(Level level, BlockPos pos, Tier tier, boolean on) {
        Map<BlockPos, Tier> map = ACTIVE.computeIfAbsent(level.dimension(), key -> new HashMap<>());
        if (on) map.put(pos.immutable(), tier);
        else map.remove(pos);
    }

    /** The strongest beacon covering a spot, or null if there's none. */
    public static Tier strongestAt(ServerLevel level, double x, double y, double z) {
        Tier best = null;
        Map<BlockPos, Tier> map = ACTIVE.get(level.dimension());
        if (map != null) {
            for (Map.Entry<BlockPos, Tier> entry : map.entrySet()) {
                if (inRange(entry.getKey().getX() + 0.5, entry.getKey().getZ() + 0.5, x, z, entry.getValue().range)
                        && (best == null || entry.getValue().ordinal() > best.ordinal())) {
                    best = entry.getValue();
                }
            }
        }
        if (best == null) {
            for (Player player : level.players()) {
                if (inRange(player.getX(), player.getZ(), x, z, Tier.BROADCASTER.range)
                        && Implants.isActive(player, ModItems.CRANIAL_BROADCASTER)) {
                    return Tier.BROADCASTER;
                }
            }
        }
        return best;
    }

    private static boolean inRange(double bx, double bz, double x, double z, int range) {
        double dx = bx - x;
        double dz = bz - z;
        return dx * dx + dz * dz <= (double) range * range;
    }

    @SubscribeEvent
    public static void onSpawn(FinalizeSpawnEvent event) {
        if (event.getEntity().getType() != EntityType.ZOMBIE || event.getSpawnType() != MobSpawnType.NATURAL) return;
        if (!RipperdocConfig.CYBERZOMBIES.get()) return;
        ServerLevel level = event.getLevel().getLevel();
        Tier tier = strongestAt(level, event.getX(), event.getY(), event.getZ());
        if (tier == null || level.getRandom().nextFloat() * 100f >= tier.chance) return;

        //? if >=26.3 {
        /*CyberZombie cyber = ModEntities.CYBERZOMBIE.get().create(level, MobSpawnType.NATURAL);
        *///?} else {
        CyberZombie cyber = ModEntities.CYBERZOMBIE.get().create(level);
        //?}
        if (cyber == null) return;
        if (level.getRandom().nextFloat() * 100f < BRUTE_CHANCE) cyber.makeBrute();
        cyber.moveTo(event.getX(), event.getY(), event.getZ(), event.getEntity().getYRot(), event.getEntity().getXRot());
        cyber.finalizeSpawn(level, event.getDifficulty(), MobSpawnType.NATURAL, null);
        level.addFreshEntity(cyber);
        event.setSpawnCancelled(true);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ACTIVE.clear();
    }
}
