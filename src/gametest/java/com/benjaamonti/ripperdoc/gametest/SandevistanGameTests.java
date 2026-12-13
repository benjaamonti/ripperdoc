package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager.InstallResult;
import com.benjaamonti.ripperdoc.implant.Cooldowns;
import com.benjaamonti.ripperdoc.implant.Emp;
import com.benjaamonti.ripperdoc.implant.Sandevistan;
import com.benjaamonti.ripperdoc.implant.Sandevistan.Result;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.function.Supplier;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Sandevistan: what it costs, what it clashes with and how it slows the world down. */
@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SandevistanGameTests {
    private SandevistanGameTests() {}

    private static InstallResult install(ServerPlayer player, Supplier<? extends Item> item) {
        return CyberwareManager.install(player, new ItemStack(item.get()), true).result();
    }

    /** A survival player with a battery, a generator and a Sandevistan, standing on the test spot. */
    private static ServerPlayer user(GameTestHelper helper, int energy) {
        ServerPlayer player = TestPlayers.survivor(helper);
        CyberwareManager.install(player, new ItemStack(ModItems.INTERNAL_BATTERY.get()));
        CyberwareManager.install(player, new ItemStack(ModItems.METABOLIC_GENERATOR.get()));
        install(player, ModItems.SANDEVISTAN);
        CyberwareManager.data(player).setStoredEnergy(energy);
        CyberwareManager.refresh(player);
        Vec3 spot = helper.absoluteVec(new Vec3(0.5, 1, 0.5));
        player.moveTo(spot.x, spot.y, spot.z, 0, 0);
        return player;
    }

    private static void cleanUp(ServerPlayer... players) {
        for (ServerPlayer player : players) {
            Sandevistan.stop(player);
            player.level().getServer().getPlayerList().remove(player);
        }
    }

    @GameTest(template = "empty")
    public static void sandevistanClashesWithTheOtherReflexBoosters(GameTestHelper helper) {
        ServerPlayer first = helper.makeMockServerPlayerInLevel();
        helper.assertValueEqual(install(first, ModItems.SANDEVISTAN), InstallResult.SUCCESS, "sandevistan");
        helper.assertValueEqual(install(first, ModItems.KERENZIKOV), InstallResult.INCOMPATIBLE, "kerenzikov beside it");
        helper.assertValueEqual(install(first, ModItems.BERSERK), InstallResult.INCOMPATIBLE, "berserk beside it");
        ServerPlayer second = helper.makeMockServerPlayerInLevel();
        helper.assertValueEqual(install(second, ModItems.KERENZIKOV), InstallResult.SUCCESS, "kerenzikov");
        helper.assertValueEqual(install(second, ModItems.SANDEVISTAN), InstallResult.INCOMPATIBLE, "sandevistan beside kerenzikov");
        ServerPlayer third = helper.makeMockServerPlayerInLevel();
        helper.assertValueEqual(install(third, ModItems.BERSERK), InstallResult.SUCCESS, "berserk");
        helper.assertValueEqual(install(third, ModItems.SANDEVISTAN), InstallResult.INCOMPATIBLE, "sandevistan beside berserk");
        for (ServerPlayer player : new ServerPlayer[] {first, second, third}) helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "sandevistan")
    public static void sandevistanCostsEnergyAndNeedsToRecover(GameTestHelper helper) {
        ServerPlayer bare = TestPlayers.survivor(helper);
        int cost = RipperdocConfig.SANDEVISTAN_ENERGY.get();
        ServerPlayer player = user(helper, cost - 1);
        try {
            helper.assertValueEqual(Sandevistan.start(bare), Result.NOT_INSTALLED, "no implant");
            helper.assertValueEqual(Sandevistan.start(player), Result.NO_ENERGY, "one short of the cost");
            helper.assertFalse(Sandevistan.isRunning(player), "didn't start");
            CyberwareManager.data(player).setStoredEnergy(cost + 500);
            helper.assertValueEqual(Sandevistan.start(player), Result.STARTED, "with enough energy");
            helper.assertTrue(Sandevistan.isRunning(player), "running");
            helper.assertValueEqual(CyberwareManager.data(player).storedEnergy(), 500, "the cost was paid");
            helper.assertValueEqual(Sandevistan.toggle(player), Result.STOPPED, "the key again stops it");
            helper.assertFalse(Sandevistan.isRunning(player), "stopped");
            CyberwareManager.data(player).setStoredEnergy(cost * 2);
            helper.assertValueEqual(Sandevistan.toggle(player), Result.COOLING_DOWN, "still recovering");
            // Relogging loads the body from its saved data and starts the implant timers afresh.
            var ops = player.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
            var saved = CyberwareData.CODEC.encodeStart(ops, CyberwareManager.data(player)).getOrThrow();
            player.setData(ModAttachments.CYBERWARE, CyberwareData.CODEC.parse(ops, saved).getOrThrow());
            player.removeData(ModAttachments.IMPLANT_STATE);
            CyberwareManager.refresh(player);
            helper.assertValueEqual(Sandevistan.toggle(player), Result.COOLING_DOWN, "still recovering after relogging");
            Cooldowns.reset(CyberwareManager.data(player).findInstalled(ModItems.SANDEVISTAN.get()));
            helper.assertValueEqual(Sandevistan.toggle(player), Result.STARTED, "recovered");
        } finally {
            cleanUp(bare, player);
        }
        helper.succeed();
    }

    // In a batch of its own: another test's Sandevistan running nearby would slow the item too.
    @GameTest(template = "empty", batch = "sandevistan_alone", timeoutTicks = 100)
    public static void sandevistanSlowsWhatIsAround(GameTestHelper helper) {
        ServerPlayer player = user(helper, 5000);
        Vec3 spot = helper.absoluteVec(new Vec3(0.5, 1, 0.5));
        // Straight above the user and standing still: a dropped item flies off at a random speed and
        // can drift out of the field, or into the next chunk, which may not be ticking.
        ItemEntity item = new ItemEntity(helper.getLevel(), spot.x, spot.y + 2, spot.z, new ItemStack(Items.STICK), 0, 0, 0);
        item.setNeverPickUp();
        item.setNoGravity(true);
        helper.getLevel().addFreshEntity(item);
        helper.assertValueEqual(Sandevistan.start(player), Result.STARTED, "started");
        int slowdown = RipperdocConfig.SANDEVISTAN_SLOWDOWN.get();
        int startAge = item.getAge();
        helper.runAfterDelay(20, () -> {
            int aged = item.getAge() - startAge;
            int expected = 20 / slowdown;
            if (Math.abs(aged - expected) > 1) {
                cleanUp(player);
                helper.fail("the item lived " + aged + " ticks in 20, not about " + expected);
                return;
            }
            Sandevistan.stop(player);
            int after = item.getAge();
            helper.runAfterDelay(8, () -> {
                int free = item.getAge() - after;
                cleanUp(player);
                item.discard();
                helper.assertTrue(free >= 7, "full speed once it's over, lived " + free + " ticks in 8");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "sandevistan", timeoutTicks = 60)
    public static void sandevistanWeighsDownOtherPlayers(GameTestHelper helper) {
        ServerPlayer player = user(helper, 5000);
        ServerPlayer other = TestPlayers.survivor(helper);
        other.moveTo(player.getX() + 3, player.getY(), player.getZ(), 0, 0);
        other.removeAllEffects();
        helper.assertValueEqual(Sandevistan.start(player), Result.STARTED, "started");
        helper.runAfterDelay(12, () -> {
            boolean slowed = other.hasEffect(MobEffects.MOVEMENT_SLOWDOWN);
            boolean userSlowed = player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN);
            cleanUp(player, other);
            helper.assertTrue(slowed, "the other player is slowed");
            helper.assertFalse(userSlowed, "the user isn't");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = "sandevistan", timeoutTicks = 40)
    public static void empCutsTheSandevistanShort(GameTestHelper helper) {
        ServerPlayer player = user(helper, 5000);
        helper.assertValueEqual(Sandevistan.start(player), Result.STARTED, "started");
        Emp.hit(player, null);
        helper.runAfterDelay(2, () -> {
            boolean running = Sandevistan.isRunning(player);
            cleanUp(player);
            helper.assertFalse(running, "an EMP shuts it down");
            helper.succeed();
        });
    }
}
