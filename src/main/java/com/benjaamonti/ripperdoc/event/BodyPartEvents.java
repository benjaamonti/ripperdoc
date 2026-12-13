package com.benjaamonti.ripperdoc.event;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.Essential;
import com.benjaamonti.ripperdoc.npc.RipperdocNpc;
import com.benjaamonti.ripperdoc.surgery.SurgeryChamberBlock;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * What happens when a body is missing parts that aren't fatal: arms, lower organs and skin.
 * These run on both sides so the client doesn't predict actions the server will refuse.
 * <p>
 * A hand with no arm behind it can't do anything, except reach for what puts an arm back: a
 * Surgery Chamber or a ripperdoc. A cyberarm without power isn't a missing arm: it does everything a
 * hand does, only slowly and weakly (see {@link CyberwareManager.Grip#WEAK}).
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class BodyPartEvents {
    private BodyPartEvents() {}

    private static void blockIfNoArm(Player player, InteractionHand hand, ICancellableEvent event) {
        if (!CyberwareManager.canUseHand(player, hand == InteractionHand.MAIN_HAND)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        blockIfNoArm(event.getEntity(), event.getHand(), event);
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        // Lying down on the table or using the screens is all it takes to get an arm back.
        if (event.getLevel().getBlockState(event.getPos()).getBlock() instanceof SurgeryChamberBlock) return;
        blockIfNoArm(event.getEntity(), event.getHand(), event);
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        blockIfNoArm(event.getEntity(), InteractionHand.MAIN_HAND, event);
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getTarget() instanceof RipperdocNpc) return;
        blockIfNoArm(event.getEntity(), event.getHand(), event);
    }

    //? if <26.3 {
    @SubscribeEvent
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (event.getTarget() instanceof RipperdocNpc) return;
        blockIfNoArm(event.getEntity(), event.getHand(), event);
    }
    //?}

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        blockIfNoArm(event.getEntity(), InteractionHand.MAIN_HAND, event);
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        switch (CyberwareManager.grip(event.getEntity(), true)) {
            case NONE -> event.setNewSpeed(0);
            case WEAK -> event.setNewSpeed(event.getNewSpeed() * RipperdocConfig.UNPOWERED_ARM_MINING.get().floatValue());
            default -> {}
        }
    }

    /** A blow from a cyberarm without power lands, but weakly. */
    @SubscribeEvent
    public static void onWeakBlow(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof Player attacker && event.getSource().getDirectEntity() == attacker
                && CyberwareManager.grip(attacker, true) == CyberwareManager.Grip.WEAK) {
            event.setAmount(event.getAmount() * RipperdocConfig.UNPOWERED_ARM_DAMAGE.get().floatValue());
        }
    }

    /** Without working lower organs, food can't be digested. */
    @SubscribeEvent
    public static void onStartEating(LivingEntityUseItemEvent.Start event) {
        if (!(event.getEntity() instanceof Player player)) return;
        FoodProperties food = event.getItem().get(DataComponents.FOOD);
        if (food != null && !hasWorking(player, Essential.ORGANS)) event.setCanceled(true);
    }

    /** ...and hunger stands still: nothing is digested, nothing is burned. */
    //? if >=26.3 {
    /*// Exhaustion can't be set any more, so the food level and saturation from before the tick are
    // put back after it.
    private static final java.util.Map<Player, float[]> HUNGER_BEFORE_TICK = new java.util.WeakHashMap<>();

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide() && !hasWorking(player, Essential.ORGANS)) {
            HUNGER_BEFORE_TICK.put(player, new float[] {player.getFoodData().getFoodLevel(), player.getFoodData().getSaturationLevel()});
        }
    }

    @SubscribeEvent
    public static void onPlayerTickPost(PlayerTickEvent.Post event) {
        float[] before = HUNGER_BEFORE_TICK.remove(event.getEntity());
        if (before == null) return;
        event.getEntity().getFoodData().setFoodLevel((int) before[0]);
        event.getEntity().getFoodData().setSaturation(before[1]);
    }
    *///?} else {
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide() && !hasWorking(player, Essential.ORGANS)) {
            player.getFoodData().setExhaustion(0);
        }
    }
    //?}

    /** Skin is the first layer of armor; without it, everything hurts more. */
    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player player) {
            CyberwareData data = CyberwareManager.data(player);
            if (data.isInitialized() && data.findEssential(Essential.SKIN) == null) {
                event.setAmount(event.getAmount() * 1.25f);
            }
        }
    }

    private static boolean hasWorking(Player player, Essential essential) {
        CyberwareData data = CyberwareManager.data(player);
        return !data.isInitialized() || data.hasWorkingEssential(essential);
    }
}
