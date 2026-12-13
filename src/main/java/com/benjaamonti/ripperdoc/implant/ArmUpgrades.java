package com.benjaamonti.ripperdoc.implant;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.LimbTier;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The arm and hand weapons and tools adapted from Cybernetics by Perigrine33 (MIT): drill fist,
 * firestarter, ripper claw, heavy knuckles and mantis blades. Like the retractable claws, each one
 * works through an empty main hand whose arm is a cyberarm.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class ArmUpgrades {
    private ArmUpgrades() {}

    public static final float DRILL_SPEED = 8.0f;
    public static final int FIRESTARTER_ENERGY = 5;
    public static final int FIRESTARTER_FIRE_TICKS = 100;
    public static final double RIPPER_CLAW_DAMAGE = 2.0;
    /** Added to a cyberzombie's chance (in percent) of dropping an implant when the claw kills it. */
    public static final double RIPPER_CLAW_SALVAGE = 25.0;
    public static final double KNUCKLES_DAMAGE = 6.0;
    public static final double KNUCKLES_SPEED = -3.0;
    public static final float SMASH_MIN_FALL = 1.5f;
    public static final int COPPER_BLADE_DRAIN = 50;
    public static final int IRON_BLADE_SHIELD_TICKS = 40;
    public static final float TITANIUM_BLADE_EXECUTE = 3.0f;

    private static final ResourceLocation RIPPER_CLAW = Ripperdoc.id("ripper_claw");
    private static final ResourceLocation KNUCKLES = Ripperdoc.id("heavy_knuckles");
    private static final ResourceLocation KNUCKLES_SLOW = Ripperdoc.id("heavy_knuckles_speed");
    private static final ResourceLocation BLADE = Ripperdoc.id("mantis_blade");
    private static final ResourceLocation BLADE_SPEED = Ripperdoc.id("mantis_blade_speed");

    /** True if the implant is on and the main hand is an empty cyber hand, free to use it. */
    public static boolean inHand(Player player, Supplier<? extends Item> implant) {
        return player.getMainHandItem().isEmpty() && Implants.mainArmIsCyber(player) && Implants.isActive(player, implant);
    }

    /** The build of the mantis blade out over the main hand, or null if none is. */
    @Nullable
    public static LimbTier mantisBlade(Player player) {
        if (inHand(player, ModItems.IRIDIUM_MANTIS_BLADE)) return LimbTier.IRIDIUM;
        if (inHand(player, ModItems.TITANIUM_MANTIS_BLADE)) return LimbTier.TITANIUM;
        if (inHand(player, ModItems.IRON_MANTIS_BLADE)) return LimbTier.IRON;
        if (inHand(player, ModItems.COPPER_MANTIS_BLADE)) return LimbTier.COPPER;
        return null;
    }

    public static double bladeDamage(LimbTier tier) {
        return switch (tier) {
            case COPPER -> 2.0;
            case IRON -> 3.0;
            case TITANIUM -> 4.0;
            case IRIDIUM -> 5.0;
        };
    }

    public static double bladeSpeed(LimbTier tier) {
        return tier == LimbTier.TITANIUM || tier == LimbTier.IRIDIUM ? 0.8 : 0.6;
    }

    /** Extra percent chance of salvaging an implant from a cyberzombie this killer gets. */
    public static double salvageBonus(@Nullable Entity killer) {
        return killer instanceof Player player && inHand(player, ModItems.RIPPER_CLAW) ? RIPPER_CLAW_SALVAGE : 0.0;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !CyberwareManager.data(player).isInitialized()) return;
        CyberwareManager.setModifier(player, Attributes.ATTACK_DAMAGE, RIPPER_CLAW, RIPPER_CLAW_DAMAGE,
                AttributeModifier.Operation.ADD_VALUE, inHand(player, ModItems.RIPPER_CLAW));

        boolean knuckles = inHand(player, ModItems.HEAVY_KNUCKLES);
        CyberwareManager.setModifier(player, Attributes.ATTACK_DAMAGE, KNUCKLES, KNUCKLES_DAMAGE, AttributeModifier.Operation.ADD_VALUE, knuckles);
        CyberwareManager.setModifier(player, Attributes.ATTACK_SPEED, KNUCKLES_SLOW, KNUCKLES_SPEED, AttributeModifier.Operation.ADD_VALUE, knuckles);

        LimbTier blade = mantisBlade(player);
        CyberwareManager.setModifier(player, Attributes.ATTACK_DAMAGE, BLADE, blade == null ? 0 : bladeDamage(blade),
                AttributeModifier.Operation.ADD_VALUE, blade != null);
        CyberwareManager.setModifier(player, Attributes.ATTACK_SPEED, BLADE_SPEED, blade == null ? 0 : bladeSpeed(blade),
                AttributeModifier.Operation.ADD_VALUE, blade != null);
    }

    // ---- Drill fist ----

    @SubscribeEvent
    public static void onHarvestCheck(PlayerEvent.HarvestCheck event) {
        if (!event.canHarvest() && inHand(event.getEntity(), ModItems.DRILL_FIST)) event.setCanHarvest(true);
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (inHand(event.getEntity(), ModItems.DRILL_FIST)) event.setNewSpeed(Math.max(event.getNewSpeed(), DRILL_SPEED));
    }

    // ---- Firestarter ----

    private static boolean canLight(Player player, InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND && player.isShiftKeyDown() && inHand(player, ModItems.FIRESTARTER);
    }

    /** Lights the block face that was clicked. Returns true if a fire was started. */
    public static boolean lightBlock(ServerPlayer player, BlockPos clicked, net.minecraft.core.Direction face) {
        Level level = player.level();
        BlockPos pos = clicked.relative(face);
        if (!level.isEmptyBlock(pos) || !BaseFireBlock.canBePlacedAt(level, pos, face.getOpposite())) return false;
        if (!CyberwareManager.drawEnergy(player, FIRESTARTER_ENERGY)) return false;
        BlockState fire = BaseFireBlock.getState(level, pos);
        level.setBlock(pos, fire, 11);
        level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 1.0f, 1.2f);
        level.gameEvent(player, GameEvent.BLOCK_PLACE, pos);
        return true;
    }

    /** Sets a creature alight. Returns true if it caught. */
    public static boolean lightEntity(ServerPlayer player, Entity target) {
        if (target.fireImmune() || target.isOnFire()) return false;
        if (!CyberwareManager.drawEnergy(player, FIRESTARTER_ENERGY)) return false;
        target.igniteForTicks(FIRESTARTER_FIRE_TICKS);
        player.level().playSound(null, target.blockPosition(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 1.0f, 1.2f);
        return true;
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !canLight(player, event.getHand())) return;
        if (lightBlock(player, event.getPos(), event.getFace() == null ? net.minecraft.core.Direction.UP : event.getFace())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    @SubscribeEvent
    public static void onRightClickEntity(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !canLight(player, event.getHand())) return;
        if (lightEntity(player, event.getTarget())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    // ---- Heavy knuckles and mantis blades ----

    /** Falling onto a target with heavy knuckles hits like a mace: the longer the fall, the harder. */
    public static float smashDamage(float fallDistance) {
        if (fallDistance <= SMASH_MIN_FALL) return 0f;
        if (fallDistance <= 3f) return fallDistance * 4f;
        if (fallDistance <= 8f) return 12f + (fallDistance - 3f) * 2f;
        return 22f + (fallDistance - 8f);
    }

    private static boolean canSmash(Player player) {
        return !player.onGround() && !player.isFallFlying() && player.fallDistance > SMASH_MIN_FALL
                && player.getDeltaMovement().y < 0 && inHand(player, ModItems.HEAVY_KNUCKLES);
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel level) || !(event.getSource().getEntity() instanceof Player attacker)
                || event.getSource().getDirectEntity() != attacker) return;

        if (canSmash(attacker)) {
            float fall = (float) attacker.fallDistance;
            event.setAmount(event.getAmount() + smashDamage(fall));
            smashEffects(level, attacker, target, fall);
            attacker.resetFallDistance();
        }

        LimbTier blade = mantisBlade(attacker);
        // Titanium and iridium blades finish off what's already hurt.
        if ((blade == LimbTier.TITANIUM || blade == LimbTier.IRIDIUM) && target.getHealth() <= target.getMaxHealth() / 2f) {
            event.setAmount(event.getAmount() + TITANIUM_BLADE_EXECUTE);
        }
        if (blade == LimbTier.IRON && target instanceof Player defender && defender.isBlocking()) {
            //? if >=26.3 {
            /*defender.getCooldowns().addCooldown(defender.getUseItem(), IRON_BLADE_SHIELD_TICKS);
            *///?} else {
            defender.getCooldowns().addCooldown(defender.getUseItem().getItem(), IRON_BLADE_SHIELD_TICKS);
            //?}
            defender.stopUsingItem();
            level.broadcastEntityEvent(defender, (byte) 30);
        }
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer target && event.getSource().getEntity() instanceof Player attacker
                && event.getSource().getDirectEntity() == attacker && mantisBlade(attacker) == LimbTier.COPPER) {
            int stored = CyberwareManager.data(target).storedEnergy();
            CyberwareManager.drawEnergy(target, Math.min(stored, COPPER_BLADE_DRAIN));
        }
    }

    private static void smashEffects(ServerLevel level, Player attacker, LivingEntity target, float fall) {
        level.playSound(null, target.blockPosition(), fall > 5f ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_GROUND,
                SoundSource.PLAYERS, 1.0f, 1.0f);
        BlockState ground = level.getBlockState(target.blockPosition().below());
        if (!ground.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), target.getX(), target.getY(), target.getZ(),
                    (int) Math.min(60, 10 + fall * 4), 0.6, 0.1, 0.6, 0.15);
        }
        double strength = Math.min(fall / 10.0, 1.5) * 0.7;
        for (LivingEntity nearby : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(3.5),
                e -> e != attacker && e != target && e.isAlive() && !e.isSpectator())) {
            Vec3 push = nearby.position().subtract(target.position()).multiply(1, 0, 1);
            if (push.lengthSqr() < 1.0e-4) continue;
            push = push.normalize().scale(strength);
            nearby.push(push.x, 0.35 * strength / 0.7, push.z);
            nearby.hurtMarked = true;
        }
    }
}
