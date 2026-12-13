package com.benjaamonti.ripperdoc.npc;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Sends a ripperdoc to visit a player in the Overworld now and then, the way the wandering trader
 * visits. Only one visits at a time, and each stays for two days.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class RipperdocVisits extends SavedData {
    /** How long a visit lasts: two Minecraft days. */
    public static final int STAY = 48000;
    private static final String NAME = "ripperdoc_visits";

    private int ticksLeft = -1;
    private int chance = -1;
    @Nullable
    private UUID visitor;

    public static RipperdocVisits get(ServerLevel level) {
        //? if >=26.3 {
        /*return level.getDataStorage().computeIfAbsent(TYPE);
    }

    private static final com.mojang.serialization.Codec<RipperdocVisits> CODEC =
            com.mojang.serialization.codecs.RecordCodecBuilder.create(i -> i.group(
                    com.mojang.serialization.Codec.INT.fieldOf("TicksLeft").forGetter(v -> v.ticksLeft),
                    com.mojang.serialization.Codec.INT.fieldOf("Chance").forGetter(v -> v.chance),
                    net.minecraft.core.UUIDUtil.CODEC.optionalFieldOf("Visitor").forGetter(v -> java.util.Optional.ofNullable(v.visitor))
            ).apply(i, (ticksLeft, chance, visitor) -> {
                RipperdocVisits visits = new RipperdocVisits();
                visits.ticksLeft = ticksLeft;
                visits.chance = chance;
                visits.visitor = visitor.orElse(null);
                return visits;
            }));
    private static final net.minecraft.world.level.saveddata.SavedDataType<RipperdocVisits> TYPE =
            new net.minecraft.world.level.saveddata.SavedDataType<>(com.benjaamonti.ripperdoc.Ripperdoc.id(NAME), RipperdocVisits::new, CODEC);
        *///?} else {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(RipperdocVisits::new, RipperdocVisits::load, null), NAME);
    }
        //?}

    //? if <26.3 {
    private static RipperdocVisits load(CompoundTag tag, HolderLookup.Provider registries) {
        RipperdocVisits visits = new RipperdocVisits();
        visits.ticksLeft = tag.getInt("TicksLeft");
        visits.chance = tag.getInt("Chance");
        if (tag.hasUUID("Visitor")) visits.visitor = tag.getUUID("Visitor");
        return visits;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("TicksLeft", ticksLeft);
        tag.putInt("Chance", chance);
        if (visitor != null) tag.putUUID("Visitor", visitor);
        return tag;
    }
    //?}

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (!RipperdocConfig.RIPPERDOC_VISITS.get() || level.getGameTime() % 20 != 0) return;
        get(level).tick(level);
    }

    private void tick(ServerLevel level) {
        int interval = RipperdocConfig.RIPPERDOC_VISIT_MINUTES.get() * 1200;
        if (ticksLeft < 0 || ticksLeft > interval) ticksLeft = interval;
        if (chance < 0) chance = RipperdocConfig.RIPPERDOC_VISIT_CHANCE.get();
        ticksLeft -= 20;
        setDirty();
        if (ticksLeft > 0) return;
        ticksLeft = interval;
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        if (visitor != null && level.getEntity(visitor) instanceof RipperdocNpc npc && npc.isAlive()) return;
        int roll = chance;
        chance = Math.min(75, chance + 25);
        if (level.getRandom().nextInt(100) >= roll) return;
        Player player = level.getRandomPlayer();
        if (player == null || player.isSpectator()) return;
        RipperdocNpc npc = visit(level, player.blockPosition(), level.getRandom());
        if (npc != null) {
            visitor = npc.getUUID();
            chance = RipperdocConfig.RIPPERDOC_VISIT_CHANCE.get();
        }
    }

    /** Puts a visiting ripperdoc on open ground somewhere around {@code near}, or returns null if there's no room. */
    @Nullable
    public static RipperdocNpc visit(ServerLevel level, BlockPos near, RandomSource random) {
        for (int i = 0; i < 12; i++) {
            int x = near.getX() + Mth.randomBetweenInclusive(random, -24, 24);
            int z = near.getZ() + Mth.randomBetweenInclusive(random, -24, 24);
            BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), z);
            if (pos.distManhattan(near) < 6) continue;
            if (!SpawnPlacementTypes.ON_GROUND.isSpawnPositionOk(level, pos, ModEntities.RIPPERDOC.get())) continue;
            if (!roomFor(level, pos)) continue;
            RipperdocNpc npc = ModEntities.RIPPERDOC.get().spawn(level, pos, MobSpawnType.EVENT);
            if (npc != null) {
                npc.setDespawnDelay(STAY);
                npc.restrictTo(near, 16);
                return npc;
            }
        }
        return null;
    }

    private static boolean roomFor(ServerLevel level, BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos, pos.offset(0, 1, 0))) {
            if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) return false;
        }
        return true;
    }
}
