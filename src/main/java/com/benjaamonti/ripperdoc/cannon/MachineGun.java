package com.benjaamonti.ripperdoc.cannon;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cannon.ArmCannon.Shot;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.implant.Cooldowns;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModDataComponents;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The arm machine gun: fires arrows, or mini missiles, from the same kind of magazine as the arm cannon
 * for as long as right-click is held, moving on to the next loaded slot when one runs dry. Rounds come out every
 * tick. Neither arrows nor mini missiles give the target the usual short invulnerability after a hit, so the
 * whole burst lands.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class MachineGun {
    /** Marks arrows that came out of a machine gun. */
    public static final String ROUND_TAG = Ripperdoc.MOD_ID + ":machine_gun_round";
    private static final float ARROW_SPEED = 3.0f;
    private static final float ARROW_SPREAD = 2.0f;
    private static final float MISSILE_SPEED = 2.5f;
    private static final float MISSILE_SPREAD = 1.5f;

    private MachineGun() {}

    public static ItemStack installed(net.minecraft.world.entity.player.Player player) {
        return ArmWeapon.MACHINE_GUN.installed(player);
    }

    /** Fires one round from the selected slot. */
    public static Shot fire(ServerPlayer player) {
        ItemStack gun = installed(player);
        if (gun.isEmpty() || !ArmWeapon.MACHINE_GUN.isActive(player)) return Shot.NOT_INSTALLED;

        NonNullList<ItemStack> items = ArmWeapon.magazine(gun);
        int slot = loadedSlot(items, ArmWeapon.selected(gun));
        if (slot < 0) {
            player.displayClientMessage(Component.translatable("ripperdoc.arm_cannon.empty"), true);
            return Shot.EMPTY;
        }
        if (slot != ArmWeapon.selected(gun)) select(player, gun, slot, items.get(slot));
        ItemStack ammo = items.get(slot);

        long now = player.level().getGameTime();
        if (!Cooldowns.isReady(gun, ArmWeapon.SHOT, now)) return Shot.COOLING_DOWN;

        boolean free = player.getAbilities().instabuild;
        int energy = RipperdocConfig.MACHINE_GUN_ENERGY.get();
        if (!free && CyberwareManager.data(player).storedEnergy() < energy) {
            player.displayClientMessage(Component.translatable("ripperdoc.arm_machine_gun.no_energy"), true);
            return Shot.NO_ENERGY;
        }
        if (!launch(player, ammo.copyWithCount(1))) return Shot.EMPTY;
        if (!free) CyberwareManager.drawEnergy(player, energy);

        Cooldowns.start(gun, ArmWeapon.SHOT, now, interval(ammo));
        if (!free) ammo.shrink(1);
        ArmWeapon.storeMagazine(gun, items);
        // A slot that just ran dry hands over to the next loaded one, so the burst keeps going.
        if (ammo.isEmpty()) {
            int next = loadedSlot(items, slot);
            if (next >= 0) select(player, gun, next, items.get(next));
        }
        player.syncData(ModAttachments.CYBERWARE);
        return Shot.FIRED;
    }

    /** The selected slot if it holds rounds, otherwise the next one that does, or -1 when the magazine is empty. */
    static int loadedSlot(NonNullList<ItemStack> items, int selected) {
        for (int step = 0; step < ArmWeapon.SLOTS; step++) {
            int slot = (selected + step) % ArmWeapon.SLOTS;
            if (ArmWeapon.MACHINE_GUN.isAmmo(items.get(slot))) return slot;
        }
        return -1;
    }

    private static void select(ServerPlayer player, ItemStack gun, int slot, ItemStack ammo) {
        gun.set(ModDataComponents.ARM_CANNON_SELECTED.get(), slot);
        player.displayClientMessage(Component.translatable("ripperdoc.arm_cannon.selected", gun.getHoverName(),
                ammo.getHoverName(), ammo.getCount()), true);
    }

    /** Ticks until the next round. */
    public static int interval(ItemStack ammo) {
        return (ammo.is(ModItems.MINI_MISSILE.get())
                ? RipperdocConfig.MACHINE_GUN_MISSILE_INTERVAL : RipperdocConfig.MACHINE_GUN_ARROW_INTERVAL).get();
    }

    private static boolean launch(ServerPlayer player, ItemStack ammo) {
        ServerLevel level = player.serverLevel();
        if (ammo.is(ModItems.MINI_MISSILE.get())) {
            Missile missile = new Missile(level, player, ammo);
            missile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, MISSILE_SPEED, MISSILE_SPREAD);
            level.addFreshEntity(missile);
            level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.FIREWORK_ROCKET_LAUNCH,
                    SoundSource.PLAYERS, 0.7f, 1.5f + level.getRandom().nextFloat() * 0.2f);
            return true;
        }
        if (!(ammo.getItem() instanceof ArrowItem arrowItem)) return false;
        AbstractArrow arrow = arrowItem.createArrow(level, ammo, player, null);
        arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, ARROW_SPEED, ARROW_SPREAD);
        arrow.setBaseDamage(RipperdocConfig.MACHINE_GUN_ARROW_DAMAGE.get() / ARROW_SPEED);
        arrow.pickup = player.getAbilities().instabuild ? AbstractArrow.Pickup.CREATIVE_ONLY : AbstractArrow.Pickup.ALLOWED;
        arrow.getPersistentData().putBoolean(ROUND_TAG, true);
        level.addFreshEntity(arrow);
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.DISPENSER_LAUNCH,
                SoundSource.PLAYERS, 0.5f, 1.7f + level.getRandom().nextFloat() * 0.2f);
        return true;
    }

    public static boolean isRound(Entity entity) {
        return entity instanceof AbstractArrow && entity.getPersistentData().getBoolean(ROUND_TAG);
    }

    /** A machine gun arrow or mini missile leaves no invulnerable time behind, or most of a burst would bounce off. */
    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        Entity direct = event.getSource().getDirectEntity();
        if (isRound(direct) || direct instanceof Missile missile && missile.isMini()) {
            event.getContainer().setPostAttackInvulnerabilityTicks(0);
        }
    }
}
