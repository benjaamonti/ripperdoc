package com.benjaamonti.ripperdoc.netrun;

import com.benjaamonti.ripperdoc.cyberware.BodySlot;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * What a cyberdeck can do to a target. Each quickhack costs RAM and takes a moment to upload;
 * some only work on a target with implants in a given part of the body.
 */
public enum Quickhack {
    /** Makes the target and every implanted creature around it glow. */
    PING("ping", 1, 10, EnumSet.noneOf(BodySlot.class)),
    /** Blinds the target and shuts down its eye implants for a moment. */
    REBOOT_OPTICS("reboot_optics", 2, 20, EnumSet.of(BodySlot.EYES)),
    /** Slows the target and shuts down its leg implants for a moment. */
    CRIPPLE_MOVEMENT("cripple_movement", 3, 25, EnumSet.of(BodySlot.LEG, BodySlot.FOOT)),
    /** Weakens the target and shuts down its arm implants for a moment. */
    WEAPON_GLITCH("weapon_glitch", 3, 25, EnumSet.of(BodySlot.ARM, BodySlot.HAND)),
    /** Damages the target, more the more implants it has, and drains its energy. */
    SHORT_CIRCUIT("short_circuit", 4, 30, EnumSet.noneOf(BodySlot.class)),
    /** Sets the target on fire. */
    OVERHEAT("overheat", 4, 30, EnumSet.noneOf(BodySlot.class)),
    /** Shuts down one implant of the hacker's choice. Needs a breach that exposed the target's system. */
    SHUTDOWN("shutdown", 2, 20, EnumSet.noneOf(BodySlot.class)),
    /** Starts the breach protocol puzzle. Solved daemons take down ICE, expose the system or crash it. */
    BREACH("breach", 2, 0, EnumSet.noneOf(BodySlot.class));

    /** How long a hacked implant stays down, in seconds. */
    public static final int JAM_SECONDS = 6;
    public static final int SHUTDOWN_SECONDS = 30;

    private final String id;
    private final int ram;
    private final int uploadTicks;
    private final Set<BodySlot> systems;

    Quickhack(String id, int ram, int uploadTicks, Set<BodySlot> systems) {
        this.id = id;
        this.ram = ram;
        this.uploadTicks = uploadTicks;
        this.systems = systems;
    }

    public String id() {
        return id;
    }

    /** RAM the quickhack costs before discounts. */
    public int ram() {
        return ram;
    }

    /** Upload time against a target without ICE. */
    public int uploadTicks() {
        return uploadTicks;
    }

    /** Body slots the target needs an implant in. Empty means any implant will do. */
    public Set<BodySlot> systems() {
        return systems;
    }

    public Component displayName() {
        return Component.translatable("ripperdoc.quickhack." + id);
    }

    public Component description() {
        return Component.translatable("ripperdoc.quickhack." + id + ".desc");
    }

    @Nullable
    public static Quickhack byId(String id) {
        for (Quickhack hack : values()) {
            if (hack.id.equals(id)) return hack;
        }
        return null;
    }
}
