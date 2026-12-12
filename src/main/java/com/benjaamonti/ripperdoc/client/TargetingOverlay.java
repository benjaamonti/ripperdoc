package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.registry.ModItems;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/** The targeting overlay outlines living things nearby, only on this player's screen. */
public final class TargetingOverlay {
    public static final double RANGE = 25.0;
    private static final IntSet TARGETS = new IntOpenHashSet();

    private TargetingOverlay() {}

    public static boolean isTargeted(Entity entity) {
        return !TARGETS.isEmpty() && TARGETS.contains(entity.getId());
    }

    static void tick(Player player) {
        TARGETS.clear();
        if (!Implants.isActive(player, ModItems.TARGETING_OVERLAY)) return;
        AABB box = player.getBoundingBox().inflate(RANGE);
        for (LivingEntity entity : player.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (entity != player && !entity.isInvisibleTo(player) && player.distanceTo(entity) <= RANGE) {
                TARGETS.add(entity.getId());
            }
        }
    }

    static void clear() {
        TARGETS.clear();
    }
}
