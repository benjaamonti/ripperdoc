package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager.InstallResult;
import com.benjaamonti.ripperdoc.implant.LegUpgrades;
import com.benjaamonti.ripperdoc.registry.ModBlocks;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Leg upgrades from Cybernetics: the metal detector and ocelot paws. */
@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LegUpgradeGameTests {
    private LegUpgradeGameTests() {}

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }

    private static InstallResult install(ServerPlayer player, Supplier<? extends Item> item) {
        return CyberwareManager.install(player, new ItemStack(item.get()), true).result();
    }

    private static void cleanUp(ServerPlayer... players) {
        for (ServerPlayer player : players) player.level().getServer().getPlayerList().remove(player);
    }

    @GameTest(template = "shaft")
    public static void metalDetectorHearsMetalBelow(GameTestHelper helper) {
        // Stone the whole reach of the detector, including below the structure, where the world has its own blocks.
        for (int y = 8 - LegUpgrades.DETECTOR_DEPTH; y < 9; y++) {
            for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        }
        ServerPlayer player = player(helper);
        helper.assertValueEqual(install(player, ModItems.METAL_DETECTOR), InstallResult.MISSING_REQUIREMENT, "the detector needs a cyberleg");
        install(player, ModItems.CYBERLEG_RIGHT);
        helper.assertValueEqual(install(player, ModItems.METAL_DETECTOR), InstallResult.SUCCESS, "metal detector");

        Vec3 top = helper.absoluteVec(new Vec3(1.5, 9, 1.5));
        player.moveTo(top.x, top.y, top.z, 0, 0);
        LegUpgrades.Detection none = LegUpgrades.scan(player.level(), player);
        helper.assertFalse(none.found(), "only stone below, found " + none + " at "
                + player.level().getBlockState(player.blockPosition().below(none.depth() + 1)));

        helper.setBlock(new BlockPos(0, 2, 1), Blocks.DEEPSLATE_IRON_ORE);
        LegUpgrades.Detection beside = LegUpgrades.scan(player.level(), player);
        helper.assertTrue(beside.found() && !beside.below(), "iron ore off to one side");
        helper.assertValueEqual(beside.depth(), 6, "six blocks down");

        helper.setBlock(new BlockPos(1, 5, 1), ModBlocks.DEEPSLATE_TITANIUM_ORE.get());
        LegUpgrades.Detection below = LegUpgrades.scan(player.level(), player);
        helper.assertTrue(below.found() && below.below(), "titanium ore straight below");
        helper.assertValueEqual(below.depth(), 3, "the nearer find wins");
        cleanUp(player);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ocelotPawsSilenceStepsOnTwoCyberlegs(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        CyberwareManager.install(player, new ItemStack(ModItems.INTERNAL_BATTERY.get()));
        CyberwareManager.install(player, new ItemStack(ModItems.METABOLIC_GENERATOR.get()));
        CyberwareManager.data(player).setStoredEnergy(1000);
        install(player, ModItems.CYBERLEG_LEFT);
        helper.assertValueEqual(install(player, ModItems.OCELOT_PAWS), InstallResult.SUCCESS, "ocelot paws");
        helper.assertFalse(LegUpgrades.silentFeet(player), "one flesh leg still makes noise");
        install(player, ModItems.CYBERLEG_RIGHT);
        CyberwareManager.refresh(player);
        helper.assertTrue(LegUpgrades.silentFeet(player), "two cyberlegs walk silently");

        VanillaGameEvent step = new VanillaGameEvent(player.level(), GameEvent.STEP, player.position(), GameEvent.Context.of(player));
        LegUpgrades.onVibration(step);
        helper.assertTrue(step.isCanceled(), "a step sets off no vibration");
        VanillaGameEvent eat = new VanillaGameEvent(player.level(), GameEvent.EAT, player.position(), GameEvent.Context.of(player));
        LegUpgrades.onVibration(eat);
        helper.assertFalse(eat.isCanceled(), "eating is still heard");

        helper.assertTrue(LegUpgrades.isFootSound(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.STONE_STEP)), "stone steps");
        helper.assertTrue(LegUpgrades.isFootSound(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.PLAYER_SMALL_FALL)), "a small fall");
        helper.assertFalse(LegUpgrades.isFootSound(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.PLAYER_HURT)), "getting hurt");
        cleanUp(player);
        helper.succeed();
    }
}
