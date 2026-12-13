package com.benjaamonti.ripperdoc.mixin;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets the operating table keep its patient from counting as asleep. */
@Mixin(Player.class)
public interface PlayerAccessor {
    @Accessor("sleepCounter")
    void ripperdoc$setSleepCounter(int ticks);
}
