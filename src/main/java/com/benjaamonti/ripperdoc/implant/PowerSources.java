package com.benjaamonti.ripperdoc.implant;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModDataComponents;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The stronger power sources: the internal reactor, which burns iridium fuel cells, and the iridium
 * arterial turbine, which makes a lot while the body works hard and nothing at rest.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class PowerSources {
    private PowerSources() {}

    // ---- Internal reactor ----

    /** Seconds left at which the reactor warns that its fuel is running low. */
    public static final int LOW_FUEL_WARNING = 300;
    /** How long the wither from a spent cell lasts each time it's renewed, and its level. */
    public static final int SPENT_WITHER_TICKS = 100;
    public static final int SPENT_WITHER_AMPLIFIER = 1;

    public static int cellSeconds() {
        return RipperdocConfig.get(RipperdocConfig.REACTOR_CELL_SECONDS);
    }

    /** The most fuel the reactor holds, in seconds. */
    public static int maxFuel() {
        return cellSeconds() * RipperdocConfig.get(RipperdocConfig.REACTOR_CELLS_HELD);
    }

    /** Seconds of fuel left in a reactor. A reactor that was never fueled comes with one full cell. */
    public static int fuel(ItemStack reactor) {
        return Math.max(0, reactor.getOrDefault(ModDataComponents.REACTOR_FUEL.get(), cellSeconds()));
    }

    public static void setFuel(ItemStack reactor, int seconds) {
        reactor.set(ModDataComponents.REACTOR_FUEL.get(), Math.max(0, seconds));
    }

    /** A full borg's reactor is built into the body and runs without cells. */
    public static boolean runsWithoutFuel(Player player) {
        return CyberwareManager.data(player).isBorg();
    }

    /** Energy a second: the full output while there's fuel or the body is a borg's, nothing once the cell is spent. */
    public static int reactor(Player player, ItemStack stack) {
        if (!runsWithoutFuel(player) && fuel(stack) <= 0) return 0;
        return RipperdocConfig.get(RipperdocConfig.REACTOR_OUTPUT);
    }

    /** Burns a second of fuel, warns when it runs low, and poisons the body once the cell is spent. */
    public static void reactorSecond(ServerPlayer player, ItemStack stack, boolean active) {
        if (runsWithoutFuel(player)) return;
        int fuel = fuel(stack);
        if (fuel > 0) {
            if (player.getAbilities().invulnerable) return;
            int left = fuel - 1;
            setFuel(stack, left);
            if (left == LOW_FUEL_WARNING) {
                player.displayClientMessage(Component.translatable("ripperdoc.reactor.low_fuel", LOW_FUEL_WARNING / 60)
                        .withStyle(ChatFormatting.YELLOW), false);
            } else if (left == 0) {
                player.displayClientMessage(Component.translatable("ripperdoc.reactor.spent").withStyle(ChatFormatting.RED), false);
                player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0f, 0.5f);
            }
            // The tooltip shows whole minutes, so the client hears of it once a minute.
            if (left % 60 == 0) player.syncData(ModAttachments.CYBERWARE);
            return;
        }
        if (player.getAbilities().invulnerable) return;
        MobEffectInstance wither = player.getEffect(MobEffects.WITHER);
        if (wither == null || wither.getDuration() <= 20) {
            player.addEffect(new MobEffectInstance(MobEffects.WITHER, SPENT_WITHER_TICKS, SPENT_WITHER_AMPLIFIER, false, true, true));
        }
    }

    /** The installed reactor, or an empty stack. */
    public static ItemStack installedReactor(Player player) {
        CyberwareData data = CyberwareManager.data(player);
        return data.isInitialized() ? data.findInstalled(ModItems.INTERNAL_REACTOR.get()) : ItemStack.EMPTY;
    }

    public enum Refuel { DONE, NO_REACTOR, NOT_NEEDED, FULL }

    /** Loads one iridium fuel cell into the player's reactor, if it has room for a whole cell. */
    public static Refuel refuel(ServerPlayer player) {
        ItemStack reactor = installedReactor(player);
        if (reactor.isEmpty()) return Refuel.NO_REACTOR;
        if (runsWithoutFuel(player)) return Refuel.NOT_NEEDED;
        int fuel = fuel(reactor);
        if (fuel + cellSeconds() > maxFuel()) return Refuel.FULL;
        setFuel(reactor, fuel + cellSeconds());
        // A fresh cell clears the poisoning from the spent one.
        if (fuel <= 0) player.removeEffect(MobEffects.WITHER);
        player.syncData(ModAttachments.CYBERWARE);
        CyberwareManager.refresh(player);
        return Refuel.DONE;
    }

    // ---- Iridium arterial turbine ----

    public static final int IRIDIUM_TURBINE_WALK = 4;
    public static final int IRIDIUM_TURBINE_EXERTION = 8;
    public static final int IRIDIUM_TURBINE_COMBAT = 14;
    /** Ticks after a blow, given or taken, that still count as fighting. */
    public static final int COMBAT_TICKS = 60;
    /** Ticks after a jump that still count as exertion. */
    public static final int JUMP_TICKS = 20;

    /**
     * Energy a second: nothing standing still, some walking, more running, swimming, climbing or
     * jumping, and the most while fighting.
     */
    public static int iridiumTurbine(Player player, ItemStack stack) {
        long now = player.level().getGameTime();
        ImplantState state = Implants.state(player);
        if (now - state.lastCombatTime <= COMBAT_TICKS) return IRIDIUM_TURBINE_COMBAT;
        if (player.isSprinting() || player.isSwimming() || player.onClimbable() && !player.onGround()
                || now - state.lastJumpTime <= JUMP_TICKS) {
            return IRIDIUM_TURBINE_EXERTION;
        }
        if (player.getDeltaMovement().horizontalDistanceSqr() > 1.0e-4) return IRIDIUM_TURBINE_WALK;
        return 0;
    }

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) Implants.state(player).lastJumpTime = player.level().getGameTime();
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        // Only blows from someone count, not falls, fire or poison.
        if (event.getSource().getEntity() == null) return;
        if (event.getEntity() instanceof ServerPlayer hurt) Implants.state(hurt).lastCombatTime = hurt.level().getGameTime();
        if (event.getSource().getEntity() instanceof ServerPlayer attacker && attacker != event.getEntity()) {
            Implants.state(attacker).lastCombatTime = attacker.level().getGameTime();
        }
    }
}
