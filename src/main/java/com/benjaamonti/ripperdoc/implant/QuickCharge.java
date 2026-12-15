package com.benjaamonti.ripperdoc.implant;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;

/**
 * The quick ways back to power, so energy works like hunger: a night's sleep fills the battery,
 * and a meal gives a metabolic generator a burst on top of what it makes over time.
 * (The third way, the charge capsule, is an item of its own.)
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class QuickCharge {
    private QuickCharge() {}

    /** Fills the battery after a night slept through. Returns the energy that went in. */
    public static int sleptThroughTheNight(ServerPlayer player) {
        if (!RipperdocConfig.SLEEP_FILLS_BATTERY.getAsBoolean()) return 0;
        int added = CyberwareManager.charge(player, Integer.MAX_VALUE);
        if (added > 0) {
            player.displayClientMessage(Component.translatable("ripperdoc.sleep.charged").withStyle(ChatFormatting.AQUA), true);
        }
        return added;
    }

    /** The burst a metabolic generator gives for a meal. Returns the energy that went in. */
    public static int ate(ServerPlayer player, ItemStack food) {
        FoodProperties properties = food.get(DataComponents.FOOD);
        if (properties == null || properties.nutrition() <= 0) return 0;
        if (!Implants.isActive(player, ModItems.METABOLIC_GENERATOR)) return 0;
        return CyberwareManager.charge(player, properties.nutrition() * RipperdocConfig.ENERGY_PER_FOOD_EATEN.getAsInt());
    }

    /** Fired when everyone's asleep and the night is skipped, while they're still in bed. */
    @SubscribeEvent
    public static void onNightSkipped(SleepFinishedTimeEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        for (ServerPlayer player : level.players()) {
            if (player.isSleepingLongEnough()) sleptThroughTheNight(player);
        }
    }

    @SubscribeEvent
    public static void onFinishEating(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer player) ate(player, event.getItem());
    }
}
