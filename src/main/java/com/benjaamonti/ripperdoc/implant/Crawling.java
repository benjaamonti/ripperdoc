package com.benjaamonti.ripperdoc.implant;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The flexible titanium skeleton folds up so you can crawl into a gap one block high: sneak against
 * one and you drop to a crawl, and you stand back up once there's room. Runs on both sides, since the
 * client moves the player.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class Crawling {
    private Crawling() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.isSpectator()) return;
        boolean crawling = player.getForcedPose() == Pose.SWIMMING;
        boolean skeleton = Implants.isInstalled(player, ModItems.FLEXIBLE_TITANIUM_SKELETON)
                || Implants.isInstalled(player, ModItems.FLEXIBLE_IRIDIUM_SKELETON);

        if (crawling) {
            // Keep crawling while there's no room to crouch, or while still squeezing into a gap.
            boolean stay = skeleton && (!fits(player, Pose.CROUCHING) || (player.isShiftKeyDown() && gapAhead(player)));
            if (!stay) player.setForcedPose(null);
        } else if (skeleton && player.isShiftKeyDown() && player.onGround() && !player.isPassenger()
                && !player.isFallFlying() && !player.isInWater() && gapAhead(player)) {
            player.setForcedPose(Pose.SWIMMING);
        }
    }

    /** True if the player's box in that pose fits where they stand. */
    public static boolean fits(Player player, Pose pose) {
        AABB box = player.getDimensions(pose).makeBoundingBox(player.position()).deflate(1.0E-7);
        return player.level().noCollision(player, box);
    }

    /** A gap one block high right in front of the player: open at the feet, blocked at the head. */
    public static boolean gapAhead(Player player) {
        Level level = player.level();
        Direction facing = player.getDirection();
        BlockPos feet = BlockPos.containing(player.getX(), player.getY() + 0.1, player.getZ()).relative(facing);
        BlockPos head = feet.above();
        return level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && !level.getBlockState(head).getCollisionShape(level, head).isEmpty();
    }
}
