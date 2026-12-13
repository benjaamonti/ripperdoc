package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.grapple.Grapple;
import com.benjaamonti.ripperdoc.grapple.MonowireHook;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** In-game tests for the monowire grapple. */
@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MonowireGameTests {
    private MonowireGameTests() {}

    /** The block the line is fired at, straight above the player, inside the tall test area. */
    private static final BlockPos ANCHOR = new BlockPos(1, 8, 1);

    /** A player with a cyberarm, a battery and (optionally) a monowire, looking straight up. */
    @SuppressWarnings("removal")
    private static ServerPlayer rig(GameTestHelper helper, boolean monowire, int energy) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        CyberwareManager.install(player, new ItemStack(ModItems.CYBERARM_RIGHT.get()), true);
        CyberwareManager.install(player, new ItemStack(ModItems.INTERNAL_BATTERY.get()));
        if (monowire) CyberwareManager.install(player, new ItemStack(ModItems.MONOWIRE.get()));
        CyberwareManager.data(player).setStoredEnergy(energy);
        Vec3 feet = helper.absoluteVec(new Vec3(1.5, 1, 1.5));
        player.moveTo(feet.x, feet.y, feet.z, 0, -90);
        return player;
    }

    private static void cleanUp(GameTestHelper helper, ServerPlayer player) {
        Grapple.retract(player);
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.setBlock(ANCHOR, Blocks.AIR);
    }

    @GameTest(template = "shaft", timeoutTicks = 60)
    public static void monowireAnchorsReelsAndLetsGo(GameTestHelper helper) {
        helper.setBlock(ANCHOR, Blocks.STONE);
        ServerPlayer player = rig(helper, true, 100);
        Grapple.fireOrRetract(player);
        helper.assertTrue(Grapple.state(player).hook != null, "the line should be out");
        helper.assertValueEqual(CyberwareManager.data(player).storedEnergy(),
                100 - RipperdocConfig.MONOWIRE_ENERGY.get(), "energy after the shot");

        helper.onEachTick(() -> {
            if (player.isRemoved()) return;
            MonowireHook hook = Grapple.anchored(player);
            if (hook == null) return;
            try {
                double expected = hook.position().distanceTo(player.getEyePosition());
                helper.assertTrue(Math.abs(hook.length() - expected) < 0.5, "line length " + hook.length() + " vs " + expected);
                helper.assertTrue(hook.position().y >= helper.absoluteVec(Vec3.atLowerCornerOf(ANCHOR)).y - 0.01,
                        "anchored under the block at " + hook.position());

                helper.assertValueEqual(hook.isPulling(), RipperdocConfig.MONOWIRE_PULL_SPEED.get() > 0,
                        "the line starts pulling when it catches");
                float before = hook.length();
                Grapple.climb(player, true, false);
                helper.assertTrue(hook.length() < before, "reeling in shortens the line");
                Grapple.climb(player, false, false);
                helper.assertTrue(hook.length() > before - Grapple.CLIMB_SPEED, "reeling out lengthens it");
                helper.assertFalse(hook.isPulling(), "reeling out stops the pull");

                player.fallDistance = 5;
                Grapple.release(player);
                helper.assertTrue(Grapple.state(player).hook == null, "letting go clears the line");
                helper.assertTrue(hook.isRemoved(), "letting go removes the tip");
                helper.assertTrue(player.fallDistance == 0, "letting go forgives the fall so far");
            } finally {
                cleanUp(helper, player);
            }
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void monowireNeedsEnergy(GameTestHelper helper) {
        ServerPlayer player = rig(helper, true, 0);
        try {
            Grapple.fireOrRetract(player);
            helper.assertTrue(Grapple.state(player).hook == null, "no line without energy");
            helper.assertTrue(helper.getEntities(ModEntities.MONOWIRE_HOOK.get()).isEmpty(),
                    "no tip in the world");
        } finally {
            cleanUp(helper, player);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void monowireNeedsTheImplant(GameTestHelper helper) {
        ServerPlayer player = rig(helper, false, 100);
        try {
            Grapple.fireOrRetract(player);
            helper.assertTrue(Grapple.state(player).hook == null, "no line without a monowire");
            helper.assertValueEqual(CyberwareManager.data(player).storedEnergy(), 100, "energy untouched");
        } finally {
            cleanUp(helper, player);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void monowireSwingPullsBackWhenStretched(GameTestHelper helper) {
        // Pure physics check: a player past the end of the line gets pulled toward the anchor.
        ServerPlayer player = rig(helper, true, 100);
        MonowireHook hook = new MonowireHook(player.level(), player, 30, 0);
        try {
            Vec3 eye = player.getEyePosition();
            hook.setPos(eye.add(0, 4, 0));
            hook.setLength(2);
            player.setDeltaMovement(0, -0.5, 0);
            Grapple.State state = new Grapple.State();
            Grapple.swing(player, hook, state);
            helper.assertTrue(player.getDeltaMovement().y > 0, "pulled up, got " + player.getDeltaMovement());

            Vec3 jump = Grapple.jumpImpulse(new Vec3(1, 0, 0), new Vec3(-0.2, -0.3, 0));
            helper.assertTrue(jump.x > 0 && jump.y > 0.4, "jumping off goes where you look, got " + jump);
        } finally {
            hook.discard();
            cleanUp(helper, player);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void monowirePullsTowardTheTip(GameTestHelper helper) {
        // Pure physics check: a pulling line drags the player straight at the tip, faster each tick up to its speed.
        ServerPlayer player = rig(helper, true, 100);
        MonowireHook hook = new MonowireHook(player.level(), player, 30, 0);
        try {
            Vec3 eye = player.getEyePosition();
            hook.setPos(eye.add(6, 6, 0));
            hook.setLength((float) hook.position().distanceTo(eye));
            hook.startPulling(0.8f);
            player.setDeltaMovement(0, 0, 0.5);
            Grapple.State state = new Grapple.State();

            Grapple.swing(player, hook, state);
            Vec3 first = player.getDeltaMovement();
            helper.assertTrue(first.x > 0 && first.y > 0, "pulled toward the tip, got " + first);
            helper.assertTrue(Math.abs(first.z) < 0.5, "sideways drift fades, got " + first);

            for (int i = 0; i < 20; i++) Grapple.swing(player, hook, state);
            Vec3 later = player.getDeltaMovement();
            double alongLine = later.subtract(0, player.getGravity(), 0).dot(hook.position().subtract(eye).normalize());
            helper.assertTrue(alongLine > first.length() && alongLine <= 0.8 + 1.0E-6,
                    "speeds up to the pull speed, got " + alongLine);
            helper.assertTrue(player.fallDistance == 0, "being pulled forgives the fall");

            hook.stopPulling();
            player.setDeltaMovement(0, -0.5, 0);
            Grapple.swing(player, hook, state);
            helper.assertTrue(player.getDeltaMovement().y < 0, "once it stops pulling the line only holds, got "
                    + player.getDeltaMovement());
        } finally {
            hook.discard();
            cleanUp(helper, player);
        }
        helper.succeed();
    }
}
