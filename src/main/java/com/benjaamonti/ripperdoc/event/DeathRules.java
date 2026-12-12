package com.benjaamonti.ripperdoc.event;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.RipperdocConfig.DeathMode;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.Wear;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Drops a dead player's implants when the server config asks for it. */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class DeathRules {
    private DeathRules() {}

    /** Runs last, so a defibrillator can still save the player and the cortical stack can still drop its capsule. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player)) return;
        DeathMode mode = RipperdocConfig.DEATH_MODE.get();
        if (mode == DeathMode.KEEP) return;
        if (RipperdocConfig.DEATH_KEEP_INVENTORY.getAsBoolean()
                && player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;

        for (ItemStack stack : dropImplants(player, mode, player.getRandom())) {
            ItemEntity entity = new ItemEntity(player.level(), player.getX(), player.getY() + 0.5, player.getZ(), stack);
            entity.setDefaultPickUpDelay();
            player.level().addFreshEntity(entity);
        }
    }

    /** Takes the implants out, leaving natural parts, and returns them, worn as the mode says. */
    public static List<ItemStack> dropImplants(ServerPlayer player, DeathMode mode, RandomSource random) {
        List<ItemStack> removed = CyberwareManager.clear(player);
        if (mode == DeathMode.DROP_DAMAGED) {
            double chance = RipperdocConfig.DEATH_DAMAGE_CHANCE.get() / 100.0;
            for (ItemStack stack : removed) {
                if (Wear.canWear(stack) && random.nextDouble() < chance) {
                    Wear.add(stack, Wear.MAX / 4 + random.nextInt(Wear.MAX / 2 + 1));
                }
            }
        }
        return removed;
    }
}
