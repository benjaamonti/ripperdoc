package com.benjaamonti.ripperdoc.implant;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.registry.ModDamageTypes;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Skin and muscle upgrades adapted from Cybernetics: arterial turbine, synthetic chromatophores,
 * interchangeable faceplate, isothermal plating, synthetic setules, metal plating, EMP threading,
 * reinforced tendons and ballistic gel. Subdermal armor is only an attribute.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class SkinUpgrades {
    private SkinUpgrades() {}

    // ---- Arterial turbine ----

    public static final int TURBINE_STILL = 2;
    public static final int TURBINE_WALK = 4;
    public static final int TURBINE_EXERTION = 7;
    public static final int TURBINE_STRAIN = 10;

    /** Energy a second: more while moving, more again sprinting or swimming, most when hurt or falling. */
    public static int turbine(Player player, ItemStack stack) {
        boolean falling = !player.onGround() && !player.isInWater() && !player.isFallFlying() && !player.getAbilities().flying
                && player.getDeltaMovement().y < 0 && player.fallDistance >= 8;
        if (player.hurtTime > 0 || falling) return TURBINE_STRAIN;
        if (player.isSprinting() || player.isSwimming()) return TURBINE_EXERTION;
        if (player.getDeltaMovement().horizontalDistanceSqr() > 1.0e-4) return TURBINE_WALK;
        return TURBINE_STILL;
    }

    // ---- Synthetic chromatophores ----

    /** Long enough to last until the next second's refresh, short enough to fade soon after. */
    public static final int CAMO_TICKS = 50;

    public static void chromatophores(ServerPlayer player, ItemStack stack, boolean active) {
        if (!active) return;
        MobEffectInstance current = player.getEffect(MobEffects.INVISIBILITY);
        // Leave a longer potion alone.
        if (current != null && current.getDuration() > CAMO_TICKS) return;
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, CAMO_TICKS, 0, true, false, true));
    }

    // ---- Interchangeable faceplate ----

    /** The name the faceplate shows, or null when there's no working faceplate. */
    @Nullable
    public static Component faceName(Player player) {
        if (!Implants.isActive(player, ModItems.INTERCHANGEABLE_FACEPLATE)) return null;
        CyberwareData data = CyberwareManager.data(player);
        ItemStack plate = data.isInitialized() ? data.findInstalled(ModItems.INTERCHANGEABLE_FACEPLATE.get()) : ItemStack.EMPTY;
        Component name = plate.get(DataComponents.CUSTOM_NAME);
        return name != null ? name : Component.translatable("ripperdoc.faceplate.unknown");
    }

    @SubscribeEvent
    public static void onNameFormat(PlayerEvent.NameFormat event) {
        Component face = faceName(event.getEntity());
        if (face != null) event.setDisplayname(face);
    }

    @SubscribeEvent
    public static void onTabListName(PlayerEvent.TabListNameFormat event) {
        Component face = faceName(event.getEntity());
        if (face != null) event.setDisplayName(face);
    }

    private static final String FACE_TAG = Ripperdoc.MOD_ID + "_face";

    /** Refreshes the shown name when the faceplate goes on, off or gets a new name. */
    public static void faceplate(ServerPlayer player, ItemStack stack, boolean active) {
        Component face = faceName(player);
        String now = face == null ? "" : face.getString();
        if (!now.equals(player.getPersistentData().getString(FACE_TAG))) {
            player.getPersistentData().putString(FACE_TAG, now);
            player.refreshDisplayName();
            player.refreshTabListName();
        }
    }

    /** Taking the faceplate out stops its ticker, so the name is checked here too. */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 7) return;
        if (!player.getPersistentData().getString(FACE_TAG).isEmpty() && faceName(player) == null) {
            faceplate(player, ItemStack.EMPTY, false);
        }
        setulesServer(player);
    }

    // ---- Isothermal plating ----

    public static void isothermal(ServerPlayer player, ItemStack stack, boolean active) {
        if (active && player.isOnFire()) player.clearFire();
    }

    // ---- Synthetic setules ----

    public static final double CLIMB_SPEED = 0.2;
    public static final double SLIDE_SPEED = -0.12;

    /** Pressed against a wall, or right beside one. */
    public static boolean canClimb(Player player) {
        if (player.getAbilities().flying || player.isPassenger() || !Implants.isActive(player, ModItems.SYNTHETIC_SETULES)) return false;
        return player.horizontalCollision || touchingWall(player);
    }

    public static boolean touchingWall(Player player) {
        return !player.level().noCollision(player, player.getBoundingBox().inflate(0.05, -0.01, 0.05));
    }

    /**
     * Wall climbing, like a spider: up while pushing into the wall, held in place while sneaking,
     * and a slow slide down otherwise. Movement belongs to the client, so the client calls this.
     */
    public static void climb(Player player, boolean pushing) {
        if (!canClimb(player)) return;
        Vec3 motion = player.getDeltaMovement();
        double y;
        if (pushing && player.horizontalCollision) y = CLIMB_SPEED;
        else if (player.onGround()) return;
        else y = player.isShiftKeyDown() ? 0 : Math.max(motion.y, SLIDE_SPEED);
        player.setDeltaMovement(motion.x, y, motion.z);
        player.resetFallDistance();
    }

    private static void setulesServer(ServerPlayer player) {
        if (canClimb(player)) player.resetFallDistance();
    }

    // ---- Metal plating ----

    public static void metalSparks(ServerPlayer player, ItemStack stack, boolean active) {
        if (player.isInvisible() || player.getRandom().nextInt(3) != 0) return;
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                player.getX() + (player.getRandom().nextDouble() - 0.5) * 1.2,
                player.getY() + 0.9 + (player.getRandom().nextDouble() - 0.5) * 0.9,
                player.getZ() + (player.getRandom().nextDouble() - 0.5) * 1.2, 1, 0.01, 0.01, 0.01, 0.02);
    }

    // ---- Damage ----

    public static final float EMP_FACTOR = 0.5f;
    public static final float TENDON_FACTOR = 0.9f;
    public static final float GEL_EXPLOSION_FACTOR = 2 / 3f;

    /** What a hit comes to after the plating, threading, tendons and gel, or zero when it's shrugged off. */
    public static float reduce(Player player, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_FIRE) && Implants.isActive(player, ModItems.ISOTHERMAL_PLATING)) return 0;
        if ((source.is(DamageTypeTags.IS_LIGHTNING) || source.is(ModDamageTypes.SHORT_CIRCUIT))
                && Implants.isActive(player, ModItems.EMP_THREADING)) amount *= EMP_FACTOR;
        if (source.is(DamageTypeTags.IS_EXPLOSION) && Implants.isActive(player, ModItems.BALLISTIC_GEL)) amount *= GEL_EXPLOSION_FACTOR;
        if (!isPlayerCrit(source) && Implants.isActive(player, ModItems.REINFORCED_TENDONS)) amount *= TENDON_FACTOR;
        return amount;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) return;
        float amount = reduce(player, event.getSource(), event.getAmount());
        if (amount <= 0) event.setCanceled(true);
        else event.setAmount(amount);
    }

    /** A jumping, falling swing at full charge, the way vanilla decides a critical hit. */
    public static boolean isPlayerCrit(DamageSource source) {
        Entity attacker = source.getEntity();
        if (!(attacker instanceof Player player) || source.getDirectEntity() != player) return false;
        return player.getAttackStrengthScale(0.5f) > 0.9f && player.fallDistance > 0 && !player.onGround()
                && !player.onClimbable() && !player.isInWater() && !player.hasEffect(MobEffects.BLINDNESS) && !player.isPassenger();
    }
}
