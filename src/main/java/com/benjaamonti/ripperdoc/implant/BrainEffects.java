package com.benjaamonti.ripperdoc.implant;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.item.ExperienceCapsuleItem;
import com.benjaamonti.ripperdoc.registry.ModItems;
import com.benjaamonti.ripperdoc.network.ModNetwork;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
//? if <26.3 {
import net.minecraft.world.item.ArmorItem;
//?}
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Cortical stack, consciousness transmitter, ender jammer, neural contextualizer and threat matrix. */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class BrainEffects {
    private BrainEffects() {}

    // ---- Keeping experience through death ----

    /**
     * Remembers which brain implants the player died with. The death rules may take the implants out
     * right after this, before the experience drops and the player respawns.
     */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player)) return;
        ImplantState state = Implants.state(player);
        state.diedWithCorticalStack = Implants.isInstalled(player, ModItems.CORTICAL_STACK);
        state.diedWithTransmitter = Implants.isInstalled(player, ModItems.CONSCIOUSNESS_TRANSMITTER);

        // The cortical stack drops a capsule holding every experience point.
        if (!state.diedWithCorticalStack || keepsInventory(player) || player.totalExperience <= 0) return;
        ItemStack capsule = ExperienceCapsuleItem.withExperience(new ItemStack(ModItems.EXPERIENCE_CAPSULE.get()), player.totalExperience);
        ItemEntity entity = new ItemEntity(player.level(), player.getX(), player.getY() + 0.5, player.getZ(), capsule);
        entity.setDefaultPickUpDelay();
        player.level().addFreshEntity(entity);
    }

    /** With either implant, the experience isn't spilled as orbs. */
    @SubscribeEvent
    public static void onExperienceDrop(LivingExperienceDropEvent event) {
        if (event.getEntity() instanceof Player player) {
            ImplantState state = Implants.state(player);
            if (state.diedWithCorticalStack || state.diedWithTransmitter) event.setDroppedExperience(0);
        }
    }

    /** The consciousness transmitter brings back part of the experience on respawn. */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        Player original = event.getOriginal();
        if (!event.isWasDeath() || !Implants.state(original).diedWithTransmitter || keepsInventory(original)) return;
        int restored = (int) (0.9 * Math.min(100, original.experienceLevel * 7));
        event.getEntity().giveExperiencePoints(restored);
    }

    private static boolean keepsInventory(Player player) {
        return player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY);
    }

    // ---- Ender jammer ----

    public static final double JAMMER_RANGE = 25.0;

    @SubscribeEvent
    public static void onEnderTeleport(EntityTeleportEvent.EnderEntity event) {
        if (isJammed(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onPearlTeleport(EntityTeleportEvent.EnderPearl event) {
        if (isJammed(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    //? if >=26.3 {
    /*public static void onChorusTeleport(EntityTeleportEvent.ItemConsumption event) {
    *///?} else {
    public static void onChorusTeleport(EntityTeleportEvent.ChorusFruit event) {
    //?}
        if (isJammed(event.getEntity())) event.setCanceled(true);
    }

    /** True if the entity or any player near it has a working ender jammer. */
    public static boolean isJammed(Entity entity) {
        Level level = entity.level();
        if (level.isClientSide()) return false;
        for (Player player : level.players()) {
            if (player.distanceToSqr(entity) <= JAMMER_RANGE * JAMMER_RANGE && Implants.isActive(player, ModItems.ENDER_JAMMER)) {
                return true;
            }
        }
        return false;
    }

    // ---- Neural contextualizer ----

    /** Switches to the best hotbar tool for the block being mined. */
    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isShiftKeyDown()) return;
        if (!Implants.isActive(player, ModItems.NEURAL_CONTEXTUALIZER)) return;

        Inventory inventory = player.getInventory();
        ItemStack held = inventory.getSelected();
        if (held.is(ItemTags.SWORDS)) return;

        BlockState state = event.getState();
        float bestScore = toolScore(held, state);
        int best = -1;
        for (int i = 0; i < Inventory.getSelectionSize(); i++) {
            if (i == inventory.selected) continue;
            float score = toolScore(inventory.getItem(i), state);
            if (score > bestScore) {
                best = i;
                bestScore = score;
            }
        }
        // Only switch to something that actually helps.
        if (best >= 0 && bestScore > 1.0f) {
            inventory.selected = best;
            player.connection.send(new ClientboundSetCarriedItemPacket(best));
        }
    }

    /** Tools that get drops always beat ones that don't; after that, faster is better. */
    private static float toolScore(ItemStack stack, BlockState state) {
        if (stack.isEmpty()) return 0;
        return (stack.isCorrectToolForDrops(state) ? 1000 : 0) + stack.getDestroySpeed(state);
    }

    // ---- Threat matrix ----

    public static final float DODGE_CHANCE_ARMOR = 0.70f;
    public static final float DODGE_CHANCE_NO_ARMOR = 0.65f;

    /** Dodges most attacks while wearing light armor or none. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getSource().getEntity() == null) return;
        if (!Implants.isActive(player, ModItems.THREAT_MATRIX)) return;
        // Like vanilla's hurt cooldown: no dodging while still recovering from a hit.
        if (player.invulnerableTime > 10) return;

        boolean armor = false;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (!slot.isArmor()) continue;
            ItemStack worn = player.getItemBySlot(slot);
            if (worn.isEmpty()) continue;
            if (isHeavy(worn)) return;
            armor = true;
        }
        if (player.getRandom().nextFloat() < (armor ? DODGE_CHANCE_ARMOR : DODGE_CHANCE_NO_ARMOR)) {
            event.setCanceled(true);
            player.invulnerableTime = 20;
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_ATTACK_WEAK, SoundSource.PLAYERS, 0.8f, 1.6f);
            ModNetwork.sendIfListening(player, ModNetwork.Dodged.INSTANCE);
        }
    }

    /** Armor made of a material that would make a chestplate stronger than iron's chain. */
    public static boolean isHeavy(ItemStack worn) {
        //? if >=26.3 {
        /*// Armor items no longer know their material, only the look they wear; match the look to a material.
        var equippable = worn.get(net.minecraft.core.component.DataComponents.EQUIPPABLE);
        if (equippable == null || equippable.assetId().isEmpty()) return false;
        var material = HEAVY_BY_ASSET.get(equippable.assetId().get());
        if (material != null) return material;
        // Armor from other mods: heavier than leather in its slot.
        double[] armor = {0};
        worn.forEachModifier(equippable.slot(), (attribute, modifier) -> {
            if (attribute.is(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR)) armor[0] += modifier.amount();
        });
        return armor[0] > (equippable.slot() == net.minecraft.world.entity.EquipmentSlot.CHEST ? 3
                : equippable.slot() == net.minecraft.world.entity.EquipmentSlot.LEGS ? 2 : 1);
        *///?} else {
        return worn.getItem() instanceof ArmorItem armor
                && armor.getMaterial().value().getDefense(ArmorItem.Type.CHESTPLATE) > 4;
        //?}
    }

    //? if >=26.3 {
    /*private static final java.util.Map<net.minecraft.resources.ResourceKey<net.minecraft.world.item.equipment.EquipmentAsset>, Boolean> HEAVY_BY_ASSET =
            java.util.stream.Stream.of(
                    net.minecraft.world.item.equipment.ArmorMaterials.LEATHER, net.minecraft.world.item.equipment.ArmorMaterials.COPPER,
                    net.minecraft.world.item.equipment.ArmorMaterials.CHAINMAIL, net.minecraft.world.item.equipment.ArmorMaterials.IRON,
                    net.minecraft.world.item.equipment.ArmorMaterials.GOLD, net.minecraft.world.item.equipment.ArmorMaterials.DIAMOND,
                    net.minecraft.world.item.equipment.ArmorMaterials.TURTLE_SCUTE, net.minecraft.world.item.equipment.ArmorMaterials.NETHERITE,
                    com.benjaamonti.ripperdoc.registry.ModArmorMaterials.MIRRORSHADES, com.benjaamonti.ripperdoc.registry.ModArmorMaterials.MIRRORSHADES_ROUND,
                    com.benjaamonti.ripperdoc.registry.ModArmorMaterials.BIKER_JACKET, com.benjaamonti.ripperdoc.registry.ModArmorMaterials.TRENCH_COAT)
            .collect(java.util.stream.Collectors.toMap(net.minecraft.world.item.equipment.ArmorMaterial::assetId,
                    m -> m.defense().getOrDefault(net.minecraft.world.item.equipment.ArmorType.CHESTPLATE, 0) > 4));
    *///?}
}
