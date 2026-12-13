package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.implant.PowerSources;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Shows how much fuel is left in an internal reactor, right under its name. */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
public final class PowerSourcesClient {
    private PowerSourcesClient() {}

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(ModItems.INTERNAL_REACTOR.get()) || event.getToolTip().isEmpty()) return;
        int fuel = PowerSources.fuel(stack);
        Component line = fuel <= 0
                ? Component.translatable("ripperdoc.reactor.tooltip.spent").withStyle(ChatFormatting.RED)
                : Component.translatable("ripperdoc.reactor.tooltip.fuel", PowerSources.shortEnergy(fuel),
                        PowerSources.shortEnergy(PowerSources.maxFuel()))
                        .withStyle(fuel <= PowerSources.lowFuel() ? ChatFormatting.YELLOW : ChatFormatting.GREEN);
        event.getToolTip().add(1, line);
    }
}
