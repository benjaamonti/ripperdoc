package com.benjaamonti.ripperdoc.cannon;

import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.implant.Cooldowns;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModDataComponents;
import com.benjaamonti.ripperdoc.registry.ModItems;
import com.benjaamonti.ripperdoc.registry.ModTags;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.windcharge.WindCharge;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * The arm cannon: a magazine of five slots kept on the installed implant, one of them selected, fired
 * with an empty hand. Ammo kinds, speeds and cooldowns follow Cybernetics' arm cannon by Perigrine3 (MIT).
 */
public final class ArmCannon {
    public static final int SLOTS = 5;

    /** What a shot comes to. */
    public enum Shot { FIRED, NOT_INSTALLED, EMPTY, NO_ENERGY, COOLING_DOWN }

    private static final int NUGGET_COOLDOWN = 10;
    private static final int ARROW_COOLDOWN = 40;
    private static final int CHARGE_COOLDOWN = 60;
    private static final int ROCKET_COOLDOWN = 100;
    private static final int TNT_COOLDOWN = 100;

    private ArmCannon() {}

    public static boolean isAmmo(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModTags.ARM_CANNON_AMMO);
    }

    /** The installed cannon, or empty. */
    public static ItemStack installed(Player player) {
        CyberwareData data = CyberwareManager.data(player);
        return data.isInitialized() ? data.findInstalled(ModItems.ARM_CANNON.get()) : ItemStack.EMPTY;
    }

    public static NonNullList<ItemStack> magazine(ItemStack cannon) {
        NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        cannon.getOrDefault(ModDataComponents.ARM_CANNON_MAGAZINE.get(), ItemContainerContents.EMPTY).copyInto(items);
        return items;
    }

    public static void setMagazine(ItemStack cannon, List<ItemStack> items) {
        List<ItemStack> kept = new ArrayList<>(SLOTS);
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = i < items.size() ? items.get(i) : ItemStack.EMPTY;
            kept.add(isAmmo(stack) ? stack.copy() : ItemStack.EMPTY);
        }
        if (kept.stream().allMatch(ItemStack::isEmpty)) cannon.remove(ModDataComponents.ARM_CANNON_MAGAZINE.get());
        else cannon.set(ModDataComponents.ARM_CANNON_MAGAZINE.get(), ItemContainerContents.fromItems(kept));
    }

    public static int selected(ItemStack cannon) {
        int slot = cannon.getOrDefault(ModDataComponents.ARM_CANNON_SELECTED.get(), 0);
        return slot >= 0 && slot < SLOTS ? slot : 0;
    }

    /** The ammo the cannon would fire next, or empty. */
    public static ItemStack selectedAmmo(ItemStack cannon) {
        return cannon.isEmpty() ? ItemStack.EMPTY : magazine(cannon).get(selected(cannon));
    }

    /** Moves the selection to the next loaded slot and says what it is. */
    public static void cycle(ServerPlayer player) {
        ItemStack cannon = installed(player);
        if (cannon.isEmpty()) return;
        NonNullList<ItemStack> items = magazine(cannon);
        int start = selected(cannon);
        int next = start;
        for (int step = 1; step <= SLOTS; step++) {
            int slot = (start + step) % SLOTS;
            if (!items.get(slot).isEmpty()) {
                next = slot;
                break;
            }
        }
        cannon.set(ModDataComponents.ARM_CANNON_SELECTED.get(), next);
        player.syncData(ModAttachments.CYBERWARE);
        ItemStack ammo = items.get(next);
        player.displayClientMessage(ammo.isEmpty()
                ? Component.translatable("ripperdoc.arm_cannon.empty")
                : Component.translatable("ripperdoc.arm_cannon.selected", ammo.getHoverName(), ammo.getCount()), true);
    }

    public static void openMagazine(ServerPlayer player) {
        if (installed(player).isEmpty()) return;
        player.openMenu(new net.minecraft.world.SimpleMenuProvider(
                (id, inventory, p) -> new ArmCannonMenu(id, inventory, (ServerPlayer) p),
                Component.translatable("item.ripperdoc.arm_cannon")));
    }

    /** Fires the selected ammo. */
    public static Shot fire(ServerPlayer player) {
        ItemStack cannon = installed(player);
        if (cannon.isEmpty() || !Implants.isActive(player, ModItems.ARM_CANNON)) return Shot.NOT_INSTALLED;

        NonNullList<ItemStack> items = magazine(cannon);
        int slot = selected(cannon);
        ItemStack ammo = items.get(slot);
        if (ammo.isEmpty()) {
            player.displayClientMessage(Component.translatable("ripperdoc.arm_cannon.empty"), true);
            return Shot.EMPTY;
        }

        String kind = kind(ammo);
        long now = player.level().getGameTime();
        if (!Cooldowns.isReady(cannon, kind, now)) return Shot.COOLING_DOWN;

        boolean free = player.getAbilities().instabuild;
        int energy = RipperdocConfig.ARM_CANNON_ENERGY.get();
        if (!free && CyberwareManager.data(player).storedEnergy() < energy) {
            player.displayClientMessage(Component.translatable("ripperdoc.arm_cannon.no_energy"), true);
            return Shot.NO_ENERGY;
        }
        if (!launch(player, ammo.copyWithCount(1))) return Shot.EMPTY;
        if (!free) CyberwareManager.drawEnergy(player, energy);

        Cooldowns.start(cannon, kind, now, cooldown(ammo));
        if (!free) ammo.shrink(1);
        setMagazine(cannon, items);
        player.syncData(ModAttachments.CYBERWARE);
        return Shot.FIRED;
    }

    private static String kind(ItemStack ammo) {
        if (ammo.is(Tags.Items.NUGGETS)) return "nugget";
        if (ammo.getItem() instanceof ArrowItem) return "arrow";
        if (ammo.is(Items.FIRE_CHARGE) || ammo.is(Items.WIND_CHARGE)) return "charge";
        if (ammo.getItem() instanceof FireworkRocketItem) return "rocket";
        if (ammo.is(Items.TNT)) return "tnt";
        return "other";
    }

    private static int cooldown(ItemStack ammo) {
        return switch (kind(ammo)) {
            case "nugget" -> NUGGET_COOLDOWN;
            case "arrow" -> ARROW_COOLDOWN;
            case "charge" -> CHARGE_COOLDOWN;
            case "rocket" -> ROCKET_COOLDOWN;
            case "tnt" -> TNT_COOLDOWN;
            default -> NUGGET_COOLDOWN;
        };
    }

    private static boolean launch(ServerPlayer player, ItemStack ammo) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 start = player.getEyePosition().add(look);

        if (ammo.is(Tags.Items.NUGGETS)) {
            nuggetRound(player, level, look);
        } else if (ammo.is(Items.TNT)) {
            PrimedTnt tnt = new PrimedTnt(level, start.x, start.y, start.z, player);
            tnt.setFuse(60);
            tnt.setDeltaMovement(look.scale(1.8));
            level.addFreshEntity(tnt);
        } else if (ammo.is(Items.FIRE_CHARGE)) {
            SmallFireball fireball = new SmallFireball(level, player, look.scale(4.0));
            fireball.setPos(start.x, start.y, start.z);
            level.addFreshEntity(fireball);
        } else if (ammo.is(Items.WIND_CHARGE)) {
            WindCharge charge = new WindCharge(player, level, start.x, start.y, start.z);
            charge.shoot(look.x, look.y, look.z, 1.5f, 0.0f);
            level.addFreshEntity(charge);
        } else if (ammo.getItem() instanceof FireworkRocketItem) {
            FireworkRocketEntity rocket = new FireworkRocketEntity(level, ammo, player, start.x, start.y, start.z, true);
            rocket.shoot(look.x, look.y, look.z, 2.2f, 0.0f);
            level.addFreshEntity(rocket);
        } else if (ammo.getItem() instanceof ProjectileItem item) {
            Projectile projectile = item.asProjectile(level, start, ammo, Direction.getNearest(look.x, look.y, look.z));
            if (projectile == null) return false;
            projectile.setOwner(player);
            if (projectile instanceof AbstractArrow arrow && player.getAbilities().instabuild) {
                arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            }
            item.shoot(projectile, look.x, look.y, look.z, 4.0f, 0.0f);
            level.addFreshEntity(projectile);
        } else {
            return false;
        }
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.FIREWORK_ROCKET_BLAST,
                SoundSource.PLAYERS, 0.8f, 1.6f);
        return true;
    }

    /** A nugget round hits the first thing along the line right away and leaves a trail of sparks. */
    private static void nuggetRound(ServerPlayer player, ServerLevel level, Vec3 look) {
        double range = RipperdocConfig.ARM_CANNON_RANGE.get();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(look.scale(range));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 stop = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, player, eye, stop,
                player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0),
                entity -> entity.isPickable() && !entity.isSpectator() && entity != player);
        if (hit != null) {
            Entity target = hit.getEntity();
            target.hurt(player.damageSources().playerAttack(player), RipperdocConfig.ARM_CANNON_NUGGET_DAMAGE.get().floatValue());
            stop = hit.getLocation();
        }
        double length = stop.distanceTo(eye);
        for (double d = 1.0; d < length; d += 0.75) {
            Vec3 at = eye.add(look.scale(d)).add(0, -0.15, 0);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
        level.sendParticles(ParticleTypes.CRIT, stop.x, stop.y, stop.z, 6, 0.1, 0.1, 0.1, 0.2);
    }
}
