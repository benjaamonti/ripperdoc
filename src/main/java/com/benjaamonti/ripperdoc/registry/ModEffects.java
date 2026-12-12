package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, Ripperdoc.MOD_ID);

    /** Holds back cyberware rejection while it lasts. */
    public static final DeferredHolder<MobEffect, MobEffect> NEUROPOZYNE = EFFECTS.register("neuropozyne",
            () -> new SimpleEffect(MobEffectCategory.BENEFICIAL, 0x47C4E0));

    /** The body is fighting its implants. Shown while cyberpsychosis is at its worst. */
    public static final DeferredHolder<MobEffect, MobEffect> REJECTION = EFFECTS.register("rejection",
            () -> new SimpleEffect(MobEffectCategory.HARMFUL, 0x8B1E1E));

    /** A marker effect: the work is done by whoever checks for it. */
    private static final class SimpleEffect extends MobEffect {
        SimpleEffect(MobEffectCategory category, int color) {
            super(category, color);
        }
    }

    private ModEffects() {}
}
