package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager.InstallResult;
import com.benjaamonti.ripperdoc.optics.Biomonitor;
import com.benjaamonti.ripperdoc.optics.Trajectory;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Monovision, multioptics, the navigation chip, the trajectory calculator and the biomonitor. */
@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class OpticsGameTests {
    private OpticsGameTests() {}

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        CyberwareManager.install(player, new ItemStack(ModItems.INTERNAL_BATTERY.get()));
        CyberwareManager.install(player, new ItemStack(ModItems.METABOLIC_GENERATOR.get()));
        CyberwareManager.data(player).setStoredEnergy(1000);
        CyberwareManager.refresh(player);
        return player;
    }

    private static InstallResult install(ServerPlayer player, Supplier<? extends Item> item) {
        return CyberwareManager.install(player, new ItemStack(item.get()), true).result();
    }

    private static void cleanUp(ServerPlayer... players) {
        for (ServerPlayer player : players) player.level().getServer().getPlayerList().remove(player);
    }

    @GameTest(template = "empty")
    public static void monovisionIsEyesAndHudjackInOne(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        helper.assertValueEqual(install(player, ModItems.MONOVISION), InstallResult.SUCCESS, "monovision");
        helper.assertValueEqual(install(player, ModItems.HUDJACK), InstallResult.INCOMPATIBLE, "a hudjack is redundant");
        for (Supplier<? extends Item> module : List.of(ModItems.NAVIGATION_CHIP, ModItems.TRAJECTORY_CALCULATOR,
                ModItems.BIOMONITOR, ModItems.LOW_LIGHT_VISION)) {
            helper.assertValueEqual(install(player, module), InstallResult.SUCCESS, "module on monovision: " + module.get());
        }
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200));
        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200));
        CyberwareManager.tickSecond(player);
        helper.assertFalse(player.hasEffect(MobEffects.BLINDNESS), "no blindness");
        helper.assertFalse(player.hasEffect(MobEffects.DARKNESS), "no darkness");
        cleanUp(player);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void multiopticsReplaceTheEyes(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        helper.assertValueEqual(install(player, ModItems.CYBEREYES), InstallResult.SUCCESS, "cybereyes");
        helper.assertValueEqual(install(player, ModItems.MULTIOPTICS_3), InstallResult.SUCCESS, "multioptics");
        helper.assertValueEqual(CyberwareManager.data(player).countInstalled(ModItems.CYBEREYES.get()), 0, "cybereyes swapped out");
        helper.assertValueEqual(install(player, ModItems.BIOMONITOR), InstallResult.MISSING_REQUIREMENT, "the biomonitor needs a hudjack");
        helper.assertValueEqual(install(player, ModItems.HUDJACK), InstallResult.SUCCESS, "hudjack on multioptics");
        helper.assertValueEqual(install(player, ModItems.BIOMONITOR), InstallResult.SUCCESS, "biomonitor");
        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200));
        CyberwareManager.tickSecond(player);
        helper.assertFalse(player.hasEffect(MobEffects.DARKNESS), "multioptics filter darkness");
        cleanUp(player);
        helper.succeed();
    }

    private static void clearShaft(GameTestHelper helper) {
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                for (int y = 1; y < 10; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
            }
        }
    }

    @GameTest(template = "shaft")
    public static void biomonitorReadsWhatItSees(GameTestHelper helper) {
        clearShaft(helper);
        ServerPlayer watcher = player(helper);
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1, 0.5));
        watcher.moveTo(at.x, at.y, at.z, 0, 0);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(1.5, 1, 2.5));
        zombie.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 1));

        helper.assertTrue(Biomonitor.read(watcher, zombie) == null, "no reading without a biomonitor");
        install(watcher, ModItems.CYBEREYES);
        install(watcher, ModItems.HUDJACK);
        install(watcher, ModItems.BIOMONITOR);
        Biomonitor.Report report = Biomonitor.read(watcher, zombie);
        helper.assertTrue(report != null, "a reading with a biomonitor");
        helper.assertValueEqual(report.food(), -1, "zombies have no hunger bar");
        helper.assertTrue(report.effects().stream().anyMatch(e -> e.id().equals("minecraft:slowness") && e.amplifier() == 1),
                "the slowness shows up: " + report.effects());
        helper.assertTrue(report.implants().isEmpty(), "a plain zombie has no implants");
        helper.assertTrue(report.mind().isEmpty(), "zombies have no humanity to read");

        // A wall in between blocks the reading.
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        helper.setBlock(new BlockPos(1, 2, 1), Blocks.STONE);
        helper.assertTrue(Biomonitor.read(watcher, zombie) == null, "no reading through a wall");
        cleanUp(watcher);
        helper.succeed();
    }

    @GameTest(template = "shaft")
    public static void biomonitorReadsAnotherPlayersHumanity(GameTestHelper helper) {
        clearShaft(helper);
        ServerPlayer watcher = player(helper);
        install(watcher, ModItems.CYBEREYES);
        install(watcher, ModItems.HUDJACK);
        install(watcher, ModItems.BIOMONITOR);
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1, 0.5));
        watcher.moveTo(at.x, at.y, at.z, 0, 0);

        ServerPlayer subject = player(helper);
        install(subject, ModItems.CYBEREYES);
        install(subject, ModItems.HUDJACK);
        Vec3 there = helper.absoluteVec(new Vec3(1.5, 1, 2.5));
        subject.moveTo(there.x, there.y, there.z, 180, 0);

        Biomonitor.Report report = Biomonitor.read(watcher, subject);
        helper.assertTrue(report != null && report.mind().isPresent(), "players have a mind to read");
        Biomonitor.Mind mind = report.mind().get();
        var data = CyberwareManager.data(subject);
        helper.assertValueEqual(mind.humanity(), data.humanity(), "the subject's humanity");
        helper.assertValueEqual(mind.maxHumanity(), data.maxHumanity(), "the subject's maximum humanity");
        helper.assertValueEqual(mind.psychosis(), data.psychosisLevel(), "the subject's psychosis level");
        helper.assertTrue(mind.humanity() < mind.maxHumanity(), "chrome cost the subject some humanity");
        cleanUp(watcher, subject);
        helper.succeed();
    }

    @GameTest(template = "shaft")
    public static void trajectoryFollowsTheThrow(GameTestHelper helper) {
        clearShaft(helper);
        ServerPlayer thrower = player(helper);
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 8, 1.5));
        // Looking straight down from the top of the shaft.
        thrower.moveTo(at.x, at.y, at.z, 0, 90);
        thrower.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.SNOWBALL));

        Trajectory.Ballistics snowball = Trajectory.ballistics(thrower, thrower.getMainHandItem());
        helper.assertTrue(snowball != null, "a snowball can be thrown");
        helper.assertTrue(Trajectory.ballistics(thrower, new ItemStack(Items.BOW)) == null, "an undrawn bow shows nothing");
        helper.assertTrue(Trajectory.ballistics(thrower, new ItemStack(Items.STONE)) == null, "stone isn't a projectile");

        Trajectory.Path path = Trajectory.simulate(thrower, snowball, 1.0f);
        helper.assertTrue(path.end() != null, "the throw lands");
        double floor = helper.absoluteVec(new Vec3(0, 1, 0)).y;
        helper.assertTrue(Math.abs(path.end().y - floor) < 0.01, "it lands on the shaft floor at " + floor + ", got " + path.end());

        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(1.5, 1, 1.5));
        Trajectory.Path hit = Trajectory.simulate(thrower, snowball, 1.0f);
        helper.assertTrue(hit.hitEntity() == zombie, "the throw would hit the zombie below");
        cleanUp(thrower);
        helper.succeed();
    }
}
