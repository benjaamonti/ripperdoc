package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.RipperdocConfig.PsychosisMode;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.Psychosis;
import com.benjaamonti.ripperdoc.item.FieldManualItem;
import com.benjaamonti.ripperdoc.item.MemoryEngramItem;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Humanity caps, memory engrams, mounted upgrades and how cyberpsychosis plays out. */
@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HumanityGameTests {
    private HumanityGameTests() {}

    /** Runs a test with config changes that are put back afterwards, whatever happens. */
    private static void withPlayer(GameTestHelper helper, boolean survivor, Runnable setup, Consumer<ServerPlayer> test) {
        int max = RipperdocConfig.MAX_HUMANITY.get();
        int cap = RipperdocConfig.HUMANITY_CAP.get();
        int engram = RipperdocConfig.ENGRAM_HUMANITY.get();
        int mounted = RipperdocConfig.MOUNTED_UPGRADE_HUMANITY.get();
        PsychosisMode mode = RipperdocConfig.PSYCHOSIS_MODE.get();
        boolean lastStage = RipperdocConfig.LAST_STAGE_DEATH.get();
        int lastStageSeconds = RipperdocConfig.LAST_STAGE_SECONDS.get();
        ServerPlayer player = null;
        try {
            setup.run();
            player = survivor ? TestPlayers.survivor(helper) : helper.makeMockServerPlayerInLevel();
            test.accept(player);
            helper.succeed();
        } finally {
            RipperdocConfig.MAX_HUMANITY.set(max);
            RipperdocConfig.HUMANITY_CAP.set(cap);
            RipperdocConfig.ENGRAM_HUMANITY.set(engram);
            RipperdocConfig.MOUNTED_UPGRADE_HUMANITY.set(mounted);
            RipperdocConfig.PSYCHOSIS_MODE.set(mode);
            RipperdocConfig.LAST_STAGE_DEATH.set(lastStage);
            RipperdocConfig.LAST_STAGE_SECONDS.set(lastStageSeconds);
            if (player != null) helper.getLevel().getServer().getPlayerList().remove(player);
        }
    }

    private static void install(ServerPlayer player, net.minecraft.world.level.ItemLike item) {
        CyberwareManager.install(player, new ItemStack(item), true);
    }

    @GameTest(template = "empty")
    public static void mountedUpgradeCostsNoHumanity(GameTestHelper helper) {
        withPlayer(helper, true, () -> RipperdocConfig.MOUNTED_UPGRADE_HUMANITY.set(0), player -> {
            install(player, ModItems.CYBERARM_RIGHT.get());
            int withArm = CyberwareManager.data(player).humanity();
            install(player, ModItems.QUICKDRAW_FLYWHEELS.get());
            helper.assertValueEqual(CyberwareManager.data(player).humanity(), withArm, "humanity with flywheels in the arm");

            RipperdocConfig.MOUNTED_UPGRADE_HUMANITY.set(100);
            CyberwareManager.refresh(player);
            helper.assertValueEqual(CyberwareManager.data(player).humanity(), withArm - 3, "humanity at full price");
        });
    }

    @GameTest(template = "empty")
    public static void engramsRaiseMaxHumanityUpToTheCap(GameTestHelper helper) {
        withPlayer(helper, true, () -> {
            RipperdocConfig.MAX_HUMANITY.set(100);
            RipperdocConfig.HUMANITY_CAP.set(108);
            RipperdocConfig.ENGRAM_HUMANITY.set(5);
        }, player -> {
            CyberwareManager.refresh(player);
            helper.assertValueEqual(MemoryEngramItem.absorb(player), 5, "first engram");
            helper.assertValueEqual(CyberwareManager.data(player).maxHumanity(), 105, "max after one");
            helper.assertValueEqual(MemoryEngramItem.absorb(player), 3, "second engram, cut at the cap");
            helper.assertValueEqual(MemoryEngramItem.absorb(player), 0, "third engram, already full");
            helper.assertValueEqual(CyberwareManager.data(player).maxHumanity(), 108, "max at the cap");

            // Lowering the cap takes the extra away; raising it again gives it back.
            RipperdocConfig.HUMANITY_CAP.set(102);
            CyberwareManager.refresh(player);
            helper.assertValueEqual(CyberwareManager.data(player).maxHumanity(), 102, "max under a lower cap");
            RipperdocConfig.HUMANITY_CAP.set(200);
            CyberwareManager.refresh(player);
            helper.assertValueEqual(CyberwareManager.data(player).maxHumanity(), 108, "max back under a higher cap");
        });
    }

    @GameTest(template = "empty")
    public static void psychosisNeedsImplants(GameTestHelper helper) {
        withPlayer(helper, true, () -> RipperdocConfig.MAX_HUMANITY.set(10), player -> {
            CyberwareManager.refresh(player);
            helper.assertValueEqual(CyberwareManager.data(player).psychosisLevel(), 0, "level with no implants");
            install(player, ModItems.MYOMER_MUSCLE.get());
            helper.assertValueEqual(CyberwareManager.data(player).psychosisLevel(), 3, "level with implants");
        });
    }

    @GameTest(template = "empty")
    public static void levelOneOnlyHallucinates(GameTestHelper helper) {
        // Myomer muscle costs 15, leaving 20: level 1.
        withPlayer(helper, true, () -> RipperdocConfig.MAX_HUMANITY.set(35), player -> {
            install(player, ModItems.MYOMER_MUSCLE.get());
            CyberwareData data = CyberwareManager.data(player);
            helper.assertValueEqual(data.psychosisLevel(), 1, "level");
            for (int i = 0; i < 300; i++) Psychosis.apply(player, data);
            helper.assertFalse(player.hasEffect(MobEffects.CONFUSION), "nausea at level 1");
            helper.assertFalse(player.hasEffect(MobEffects.WEAKNESS), "weakness at level 1");
        });
    }

    @GameTest(template = "empty")
    public static void visualModeHasNoPenalties(GameTestHelper helper) {
        withPlayer(helper, true, () -> {
            RipperdocConfig.MAX_HUMANITY.set(20);
            RipperdocConfig.PSYCHOSIS_MODE.set(PsychosisMode.VISUAL);
        }, player -> {
            install(player, ModItems.MYOMER_MUSCLE.get());
            CyberwareData data = CyberwareManager.data(player);
            helper.assertValueEqual(data.psychosisLevel(), 2, "level in visual mode");
            Psychosis.apply(player, data);
            helper.assertFalse(player.hasEffect(MobEffects.WEAKNESS), "weakness in visual mode");

            RipperdocConfig.PSYCHOSIS_MODE.set(PsychosisMode.FULL);
            Psychosis.apply(player, data);
            helper.assertTrue(player.hasEffect(MobEffects.WEAKNESS), "weakness in full mode");

            RipperdocConfig.PSYCHOSIS_MODE.set(PsychosisMode.OFF);
            CyberwareManager.refresh(player);
            helper.assertValueEqual(data.psychosisLevel(), 0, "level with it off");
        });
    }

    @GameTest(template = "empty")
    public static void lastStageBreaksDownOnlyWhenTurnedOn(GameTestHelper helper) {
        withPlayer(helper, true, () -> {
            RipperdocConfig.MAX_HUMANITY.set(10);
            RipperdocConfig.LAST_STAGE_SECONDS.set(3);
        }, player -> {
            install(player, ModItems.MYOMER_MUSCLE.get());
            CyberwareData data = CyberwareManager.data(player);
            helper.assertValueEqual(data.psychosisLevel(), 3, "level");

            RipperdocConfig.LAST_STAGE_DEATH.set(false);
            for (int i = 0; i < 5; i++) Psychosis.apply(player, data);
            helper.assertValueEqual(data.breakdownSeconds(), 0, "breakdown with the option off");

            RipperdocConfig.LAST_STAGE_DEATH.set(true);
            player.setHealth(player.getMaxHealth());
            for (int i = 0; i < 3 && player.isAlive(); i++) Psychosis.apply(player, data);
            helper.assertFalse(player.isAlive(), "alive after a full breakdown");
        });
    }

    @GameTest(template = "empty")
    public static void fieldManualComesOnceOnFirstJoin(GameTestHelper helper) {
        boolean give = RipperdocConfig.GIVE_FIELD_MANUAL.get();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            RipperdocConfig.GIVE_FIELD_MANUAL.set(true);
            player.getInventory().clearContent();
            player.getPersistentData().remove(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
            helper.assertTrue(FieldManualItem.giveOnFirstJoin(player), "the first join gives a manual");
            helper.assertValueEqual(player.getInventory().countItem(ModItems.FIELD_MANUAL.get()), 1, "manuals after the first join");
            helper.assertTrue(!FieldManualItem.giveOnFirstJoin(player), "later joins give nothing");
            helper.assertValueEqual(player.getInventory().countItem(ModItems.FIELD_MANUAL.get()), 1, "manuals after a second join");

            ServerPlayer other = helper.makeMockServerPlayerInLevel();
            other.getInventory().clearContent();
            other.getPersistentData().remove(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
            RipperdocConfig.GIVE_FIELD_MANUAL.set(false);
            helper.assertTrue(!FieldManualItem.giveOnFirstJoin(other), "nothing when the server turned it off");
            helper.assertValueEqual(other.getInventory().countItem(ModItems.FIELD_MANUAL.get()), 0, "manuals with the gift off");
            helper.getLevel().getServer().getPlayerList().remove(other);
            helper.succeed();
        } finally {
            RipperdocConfig.GIVE_FIELD_MANUAL.set(give);
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
    }

    private static void run(ServerPlayer player, String command) {
        try {
            player.level().getServer().getCommands().getDispatcher().execute(command,
                    //? if >=26.3 {
                    /*player.createCommandSourceStack().withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER).withSuppressedOutput());
                    *///?} else {
                    player.createCommandSourceStack().withPermission(4).withSuppressedOutput());
                    //?}
        } catch (Exception e) {
            throw new IllegalStateException("/" + command + " failed: " + e.getMessage(), e);
        }
    }

    // A bare number used to be read as a player's name, so "/ripperdoc humanity 30" didn't run at all.
    @GameTest(template = "empty")
    public static void humanityCommandSetsTheBonus(GameTestHelper helper) {
        withPlayer(helper, true, () -> {
            RipperdocConfig.MAX_HUMANITY.set(100);
            RipperdocConfig.HUMANITY_CAP.set(150);
        }, player -> {
            run(player, "ripperdoc humanity 30");
            helper.assertValueEqual(CyberwareManager.data(player).maxHumanity(), 130, "for whoever runs it");
            run(player, "ripperdoc humanity @s 20");
            helper.assertValueEqual(CyberwareManager.data(player).maxHumanity(), 120, "for the players named");
            run(player, "ripperdoc humanity 100");
            helper.assertValueEqual(CyberwareManager.data(player).maxHumanity(), 150, "no further than the cap");
            run(player, "ripperdoc humanity 0");
            helper.assertValueEqual(CyberwareManager.data(player).maxHumanity(), 100, "back to the base");
        });
    }
}
