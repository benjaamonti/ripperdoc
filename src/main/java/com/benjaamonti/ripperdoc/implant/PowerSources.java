package com.benjaamonti.ripperdoc.implant;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModDataComponents;
import com.benjaamonti.ripperdoc.registry.ModEffects;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The stronger power sources: the internal reactor, which burns iridium fuel cells as the body draws on it, and the iridium
 * arterial turbine, which makes a lot while the body works hard and nothing at rest.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class PowerSources {
    private PowerSources() {}

    // ---- Internal reactor ----

    /** How long the poisoning from a spent cell lasts each time it's renewed, and its level. */
    public static final int POISON_TICKS = 100;
    public static final int POISON_AMPLIFIER = 1;

    /** Energy one iridium fuel cell holds. */
    public static int cellEnergy() {
        return RipperdocConfig.get(RipperdocConfig.REACTOR_CELL_ENERGY);
    }

    /** The most fuel the reactor holds, in energy. */
    public static int maxFuel() {
        return (int) Math.min(Integer.MAX_VALUE, (long) cellEnergy() * RipperdocConfig.get(RipperdocConfig.REACTOR_CELLS_HELD));
    }

    /** Fuel left at which the reactor warns that it's running low: a tenth of a cell. */
    public static int lowFuel() {
        return Math.max(1, cellEnergy() / 10);
    }

    /** Energy left in a reactor's cells. A reactor that was never fueled comes with one full cell. */
    public static int fuel(ItemStack reactor) {
        return Math.max(0, reactor.getOrDefault(ModDataComponents.REACTOR_FUEL.get(), cellEnergy()));
    }

    public static void setFuel(ItemStack reactor, int energy) {
        reactor.set(ModDataComponents.REACTOR_FUEL.get(), Math.max(0, energy));
    }

    /** Energy written short, like 360k, for messages and tooltips. */
    public static String shortEnergy(int energy) {
        if (energy >= 10_000) return energy / 1000 + "k";
        if (energy >= 1_000) return String.format(java.util.Locale.ROOT, "%.1fk", energy / 1000.0);
        return Integer.toString(energy);
    }

    /** A full borg's reactor is built into the body and runs without cells. */
    public static boolean runsWithoutFuel(Player player) {
        return CyberwareManager.data(player).isBorg();
    }

    /** Energy a second it can give: its full output, or what's left in the cell, and nothing once that's spent. */
    public static int reactor(Player player, ItemStack stack) {
        int output = RipperdocConfig.get(RipperdocConfig.REACTOR_OUTPUT);
        return runsWithoutFuel(player) ? output : Math.min(output, fuel(stack));
    }

    /**
     * Burns the energy the body actually took from the reactor in the last second (what went into implants or
     * storage, not what had nowhere to go), warns when the cells run low, and poisons the body once they're spent.
     */
    public static void reactorSecond(ServerPlayer player, ItemStack stack, boolean active) {
        if (runsWithoutFuel(player)) return;
        if (player.getAbilities().invulnerable) return;
        int fuel = fuel(stack);
        if (fuel > 0) {
            // Shut down (jammed by a quickhack, or broken) it gives nothing, so it burns nothing.
            if (!active) return;
            int given = Math.min(RipperdocConfig.get(RipperdocConfig.REACTOR_OUTPUT), fuel);
            int used = Math.max(0, given - Implants.state(player).lastWastedEnergy);
            if (used <= 0) return;
            int left = fuel - used;
            setFuel(stack, left);
            if (fuel > lowFuel() && left <= lowFuel() && left > 0) {
                player.sendSystemMessage(Component.translatable("ripperdoc.reactor.low_fuel", shortEnergy(left))
                        .withStyle(ChatFormatting.YELLOW));
            } else if (left <= 0) {
                player.sendSystemMessage(Component.translatable("ripperdoc.reactor.spent").withStyle(ChatFormatting.RED));
                player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0f, 0.5f);
            }
            // The tooltip shows thousands, so the client hears of it as those change.
            if (left / 1000 != fuel / 1000 || left <= 0) player.syncData(ModAttachments.CYBERWARE);
            return;
        }
        MobEffectInstance poison = player.getEffect(ModEffects.IRIDIUM_POISONING);
        if (poison == null || poison.getDuration() <= 20) {
            player.addEffect(new MobEffectInstance(ModEffects.IRIDIUM_POISONING, POISON_TICKS, POISON_AMPLIFIER, false, true, true));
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
        if ((long) fuel + cellEnergy() > maxFuel()) return Refuel.FULL;
        setFuel(reactor, fuel + cellEnergy());
        // A fresh cell clears the poisoning from the spent one.
        player.removeEffect(ModEffects.IRIDIUM_POISONING);
        player.syncData(ModAttachments.CYBERWARE);
        CyberwareManager.refresh(player);
        return Refuel.DONE;
    }

    // ---- Iridium arterial turbine ----

    public static final int IRIDIUM_TURBINE_WALK = 6;
    public static final int IRIDIUM_TURBINE_EXERTION = 11;
    public static final int IRIDIUM_TURBINE_COMBAT = 18;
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
