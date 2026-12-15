package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, Ripperdoc.MOD_ID);

    /** Holds back cyberware rejection while it lasts. */
    public static final DeferredHolder<MobEffect, MobEffect> NEUROPOZYNE = EFFECTS.register("neuropozyne",
            () -> new SimpleEffect(MobEffectCategory.BENEFICIAL, 0x47C4E0));

    /**
     * The body is fighting its implants. Shown while cyberpsychosis is at its worst; at level II, from a
     * biohacker witch's potion, it also hurts anyone with implants unless neuropozyne holds it back.
     */
    public static final DeferredHolder<MobEffect, MobEffect> REJECTION = EFFECTS.register("rejection",
            () -> new Rejection(MobEffectCategory.HARMFUL, 0x8B1E1E));

    /** A spent internal reactor poisoning the body: hurts like wither, and the hearts turn to iridium. */
    public static final DeferredHolder<MobEffect, MobEffect> IRIDIUM_POISONING = EFFECTS.register("iridium_poisoning",
            () -> new IridiumPoisoning(MobEffectCategory.HARMFUL, 0x8A5CC8));

    /** A marker effect: the work is done by whoever checks for it. */
    private static final class SimpleEffect extends MobEffect {
        SimpleEffect(MobEffectCategory category, int color) {
            super(category, color);
        }
    }

    /** Hurts every two seconds at level I and every second at level II, like wither, and can kill. */
    private static final class IridiumPoisoning extends MobEffect {
        IridiumPoisoning(MobEffectCategory category, int color) {
            super(category, color);
        }

        @Override
        //? if >=26.3 {
        /*public boolean applyEffectTick(net.minecraft.server.level.ServerLevel level, LivingEntity entity, int amplifier) {
            entity.hurt(ModDamageTypes.source(level, ModDamageTypes.IRIDIUM_POISONING), 1.0f);
        *///?} else {
        public boolean applyEffectTick(LivingEntity entity, int amplifier) {
            if (!entity.level().isClientSide()) entity.hurt(ModDamageTypes.source(entity.level(), ModDamageTypes.IRIDIUM_POISONING), 1.0f);
        //?}
            return true;
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            int interval = 40 >> amplifier;
            return interval <= 0 || duration % interval == 0;
        }
    }

    /** Hurts implanted bodies every two seconds, but only from level II: level I is the psychosis marker. */
    private static final class Rejection extends MobEffect {
        Rejection(MobEffectCategory category, int color) {
            super(category, color);
        }

        @Override
        //? if >=26.3 {
        /*public boolean applyEffectTick(net.minecraft.server.level.ServerLevel level, LivingEntity entity, int amplifier) {
        *///?} else {
        public boolean applyEffectTick(LivingEntity entity, int amplifier) {
            if (entity.level().isClientSide()) return true;
        //?}
            if (com.benjaamonti.ripperdoc.netrun.Netrunning.isImplanted(entity) && !entity.hasEffect(NEUROPOZYNE)) {
                entity.hurt(ModDamageTypes.rejection(entity.level()), REJECTION_DAMAGE);
            }
            return true;
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            return amplifier >= 1 && duration % 40 == 0;
        }
    }

    /** What level II rejection does every two seconds. */
    public static final float REJECTION_DAMAGE = 2.0f;

    private ModEffects() {}
}
