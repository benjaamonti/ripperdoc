package com.benjaamonti.ripperdoc.borg;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.BodySlot;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModDamageTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.alchemy.PotionContents;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * What it is to be a full borg: no humanity limit, no rejection, no cyberpsychosis, more room for
 * chrome, no hunger and a body that shrugs off potions. The catch is the battery: run it dry and the
 * body shuts down until emergency power kicks in.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class FullBorg {
    private static final ResourceLocation SHUTDOWN_SPEED = Ripperdoc.id("borg_shutdown_speed");
    private static final ResourceLocation SHUTDOWN_JUMP = Ripperdoc.id("borg_shutdown_jump");
    /** Set while this class adds a shortened effect, so it doesn't shorten it again. */
    private static final ThreadLocal<Boolean> SHORTENING = ThreadLocal.withInitial(() -> false);

    private FullBorg() {}

    /** Implants a full borg can fit in each body slot. */
    public static int slotCapacity() {
        return Math.min(BodySlot.MAX_CAPACITY, RipperdocConfig.FULL_BORG_SLOT_CAPACITY.getAsInt());
    }

    public static boolean isBorg(Player player) {
        return CyberwareManager.data(player).isBorg();
    }

    /** Called once a second for every player, after the cyberware itself has ticked. */
    public static void tickSecond(ServerPlayer player) {
        BorgState state = FinalSurgery.state(player);
        if (state.stage() == BorgState.Stage.TRIAL) Trial.tickSecond(player);

        if (state.isShutDown()) {
            state.setShutdownLeft(state.shutdownLeft() - 1);
            if (state.isShutDown()) {
                holdStill(player, true);
            } else {
                reboot(player);
            }
            player.syncData(ModAttachments.BORG);
        } else {
            holdStill(player, false);
        }

        if (isBorg(player)) {
            // Nothing left to feed: the hunger bar stays full, without the saturation that would heal fast.
            player.getFoodData().setFoodLevel(20);
            //? if <26.3 {
            player.getFoodData().setExhaustion(0);
            //?}
        }
    }

    // ---- Shutting down ----

    /** The battery ran dry: the body stops for a while, then reboots on emergency power. */
    public static void shutDown(ServerPlayer player) {
        BorgState state = FinalSurgery.state(player);
        if (state.isShutDown()) return;
        state.setShutdownLeft(RipperdocConfig.FULL_BORG_SHUTDOWN_SECONDS.getAsInt());
        player.syncData(ModAttachments.BORG);
        holdStill(player, true);
        player.sendSystemMessage(Component.translatable("ripperdoc.borg.shutdown", state.shutdownLeft())
                .withStyle(ChatFormatting.RED));
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0f, 0.6f);
    }

    private static void reboot(ServerPlayer player) {
        holdStill(player, false);
        CyberwareManager.startEmergencyPower(player);
        player.sendSystemMessage(Component.translatable("ripperdoc.borg.reboot", CyberwareManager.EMERGENCY_POWER_SECONDS)
                .withStyle(ChatFormatting.YELLOW));
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.2f);
    }

    private static void holdStill(ServerPlayer player, boolean off) {
        CyberwareManager.setModifier(player, Attributes.MOVEMENT_SPEED, SHUTDOWN_SPEED, -1.0,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, off);
        CyberwareManager.setModifier(player, Attributes.JUMP_STRENGTH, SHUTDOWN_JUMP, -1.0,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, off);
        if (off) {
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 9, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, 9, true, false));
        }
    }

    public static boolean isShutDown(Player player) {
        return player.getData(ModAttachments.BORG).isShutDown();
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (isShutDown(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (isShutDown(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (isShutDown(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (isShutDown(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onInteractEntity(PlayerInteractEvent.EntityInteract event) {
        if (isShutDown(event.getEntity())) event.setCanceled(true);
    }

    // ---- Potions ----

    /** How long an effect of this length lasts on a full borg. */
    public static int shortened(int duration) {
        if (duration < 0) return duration;
        return Math.max(1, duration * RipperdocConfig.FULL_BORG_POTION_PERCENT.getAsInt() / 100);
    }

    private static MobEffectInstance shortened(MobEffectInstance effect) {
        return new MobEffectInstance(effect.getEffect(), shortened(effect.getDuration()), effect.getAmplifier(),
                effect.isAmbient(), effect.isVisible(), effect.showIcon());
    }

    private static boolean shortens(MobEffectInstance effect) {
        return !effect.isInfiniteDuration() && !effect.isAmbient() && RipperdocConfig.FULL_BORG_POTION_PERCENT.getAsInt() < 100;
    }

    /** Splash and lingering potions, tipped arrows and mobs' attacks: whatever someone else puts on a borg. */
    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        if (SHORTENING.get() || !(event.getEntity() instanceof ServerPlayer player) || !isBorg(player)) return;
        if (event.getEffectSource() == null || event.getEffectSource() == player) return;
        MobEffectInstance effect = event.getEffectInstance();
        if (effect == null || !shortens(effect)) return;
        event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        if (RipperdocConfig.FULL_BORG_POTION_PERCENT.getAsInt() <= 0) return;
        SHORTENING.set(true);
        try {
            player.addEffect(shortened(effect), event.getEffectSource());
        } finally {
            SHORTENING.set(false);
        }
    }

    /** Potions a borg drinks: what they just gave is cut down to size. */
    @SubscribeEvent
    public static void onDrink(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isBorg(player)) return;
        PotionContents contents = event.getItem().get(DataComponents.POTION_CONTENTS);
        if (contents == null) return;
        for (MobEffectInstance drunk : contents.getAllEffects()) {
            Holder<MobEffect> holder = drunk.getEffect();
            MobEffectInstance active = player.getEffect(holder);
            if (active == null || !shortens(active) || active.getAmplifier() != drunk.getAmplifier()
                    || active.getDuration() < drunk.getDuration() - 1) {
                continue;
            }
            player.removeEffect(holder);
            if (RipperdocConfig.FULL_BORG_POTION_PERCENT.getAsInt() <= 0) continue;
            SHORTENING.set(true);
            try {
                player.addEffect(shortened(drunk));
            } finally {
                SHORTENING.set(false);
            }
        }
    }

    // ---- Rejection, death and coming back ----

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player player && isBorg(player)
                && event.getSource().is(ModDamageTypes.REJECTION)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        BorgState state = FinalSurgery.state(player);
        switch (state.stage()) {
            case SURGERY -> {
                // Died on the table some other way: same as running out of power.
                state.reset();
                int broken = FinalSurgery.breakImplants(player, RipperdocConfig.FULL_BORG_BREAK_PERCENT.getAsInt());
                player.sendSystemMessage(Component.translatable("ripperdoc.borg.surgery_failed", broken).withStyle(ChatFormatting.RED));
            }
            case TRIAL -> Trial.lose(player);
            default -> {
            }
        }
        state.setShutdownLeft(0);
        holdStill(player, false);
        player.syncData(ModAttachments.BORG);
    }

    // ---- Sleeping through the night on the table ----

    private static final java.util.Set<java.util.UUID> WOKEN_BY_MORNING = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /**
     * The night was slept through: everyone in bed is woken, including a patient in the middle of
     * the final surgery. They're strapped down, so the table puts them back instead of calling it off.
     */
    @SubscribeEvent
    public static void onSleepFinished(net.neoforged.neoforge.event.level.SleepFinishedTimeEvent event) {
        if (!(event.getLevel() instanceof net.minecraft.server.level.ServerLevel level)) return;
        for (ServerPlayer player : level.players()) {
            if (FinalSurgery.state(player).stage() == BorgState.Stage.SURGERY) WOKEN_BY_MORNING.add(player.getUUID());
        }
    }

    /** True once if the morning just woke this patient off the operating table. */
    public static boolean wokenByMorning(Player player) {
        return WOKEN_BY_MORNING.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // An operation isn't saved with the chamber, so a server stop in the middle undoes it.
        FinalSurgery.abort(player);
        player.syncData(ModAttachments.BORG);
    }
}
