package com.benjaamonti.ripperdoc.world;

import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.entity.IridiumGolem;
import com.benjaamonti.ripperdoc.entity.MobReplacements;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Now and then a clinic bunker's lab is still watched by its security guard, an iridium golem. */
public final class BunkerGuard {
    private BunkerGuard() {}

    /** Rolls for a guard at {@code pos}, once: only the chunk that holds the spot places it. */
    public static void spawn(WorldGenLevel level, BoundingBox box, RandomSource random, BlockPos pos) {
        if (!box.isInside(pos) || !RipperdocConfig.IMPLANTED_MOBS.get()
                || !MobReplacements.roll(random, RipperdocConfig.BUNKER_IRIDIUM_GOLEM_CHANCE.get())) return;
        //? if >=26.3 {
        /*IridiumGolem golem = ModEntities.IRIDIUM_GOLEM.get().create(level.getLevel(), MobSpawnType.STRUCTURE);
        *///?} else {
        IridiumGolem golem = ModEntities.IRIDIUM_GOLEM.get().create(level.getLevel());
        //?}
        if (golem == null) return;
        golem.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360.0f, 0.0f);
        golem.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
        golem.setGuard();
        level.addFreshEntityWithPassengers(golem);
    }
}
