package com.benjaamonti.ripperdoc.cyberware;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModDataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AnvilUpdateEvent;

/**
 * Implants wear out with use and stop working once fully worn, until they're repaired with chrome
 * plating at an anvil. Natural parts and the parts that replace them (cyberarms, cyberhearts...)
 * never wear, so a worn implant can't leave anyone stuck without a vital part.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class Wear {
    /** Wear at which an implant stops working. */
    public static final int MAX = 1000;
    /** Wear each chrome plating takes off at an anvil. */
    public static final int REPAIR_PER_PLATING = MAX / 4;

    private Wear() {}

    public static boolean canWear(ItemStack stack) {
        return stack.getItem() instanceof ImplantItem implant && !implant.isNatural() && implant.essential() == null
                && !isIridium(stack);
    }

    /** Iridium parts, and anything coated in iridium at the forge, never wear. */
    public static boolean isIridium(ItemStack stack) {
        return Boolean.TRUE.equals(stack.get(com.benjaamonti.ripperdoc.registry.ModDataComponents.IRIDIUM_COATED.get()))
                || net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().startsWith("iridium_")
                || net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().equals("flexible_iridium_skeleton");
    }

    public static int get(ItemStack stack) {
        return canWear(stack) ? Mth.clamp(stack.getOrDefault(ModDataComponents.WEAR.get(), 0), 0, MAX) : 0;
    }

    public static void set(ItemStack stack, int wear) {
        if (wear <= 0) stack.remove(ModDataComponents.WEAR.get());
        else stack.set(ModDataComponents.WEAR.get(), Math.min(wear, MAX));
    }

    public static boolean isBroken(ItemStack stack) {
        return get(stack) >= MAX;
    }

    /** Adds wear. Returns true if this is what broke the implant. */
    public static boolean add(ItemStack stack, int amount) {
        if (!canWear(stack) || amount <= 0 || isBroken(stack)) return false;
        set(stack, get(stack) + amount);
        return isBroken(stack);
    }

    /** One point of wear on every working implant. Called every few seconds of play. */
    public static void wearDown(ServerPlayer player) {
        CyberwareData data = CyberwareManager.ensureInitialized(player);
        List<CyberwareData.Entry> entries = data.entries();
        boolean[] powered = data.powered();
        boolean broke = false;
        for (int i = 0; i < entries.size(); i++) {
            ItemStack stack = entries.get(i).stack();
            if (!canWear(stack) || !ImplantItem.isEnabled(stack) || (i < powered.length && !powered[i])) continue;
            // Military-grade chrome takes half the wear.
            if (ImplantItem.isMilitaryGrade(stack) && player.getRandom().nextBoolean()) continue;
            if (add(stack, 1)) {
                broke = true;
                player.sendSystemMessage(Component.translatable("ripperdoc.wear.broke", stack.getHoverName())
                        .withStyle(ChatFormatting.RED));
            }
        }
        if (broke) CyberwareManager.refresh(player);
        else player.syncData(ModAttachments.CYBERWARE);
    }

    /** True every so many seconds of play, per the server config. */
    public static boolean isDue(ServerPlayer player) {
        int interval = RipperdocConfig.WEAR_INTERVAL.getAsInt();
        return interval > 0 && (player.tickCount / 20) % interval == 0;
    }

    /** Chrome plating on a worn implant at an anvil repairs a quarter of it per plating. */
    @SubscribeEvent
    public static void onAnvil(AnvilUpdateEvent event) {
        ItemStack implant = event.getLeft();
        ItemStack plating = event.getRight();
        if (!canWear(implant) || get(implant) <= 0 || !plating.is(BuiltInRegistries.ITEM.get(Ripperdoc.id("chrome_plating")))) return;

        int wear = get(implant);
        int used = Math.min(plating.getCount(), Mth.ceil(wear / (float) REPAIR_PER_PLATING));
        ItemStack output = implant.copyWithCount(1);
        set(output, wear - used * REPAIR_PER_PLATING);
        event.setOutput(output);
        event.setMaterialCost(used);
        event.setCost(used);
    }
}
