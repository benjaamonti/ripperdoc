package com.benjaamonti.ripperdoc.implant;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.registry.ModDataComponents;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Lungs, lower organs and skin: compressed oxygen, hyperoxygenation, liver filter, adrenaline, spikes and immunosuppressant. */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class OrganEffects {
    private OrganEffects() {}

    public static final int OXYGEN_RESERVE = 900;
    public static final float ADRENALINE_BELOW = 8.0f;
    public static final int ADRENALINE_ENERGY = 150;
    private static final ResourceLocation HYPEROXYGENATION = Ripperdoc.id("hyperoxygenation");

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !CyberwareManager.data(player).isInitialized()) return;
        tickOxygen(player);
        tickHyperoxygenation(player);
        tickImmunosuppressant(player);
    }

    // ---- Compressed oxygen ----

    /** Tops up air from the reserve while underwater, and refills the reserve slowly once out. */
    private static void tickOxygen(ServerPlayer player) {
        ItemStack implant = CyberwareManager.data(player).findInstalled(ModItems.COMPRESSED_OXYGEN.get());
        if (implant.isEmpty()) return;
        int reserve = implant.getOrDefault(ModDataComponents.STORED_AIR.get(), OXYGEN_RESERVE);
        int air = player.getAirSupply();
        int max = player.getMaxAirSupply();
        if (air < max && reserve > 0) {
            int added = Math.min(max - air, reserve);
            player.setAirSupply(air + added);
            implant.set(ModDataComponents.STORED_AIR.get(), reserve - added);
        } else if (air >= max && reserve < OXYGEN_RESERVE) {
            implant.set(ModDataComponents.STORED_AIR.get(), reserve + 1);
        }
    }

    // ---- Hyperoxygenation boost ----

    private static void tickHyperoxygenation(ServerPlayer player) {
        int ranks = Implants.active(player, ModItems.HYPEROXYGENATION_BOOST);
        boolean boosting = ranks > 0 && player.isSprinting() && player.onGround() && !player.isInWater();
        CyberwareManager.setModifier(player, Attributes.MOVEMENT_SPEED, HYPEROXYGENATION, 0.12 * ranks,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, boosting);
    }

    // ---- Liver filter ----

    @SubscribeEvent
    public static void onStartEating(LivingEntityUseItemEvent.Start event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isFood(event.getItem())) return;
        if (!Implants.isInstalled(player, ModItems.LIVER_FILTER)) return;
        ImplantState state = Implants.state(player);
        state.effectsBeforeEating.clear();
        for (MobEffectInstance effect : player.getActiveEffects()) {
            if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) state.effectsBeforeEating.add(effect.getEffect());
        }
    }

    /** Clears harmful effects that came from what was just eaten or drunk. */
    @SubscribeEvent
    public static void onFinishEating(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isFood(event.getItem())) return;
        if (!Implants.isInstalled(player, ModItems.LIVER_FILTER)) return;
        ImplantState state = Implants.state(player);
        List<Holder<MobEffect>> toRemove = new ArrayList<>();
        for (MobEffectInstance effect : player.getActiveEffects()) {
            if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL && !state.effectsBeforeEating.contains(effect.getEffect())) {
                toRemove.add(effect.getEffect());
            }
        }
        toRemove.forEach(player::removeEffect);
        state.effectsBeforeEating.clear();
    }

    private static boolean isFood(ItemStack stack) {
        UseAnim anim = stack.getUseAnimation();
        return anim == UseAnim.EAT || anim == UseAnim.DRINK;
    }

    // ---- Adrenaline pump ----

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isDeadOrDying()) return;
        if (player.getHealth() >= ADRENALINE_BELOW || !Implants.isInstalled(player, ModItems.ADRENALINE_PUMP)) return;
        ImplantState state = Implants.state(player);
        if (state.adrenalineSpent || !CyberwareManager.drawEnergy(player, ADRENALINE_ENERGY)) return;
        state.adrenalineSpent = true;
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 0, true, false));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 0, true, false));
    }

    // ---- Subdermal spikes ----

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(event.getSource().getDirectEntity() instanceof LivingEntity attacker) || event.getSource().getEntity() != attacker) return;
        if (!Implants.isInstalled(player, ModItems.SUBDERMAL_SPIKES)) return;
        // Heavy body armor covers the spikes.
        if (BrainEffects.isHeavy(player.getItemBySlot(EquipmentSlot.CHEST))) return;
        // Same odds and damage as Thorns III.
        if (player.getRandom().nextFloat() < 0.45f) {
            attacker.hurt(player.damageSources().thorns(player), 1 + player.getRandom().nextInt(4));
        }
    }

    // ---- Immunosuppressant ----

    /** Poison and hunger last longer with a suppressed immune system. */
    @SubscribeEvent
    public static void onEffectAdded(MobEffectEvent.Added event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Holder<MobEffect> effect = event.getEffectInstance().getEffect();
        if (!effect.equals(MobEffects.POISON) && !effect.equals(MobEffects.HUNGER)) return;
        ImplantState state = Implants.state(player);
        if (state.extendingEffect || !Implants.isInstalled(player, ModItems.IMMUNOSUPPRESSANT)) return;
        // Effects can't be changed while they're being added, so stretch it on the next tick.
        state.pendingImmunoEffects.add(effect);
    }

    private static void tickImmunosuppressant(Player player) {
        ImplantState state = Implants.state(player);
        if (state.pendingImmunoEffects.isEmpty()) return;
        state.extendingEffect = true;
        for (Holder<MobEffect> effect : state.pendingImmunoEffects) {
            MobEffectInstance current = player.getEffect(effect);
            if (current == null) continue;
            player.addEffect(new MobEffectInstance(effect, (int) (current.getDuration() * 1.8f), current.getAmplifier(),
                    current.isAmbient(), current.isVisible(), current.showIcon()));
        }
        state.extendingEffect = false;
        state.pendingImmunoEffects.clear();
    }
}
