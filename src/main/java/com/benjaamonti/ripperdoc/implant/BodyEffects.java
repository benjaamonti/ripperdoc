package com.benjaamonti.ripperdoc.implant;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Muscles and bones: wired reflexes, citrate enhancement, the flexible skeleton and the titanium skull. */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class BodyEffects {
    private BodyEffects() {}

    /** Ticks without being hit before wired reflexes react to a new attack. */
    public static final int REFLEX_CALM_TICKS = 120;

    /**
     * Wired reflexes, rank 2 and up: when attacked in melee out of nowhere, draw the best weapon in the hotbar.
     * Rank 3 also turns to face the attacker.
     */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player)) return;
        Entity attacker = event.getSource().getEntity();
        if (attacker == null || event.getSource().getDirectEntity() != attacker) return;

        int rank = Implants.active(player, ModItems.WIRED_REFLEXES);
        long now = player.level().getGameTime();
        boolean calm = now - Implants.state(player).lastHurtTime > REFLEX_CALM_TICKS;
        if (rank < 2 || !calm) return;

        Inventory inventory = player.getInventory();
        if (player.isUsingItem() || attackDamage(inventory.getSelected()) > 0) {
            // Already holding a weapon.
        } else {
            int best = -1;
            double bestDamage = 0;
            for (int i = 0; i < Inventory.getSelectionSize(); i++) {
                double damage = attackDamage(inventory.getItem(i));
                if (damage > bestDamage) {
                    best = i;
                    bestDamage = damage;
                }
            }
            if (best >= 0) {
                inventory.selected = best;
                player.connection.send(new ClientboundSetCarriedItemPacket(best));
            }
        }
        if (rank >= 3) {
            player.lookAt(EntityAnchorArgument.Anchor.EYES, attacker.getEyePosition());
        }
    }

    /** Attack damage an item adds when held, or 0 if it isn't a weapon. */
    private static double attackDamage(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        ItemAttributeModifiers modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        double damage = 0;
        for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
            if (entry.attribute().value() == Attributes.ATTACK_DAMAGE.value()) damage += entry.modifier().amount();
        }
        return damage;
    }

    /** Citrate enhancement and the flexible titanium skeleton: bones that flex take a third of the fall damage. */
    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player
                && (Implants.isInstalled(player, ModItems.CITRATE_ENHANCEMENT)
                || Implants.isInstalled(player, ModItems.FLEXIBLE_TITANIUM_SKELETON)
                || Implants.isInstalled(player, ModItems.FLEXIBLE_IRIDIUM_SKELETON))) {
            event.setDamageMultiplier(event.getDamageMultiplier() / 3.0f);
        }
    }

    /** Titanium skull: flying into a wall does nothing, and falling blocks hurt half as much. */
    @SubscribeEvent
    public static void onHeadHit(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || !(Implants.isActive(player, ModItems.TITANIUM_SKULL)
                || Implants.isActive(player, ModItems.IRIDIUM_SKULL))) return;
        DamageSource source = event.getSource();
        if (source.is(DamageTypes.FLY_INTO_WALL)) {
            event.setCanceled(true);
        } else if (source.is(DamageTypes.FALLING_ANVIL) || source.is(DamageTypes.FALLING_BLOCK)
                || source.is(DamageTypes.FALLING_STALACTITE)) {
            event.setAmount(event.getAmount() * 0.5f);
        }
    }
}
