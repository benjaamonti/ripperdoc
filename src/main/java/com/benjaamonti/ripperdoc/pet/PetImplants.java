package com.benjaamonti.ripperdoc.pet;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModSounds;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Implants for pets. An owner puts one in by using it on their own tamed pet, and takes the
 * last one out again with shears while sneaking. The pet keeps its implants until it dies,
 * when they drop with the rest of its loot.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class PetImplants {
    public enum Result {
        OK, NOT_A_PET, NOT_YOURS, ALREADY, DOESNT_FIT
    }

    private static final ResourceLocation ARMOR = Ripperdoc.id("pet_armor_plating");
    private static final ResourceLocation TOUGHNESS = Ripperdoc.id("pet_armor_plating_toughness");
    private static final ResourceLocation JAW = Ripperdoc.id("pet_titanium_jaw");
    private static final ResourceLocation SERVOS = Ripperdoc.id("pet_leg_servos");

    public static final double ARMOR_BONUS = 8;
    public static final double TOUGHNESS_BONUS = 2;
    public static final double JAW_BONUS = 4;
    public static final double SERVO_BONUS = 0.3;
    /** Ticks between each half heart the nanites heal. */
    public static final int REGEN_INTERVAL = 40;

    private PetImplants() {}

    public static PetCyberware get(Entity pet) {
        return pet.getData(ModAttachments.PET_CYBERWARE);
    }

    /** Pets a titanium jaw fits. Wolves and cats; a pack can add others. */
    public static final TagKey<EntityType<?>> PETS_THAT_BITE = TagKey.create(Registries.ENTITY_TYPE, Ripperdoc.id("pets_that_bite"));

    /** Whether this pet can take the implant at all (the jaw only fits pets that bite). */
    public static boolean fits(LivingEntity pet, PetImplant implant) {
        return implant != PetImplant.TITANIUM_JAW
                || pet.getType().builtInRegistryHolder().is(PETS_THAT_BITE) && pet.getAttribute(Attributes.ATTACK_DAMAGE) != null;
    }

    /** Puts an implant in a pet if the player may. Only changes anything on the server. */
    public static Result install(Player player, Entity target, PetImplant implant) {
        if (!(target instanceof LivingEntity pet) || !(target instanceof OwnableEntity ownable) || ownable.getOwnerUUID() == null) {
            return Result.NOT_A_PET;
        }
        if (!player.getUUID().equals(ownable.getOwnerUUID())) return Result.NOT_YOURS;
        PetCyberware current = get(pet);
        if (current.has(implant)) return Result.ALREADY;
        if (!fits(pet, implant)) return Result.DOESNT_FIT;
        if (!pet.level().isClientSide()) set(pet, current.with(implant));
        return Result.OK;
    }

    /** Takes the last implant out of the owner's pet, or returns empty. */
    public static ItemStack removeLast(Player player, Entity target) {
        if (!(target instanceof LivingEntity pet) || !(target instanceof OwnableEntity ownable)
                || !player.getUUID().equals(ownable.getOwnerUUID())) return ItemStack.EMPTY;
        PetCyberware current = get(pet);
        if (current.isEmpty()) return ItemStack.EMPTY;
        PetImplant last = current.implants().get(current.implants().size() - 1);
        if (!pet.level().isClientSide()) set(pet, current.withoutLast());
        return new ItemStack(PetImplantItem.byImplant(last));
    }

    public static void set(LivingEntity pet, PetCyberware cyberware) {
        if (cyberware.isEmpty()) pet.removeData(ModAttachments.PET_CYBERWARE);
        else pet.setData(ModAttachments.PET_CYBERWARE, cyberware);
        pet.syncData(ModAttachments.PET_CYBERWARE);
        apply(pet, cyberware);
    }

    /** Brings the pet's attribute modifiers in line with its implants. */
    public static void apply(LivingEntity pet, PetCyberware cyberware) {
        boolean plated = cyberware.has(PetImplant.ARMOR_PLATING);
        modifier(pet, Attributes.ARMOR, ARMOR, plated ? ARMOR_BONUS : 0, AttributeModifier.Operation.ADD_VALUE);
        modifier(pet, Attributes.ARMOR_TOUGHNESS, TOUGHNESS, plated ? TOUGHNESS_BONUS : 0, AttributeModifier.Operation.ADD_VALUE);
        modifier(pet, Attributes.ATTACK_DAMAGE, JAW, cyberware.has(PetImplant.TITANIUM_JAW) ? JAW_BONUS : 0,
                AttributeModifier.Operation.ADD_VALUE);
        modifier(pet, Attributes.MOVEMENT_SPEED, SERVOS, cyberware.has(PetImplant.LEG_SERVOS) ? SERVO_BONUS : 0,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    private static void modifier(LivingEntity pet, Holder<Attribute> attribute, ResourceLocation id, double amount,
            AttributeModifier.Operation operation) {
        AttributeInstance instance = pet.getAttribute(attribute);
        if (instance == null) return;
        if (amount == 0) instance.removeModifier(id);
        else instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        ItemStack held = event.getItemStack();
        Entity target = event.getTarget();
        if (held.getItem() instanceof PetImplantItem item) {
            Result result = install(player, target, item.implant());
            if (result == Result.NOT_A_PET) return;
            event.setCanceled(true);
            //? if >=26.3 {
            /*event.setCancellationResult(InteractionResult.SUCCESS);
            *///?} else {
            event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide()));
            //?}
            if (player.level().isClientSide()) return;
            if (result == Result.OK) {
                Component name = held.getHoverName();
                held.consume(1, player);
                player.level().playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.SURGERY_DONE.get(),
                        SoundSource.NEUTRAL, 0.8f, 1.2f);
                if (player.level() instanceof ServerLevel level) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY(0.6), target.getZ(),
                            12, 0.3, 0.3, 0.3, 0.05);
                }
                player.displayClientMessage(Component.translatable("ripperdoc.pet.installed", name, target.getDisplayName()), true);
            } else {
                player.displayClientMessage(Component.translatable("ripperdoc.pet." + result.name().toLowerCase(java.util.Locale.ROOT),
                        target.getDisplayName()), true);
            }
        } else if (held.is(Items.SHEARS) && player.isShiftKeyDown() && target instanceof OwnableEntity
                && !get(target).isEmpty()) {
            ItemStack removed = removeLast(player, target);
            if (removed.isEmpty()) return;
            event.setCanceled(true);
            //? if >=26.3 {
            /*event.setCancellationResult(InteractionResult.SUCCESS);
            *///?} else {
            event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide()));
            //?}
            if (player.level().isClientSide()) return;
            held.hurtAndBreak(1, player, net.minecraft.world.entity.LivingEntity.getSlotForHand(event.getHand()));
            player.level().playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.SHEEP_SHEAR,
                    SoundSource.NEUTRAL, 0.8f, 1.4f);
            Component name = removed.getHoverName();
            if (!player.getInventory().add(removed)) player.drop(removed, false);
            player.displayClientMessage(Component.translatable("ripperdoc.pet.removed", name, target.getDisplayName()), true);
        }
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof LivingEntity pet)) return;
        if (pet.hasData(ModAttachments.PET_CYBERWARE)) apply(pet, get(pet));
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity pet) || pet.level().isClientSide()) return;
        if (pet.tickCount % REGEN_INTERVAL != 0 || !pet.isAlive() || pet.getHealth() >= pet.getMaxHealth()) return;
        if (pet.hasData(ModAttachments.PET_CYBERWARE) && get(pet).has(PetImplant.NANITE_REGENERATOR)) pet.heal(1);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity pet = event.getEntity();
        if (!pet.hasData(ModAttachments.PET_CYBERWARE)) return;
        for (PetImplant implant : get(pet).implants()) {
            event.getDrops().add(new ItemEntity(pet.level(), pet.getX(), pet.getY(), pet.getZ(),
                    new ItemStack(PetImplantItem.byImplant(implant))));
        }
    }
}
