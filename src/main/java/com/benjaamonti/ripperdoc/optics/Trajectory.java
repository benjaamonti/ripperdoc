package com.benjaamonti.ripperdoc.optics;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The trajectory calculator's physics: where a shot or throw from the player's hand will go. */
public final class Trajectory {
    private static final int MAX_STEPS = 200;

    private Trajectory() {}

    /** How a projectile flies: launch speed, pitch offset, gravity and air drag per tick. */
    public record Ballistics(float speed, float pitchOffset, double gravity, double drag) {}

    /** A path through the air, and what it ends on. */
    public record Path(List<Vec3> points, @Nullable Vec3 end, @Nullable Entity hitEntity) {}

    /** What the item in hand would fire right now, or null if it isn't ready. */
    @Nullable
    public static Ballistics ballistics(Player player, ItemStack stack) {
        if (stack.getItem() instanceof BowItem) {
            if (!player.isUsingItem() || player.getUseItem() != stack) return null;
            float power = BowItem.getPowerForTime(stack.getUseDuration(player) - player.getUseItemRemainingTicks());
            return power < 0.1f ? null : new Ballistics(power * 3.0f, 0f, 0.05, 0.99);
        }
        if (stack.getItem() instanceof CrossbowItem) {
            ChargedProjectiles charged = stack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
            if (charged.isEmpty() || charged.contains(Items.FIREWORK_ROCKET)) return null;
            return new Ballistics(3.15f, 0f, 0.05, 0.99);
        }
        if (stack.getItem() instanceof TridentItem) {
            if (!player.isUsingItem() || player.getUseItem() != stack) return null;
            return new Ballistics(2.5f, 0f, 0.05, 0.99);
        }
        if (stack.is(Items.SNOWBALL) || stack.is(Items.EGG) || stack.is(Items.ENDER_PEARL)) {
            return new Ballistics(1.5f, 0f, 0.03, 0.99);
        }
        if (stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION)) {
            return new Ballistics(0.5f, -20f, 0.05, 0.99);
        }
        if (stack.is(Items.EXPERIENCE_BOTTLE)) {
            return new Ballistics(0.7f, -20f, 0.07, 0.99);
        }
        return null;
    }

    /** Flies a projectile from the player's eyes, tick by tick, until it hits something. */
    public static Path simulate(Player player, Ballistics ballistics, float partialTick) {
        Level level = player.level();
        float pitch = player.getViewXRot(partialTick) + ballistics.pitchOffset();
        float yaw = player.getViewYRot(partialTick);
        Vec3 velocity = new Vec3(
                -Mth.sin(yaw * Mth.DEG_TO_RAD) * Mth.cos(pitch * Mth.DEG_TO_RAD),
                -Mth.sin(pitch * Mth.DEG_TO_RAD),
                Mth.cos(yaw * Mth.DEG_TO_RAD) * Mth.cos(pitch * Mth.DEG_TO_RAD)).normalize().scale(ballistics.speed());
        Vec3 motion = player.getKnownMovement();
        velocity = velocity.add(motion.x, player.onGround() ? 0.0 : motion.y, motion.z);
        Vec3 pos = player.getEyePosition(partialTick).subtract(0, 0.1, 0);

        List<Vec3> points = new ArrayList<>();
        points.add(pos);
        for (int step = 0; step < MAX_STEPS; step++) {
            Vec3 next = pos.add(velocity);
            HitResult block = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            Vec3 reach = block.getType() == HitResult.Type.MISS ? next : block.getLocation();
            AABB sweep = new AABB(pos, reach).inflate(0.3);
            EntityHitResult entity = step == 0 ? null : ProjectileUtil.getEntityHitResult(level, player, pos, reach, sweep,
                    e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && e != player, 0.3f);
            if (entity != null) {
                points.add(entity.getLocation());
                return new Path(points, entity.getLocation(), entity.getEntity());
            }
            if (block.getType() != HitResult.Type.MISS) {
                points.add(reach);
                return new Path(points, reach, null);
            }
            points.add(next);
            pos = next;
            velocity = velocity.scale(ballistics.drag()).subtract(0, ballistics.gravity(), 0);
            if (pos.y < level.getMinBuildHeight() - 16) break;
        }
        return new Path(points, null, null);
    }

}
