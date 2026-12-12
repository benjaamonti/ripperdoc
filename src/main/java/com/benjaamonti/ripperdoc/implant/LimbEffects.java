package com.benjaamonti.ripperdoc.implant;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Arm, hand, leg and foot upgrades. */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class LimbEffects {
    private LimbEffects() {}

    private static final ResourceLocation CLAWS = Ripperdoc.id("retractable_claws");
    private static final ResourceLocation AQUATIC = Ripperdoc.id("aquatic_propulsion");
    public static final double CLAWS_DAMAGE = 5.5;

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !CyberwareManager.data(player).isInitialized()) return;

        // Claws come out when the main hand is empty and the arm behind it is cyber.
        boolean claws = player.getMainHandItem().isEmpty() && Implants.mainArmIsCyber(player)
                && Implants.isActive(player, ModItems.RETRACTABLE_CLAWS);
        CyberwareManager.setModifier(player, Attributes.ATTACK_DAMAGE, CLAWS, CLAWS_DAMAGE, AttributeModifier.Operation.ADD_VALUE, claws);

        // Each cyberleg drives the aquatic propulsion.
        int legs = Implants.isActive(player, ModItems.AQUATIC_PROPULSION) ? Implants.cyberlegs(player) : 0;
        CyberwareManager.setModifier(player, NeoForgeMod.SWIM_SPEED, AQUATIC, 0.75 * legs, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, legs > 0);

        // Spurs speed up the horse being ridden.
        if (player.tickCount % 20 == 0 && player.getVehicle() instanceof AbstractHorse horse
                && Implants.isInstalled(player, ModItems.IMPLANTED_SPURS)) {
            horse.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 5, true, false));
        }
    }

    // ---- Quickdraw flywheels ----

    /** Bows draw twice as fast. */
    @SubscribeEvent
    public static void onUseTick(LivingEntityUseItemEvent.Tick event) {
        if (event.getEntity() instanceof Player player && event.getItem().getItem() instanceof BowItem
                && Implants.isActive(player, ModItems.QUICKDRAW_FLYWHEELS)) {
            event.setDuration(event.getDuration() - 1);
        }
    }

    // ---- Reinforced fist ----

    private static boolean hasFist(Player player) {
        return player.getMainHandItem().isEmpty() && Implants.mainArmIsCyber(player) && Implants.isActive(player, ModItems.REINFORCED_FIST);
    }

    /** An empty cyber hand mines like a stone pickaxe. */
    @SubscribeEvent
    public static void onHarvestCheck(PlayerEvent.HarvestCheck event) {
        BlockState state = event.getTargetBlock();
        if (!event.canHarvest() && hasFist(event.getEntity()) && !state.is(BlockTags.INCORRECT_FOR_STONE_TOOL)) {
            event.setCanHarvest(true);
        }
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (event.getState().is(BlockTags.MINEABLE_WITH_PICKAXE) && hasFist(event.getEntity())) {
            event.setNewSpeed(event.getNewSpeed() * 4.0f);
        }
    }

    // ---- Fine manipulators ----

    /** Opens a crafting grid anywhere. Returns false if the player can't. */
    public static boolean openPortableCrafting(ServerPlayer player) {
        if (!Implants.isActive(player, ModItems.FINE_MANIPULATORS)) return false;
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new CraftingMenu(id, inventory),
                Component.translatable("container.crafting")));
        return true;
    }

    // ---- Linear actuators ----

    /** Jump higher with each cyberleg. Sneak-jumping launches you where you're looking. */
    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntity() instanceof Player player) || !Implants.isActive(player, ModItems.LINEAR_ACTUATORS)) return;
        int legs = Implants.cyberlegs(player);
        if (legs == 0) return;
        Vec3 motion = player.getDeltaMovement();
        if (player.isShiftKeyDown()) {
            Vec3 look = player.getViewVector(0.5f);
            double total = Math.abs(look.z + look.x);
            double up = Math.max(look.y, total);
            player.setDeltaMovement(motion.add(look.x * legs, legs * up / 3.0, look.z * legs));
        } else {
            player.setDeltaMovement(motion.add(0, legs * 0.1375, 0));
        }
    }

    // ---- Fall bracers ----

    /** Small falls are absorbed completely. */
    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player player && event.getSource().is(DamageTypeTags.IS_FALL)
                && event.getAmount() <= 6.0f && Implants.isInstalled(player, ModItems.FALL_BRACERS)) {
            event.setCanceled(true);
        }
    }
}
