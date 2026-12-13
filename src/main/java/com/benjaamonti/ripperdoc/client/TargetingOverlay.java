package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.registry.ModItems;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/**
 * The targeting overlay outlines living things nearby, only on this player's screen. The sonar
 * implant does the same while you sneak, further out and for the hidden ones too.
 */
public final class TargetingOverlay {
    public static final double RANGE = 25.0;
    public static final double SONAR_RANGE = 32.0;
    private static final IntSet TARGETS = new IntOpenHashSet();

    private TargetingOverlay() {}

    public static boolean isTargeted(Entity entity) {
        return !TARGETS.isEmpty() && TARGETS.contains(entity.getId());
    }

    static void tick(Player player) {
        TARGETS.clear();
        if (Implants.isActive(player, ModItems.TARGETING_OVERLAY)) {
            AABB box = player.getBoundingBox().inflate(RANGE);
            for (LivingEntity entity : player.level().getEntitiesOfClass(LivingEntity.class, box)) {
                if (entity != player && !entity.isInvisibleTo(player) && player.distanceTo(entity) <= RANGE) {
                    TARGETS.add(entity.getId());
                }
            }
        }
        if (player.isShiftKeyDown() && Implants.isActive(player, ModItems.SONAR_IMPLANT)) {
            AABB box = player.getBoundingBox().inflate(SONAR_RANGE);
            for (LivingEntity entity : player.level().getEntitiesOfClass(LivingEntity.class, box)) {
                if (entity != player && player.distanceTo(entity) <= SONAR_RANGE) TARGETS.add(entity.getId());
            }
        }
    }

    static void clear() {
        TARGETS.clear();
    }
}
