package com.benjaamonti.ripperdoc.grapple;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The monowire grapple: fire the line from the wrist, swing on it, reel in or out, and jump to let go.
 *
 * <p>When the tip catches, the line first pulls the player toward it, then holds them there to swing.
 * Jumping during the pull lets go and keeps the speed, to fling yourself; reeling out stops the pull.
 *
 * <p>The rope physics (a stiff line that only pulls, a small boost to the swing, reeling in and the
 * jump off) are adapted from Yori3o's Grappling Hooks by yori3o (MIT). Here they run from the player
 * tick instead of a mixin, and the line is powered by the implant's energy instead of an item.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class Grapple {
    private Grapple() {}

    /** How fast the line reels in, in blocks per tick. */
    public static final double CLIMB_SPEED = 0.115;
    /** Reeling out is a bit faster than reeling in. */
    public static final double DESCEND_SPEED = CLIMB_SPEED * 1.5;
    /** Shortest the line gets when reeling in. */
    public static final double MIN_LENGTH = 0.4;
    /** How much faster the pull gets each tick until it reaches full speed, in blocks per tick. */
    public static final double PULL_ACCELERATION = 0.12;
    /** The pull stops this close to the tip, measured from the eyes, and the line holds from there. */
    public static final double PULL_STOP_DISTANCE = 1.6;
    /** The pull gives up after this many ticks without getting closer, e.g. against a wall. */
    public static final int PULL_STUCK_TICKS = 8;

    /** Per-player grapple state, on both sides. Never saved. */
    public static final class State {
        @Nullable
        public MonowireHook hook;
        public boolean climbingUp;
        /** Client only: whether jumping off right now gives a boost (not while hanging below the anchor). */
        public boolean jumpAllowed;
    }

    public static State state(Player player) {
        return player.getData(ModAttachments.GRAPPLE);
    }

    /** The anchored line, if the player is hanging from one. */
    @Nullable
    public static MonowireHook anchored(Player player) {
        MonowireHook hook = state(player).hook;
        return hook != null && !hook.isRemoved() && hook.isAnchored() ? hook : null;
    }

    /** True while the player has a working monowire. */
    public static boolean canHold(Player player) {
        return Implants.isActive(player, ModItems.MONOWIRE);
    }

    /** The arm the line comes out of: the main arm if it's a cyberarm, otherwise the other one. */
    public static HumanoidArm arm(Player player) {
        return Implants.mainArmIsCyber(player) ? player.getMainArm() : player.getMainArm().getOpposite();
    }

    // ---- Server actions ----

    /** Fires the line, or pulls it back if it's already out. */
    public static void fireOrRetract(ServerPlayer player) {
        if (state(player).hook != null && !state(player).hook.isRemoved()) {
            retract(player);
            return;
        }
        if (!canHold(player) || player.isSpectator()) return;
        if (!player.getAbilities().instabuild && !CyberwareManager.drawEnergy(player, RipperdocConfig.MONOWIRE_ENERGY.get())) {
            player.displayClientMessage(Component.translatable("ripperdoc.monowire.no_energy"), true);
            return;
        }
        MonowireHook hook = new MonowireHook(player.level(), player, RipperdocConfig.MONOWIRE_RANGE.get(),
                RipperdocConfig.MONOWIRE_DAMAGE.get().floatValue(), RipperdocConfig.MONOWIRE_PULL_SPEED.get().floatValue());
        player.level().addFreshEntity(hook);
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(),
                SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.6f, 1.7f);
        player.gameEvent(GameEvent.ITEM_INTERACT_START);
    }

    /** Pulls the line back in. */
    public static void retract(Player player) {
        MonowireHook hook = state(player).hook;
        state(player).hook = null;
        if (hook == null || player.level().isClientSide()) return;
        hook.discard();
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(),
                SoundEvents.CROSSBOW_LOADING_END.value(), SoundSource.PLAYERS, 0.7f, 1.6f);
        player.gameEvent(GameEvent.ITEM_INTERACT_FINISH);
    }

    /** Lets go of an anchored line (the client adds the jump boost). */
    public static void release(ServerPlayer player) {
        if (anchored(player) == null) return;
        retract(player);
        player.resetFallDistance();
        player.causeFoodExhaustion(0.35f);
    }

    /** Reels the line in or out by one step. */
    public static void climb(ServerPlayer player, boolean up, boolean playSound) {
        MonowireHook hook = anchored(player);
        if (hook == null) return;
        if (up) {
            if (hook.length() <= MIN_LENGTH) return;
            hook.setLength((float) Math.max(MIN_LENGTH, hook.length() - CLIMB_SPEED));
            player.causeFoodExhaustion(0.015f);
        } else {
            hook.stopPulling();
            if (hook.length() >= hook.range() - 2) return;
            hook.setLength((float) (hook.length() + DESCEND_SPEED));
        }
        if (playSound) {
            player.level().playSound(null, player, SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 0.25f, 1.6f);
        }
    }

    // ---- Physics, both sides ----

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        MonowireHook hook = anchored(player);
        if (hook == null) return;
        swing(player, hook, state(player));
    }

    /**
     * Pulls the player back toward the anchor when the line is stretched and keeps the swing going.
     * Runs before the player moves, like the original's hook on {@code travel}.
     */
    public static void swing(Player player, MonowireHook hook, State state) {
        Vec3 toHook = hook.position().subtract(player.getEyePosition());
        Vec3 unit = toHook.normalize();
        double maxLength = hook.length();
        double distance = toHook.length();

        Vec3 velocity = player.getDeltaMovement();
        double radial = velocity.dot(unit);
        Vec3 tangential = velocity.subtract(unit.scale(radial));

        if (hook.isPulling() && distance > PULL_STOP_DISTANCE) {
            pull(player, hook, unit, radial, tangential);
            if (player.level().isClientSide()) state.jumpAllowed = unit.y > -0.15;
            return;
        }
        double swingBoost = 1.01;

        if (distance > maxLength) {
            double stretch = distance - maxLength;
            swingBoost = 1.047;
            if (state.climbingUp && maxLength > MIN_LENGTH) {
                swingBoost = 1.017;
                radial = CLIMB_SPEED;
            }
            radial = Math.max(radial, stretch * 0.055);
        }

        if (!player.onGround() && !player.isFallFlying()) {
            tangential = tangential.scale(swingBoost);
            radial *= 0.99;
        }
        player.setDeltaMovement(tangential.add(unit.scale(radial)));

        if (player.level().isClientSide()) {
            state.jumpAllowed = unit.y > -0.15;
        } else if (!player.onGround() && distance + 0.6 > maxLength && unit.y > -0.15) {
            player.resetFallDistance();
        }
    }

    /**
     * Drags the player straight at the tip, speeding up to the pull speed. Sideways drift fades,
     * and gravity is cancelled so the line stays straight.
     */
    private static void pull(Player player, MonowireHook hook, Vec3 unit, double radial, Vec3 tangential) {
        double speed = Math.min(hook.pullSpeed(), Math.max(radial, 0.0) + PULL_ACCELERATION);
        Vec3 sideways = tangential.scale(0.8);
        player.setDeltaMovement(unit.scale(speed).add(sideways).add(0.0, player.getGravity(), 0.0));
        player.resetFallDistance();
    }

    /** The push a player gets when they jump off the line, looking where they want to go. */
    public static Vec3 jumpImpulse(Vec3 look, Vec3 velocity) {
        double forward = 0.47;
        double upward = 0.41;
        double targetX = look.x * forward;
        double targetZ = look.z * forward;
        return new Vec3(
                towards((velocity.x + targetX) / 2, targetX),
                Math.max(velocity.y, upward),
                towards((velocity.z + targetZ) / 2, targetZ));
    }

    /** Keeps speed already going the right way, and mostly cancels speed going the wrong way. */
    private static double towards(double current, double target) {
        if (current >= 0) return target >= 0 ? Math.max(current, target) : target * 0.3;
        return target >= 0 ? target * 0.3 : Math.min(current, target);
    }
}
