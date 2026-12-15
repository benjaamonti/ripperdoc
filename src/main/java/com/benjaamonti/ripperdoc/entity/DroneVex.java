package com.benjaamonti.ripperdoc.entity;

import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.level.Level;

/**
 * The vexes a netrunner evoker calls up: small combat drones. Each hit drains a fifth of a player's
 * stored implant energy.
 */
public class DroneVex extends Vex {
    /** Share of stored energy a hit leaves. */
    public static final double DRAIN_KEEP = 0.8;

    public DroneVex(EntityType<? extends Vex> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof ServerPlayer player) drain(player);
        return hit;
    }

    public static void drain(ServerPlayer player) {
        CyberwareData data = CyberwareManager.data(player);
        data.setStoredEnergy((int) (data.storedEnergy() * DRAIN_KEEP));
        player.syncData(ModAttachments.CYBERWARE);
    }
}
