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

    /** The Sandevistan kicking in and winding down. Vanilla sounds for now. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SANDEVISTAN_ON = SOUNDS.register("sandevistan_on",
            () -> SoundEvent.createVariableRangeEvent(Ripperdoc.id("sandevistan_on")));
    public static final DeferredHolder<SoundEvent, SoundEvent> SANDEVISTAN_OFF = SOUNDS.register("sandevistan_off",
            () -> SoundEvent.createVariableRangeEvent(Ripperdoc.id("sandevistan_off")));

    private ModSounds() {}
}
