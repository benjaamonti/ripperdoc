package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Ripperdoc.MOD_ID);

    /** The metal detector's beeping, from Cybernetics. */
    public static final DeferredHolder<SoundEvent, SoundEvent> METAL_DETECTOR_BEEPS = SOUNDS.register("metal_detector_beeps",
            () -> SoundEvent.createVariableRangeEvent(Ripperdoc.id("metal_detector_beeps")));

    /** The Sandevistan kicking in and winding down. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SANDEVISTAN_ON = SOUNDS.register("sandevistan_on",
            () -> SoundEvent.createVariableRangeEvent(Ripperdoc.id("sandevistan_on")));
    public static final DeferredHolder<SoundEvent, SoundEvent> SANDEVISTAN_OFF = SOUNDS.register("sandevistan_off",
            () -> SoundEvent.createVariableRangeEvent(Ripperdoc.id("sandevistan_off")));

    /** The surgery chamber: arms locking in, each cut, a finished operation and one cut short. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SURGERY_START = register("surgery_start");
    public static final DeferredHolder<SoundEvent, SoundEvent> SURGERY_CUT = register("surgery_cut");
    public static final DeferredHolder<SoundEvent, SoundEvent> SURGERY_DONE = register("surgery_done");
    public static final DeferredHolder<SoundEvent, SoundEvent> SURGERY_ABORTED = register("surgery_aborted");

    /** The charger crackling while it tops up someone's implants. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CHARGER_CHARGE = register("charger_charge");

    private ModSounds() {}

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Ripperdoc.id(name)));
    }
}
