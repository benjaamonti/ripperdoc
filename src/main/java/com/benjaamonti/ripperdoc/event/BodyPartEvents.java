package com.benjaamonti.ripperdoc.event;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.Essential;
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
        blockIfNoArm(event.getEntity(), event.getHand(), event);
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        blockIfNoArm(event.getEntity(), InteractionHand.MAIN_HAND, event);
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        blockIfNoArm(event.getEntity(), event.getHand(), event);
    }

    //? if <26.3 {
    @SubscribeEvent
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        blockIfNoArm(event.getEntity(), event.getHand(), event);
    }
    //?}

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        blockIfNoArm(event.getEntity(), InteractionHand.MAIN_HAND, event);
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (!CyberwareManager.canUseHand(event.getEntity(), true)) event.setNewSpeed(0);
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
