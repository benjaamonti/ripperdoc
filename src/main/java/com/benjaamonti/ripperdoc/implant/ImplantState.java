package com.benjaamonti.ripperdoc.implant;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;

/**
 * Short-lived per-player state for implant effects: timers and counters that don't need saving.
 * Lost when the player logs out or respawns, which just restarts the timers.
 */
public final class ImplantState {
    /** Seconds of production the metabolic generator has made since it last used up food. */
    public int metabolicSeconds;

    /** Seconds the platelet dispatcher has been waiting to heal. */
    public int plateletSeconds;

    /** Damage the stem cell synthesizer will heal, and when it was taken. */
    public float stemCellDamage;
    public long stemCellHurtTime;

    /** Game time of the last hit taken, for wired reflexes. */
    public long lastHurtTime = Long.MIN_VALUE / 2;

    /** Game time the player last hit something or was hit, and last jumped, for the iridium arterial turbine. */
    public long lastCombatTime = Long.MIN_VALUE / 2;
    public long lastJumpTime = Long.MIN_VALUE / 2;
    /** Energy made in the last second that neither went into an implant nor fit in storage. */
    public int lastWastedEnergy;

    /** True once the adrenaline pump fired, until health goes back up. */
    public boolean adrenalineSpent;

    /** Harmful effects the player already had when they started eating, for the liver filter. */
    public final Set<Holder<MobEffect>> effectsBeforeEating = new HashSet<>();

    /** Effects the immunosuppressant will stretch on the next tick. */
    public final Set<Holder<MobEffect>> pendingImmunoEffects = new HashSet<>();

    /** True while the immunosuppressant is stretching an effect, so it doesn't react to its own change. */
    public boolean extendingEffect;

    /** Which brain implants the player had when they last died, before the death rules took any out. */
    public boolean diedWithCorticalStack;
    public boolean diedWithTransmitter;

    /** Game time until which a body that just came back keeps running without power. */
    public long emergencyPowerUntil = Long.MIN_VALUE;
}
