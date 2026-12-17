package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cannon.ArmCannon.Shot;
import com.benjaamonti.ripperdoc.cannon.ArmWeapon;
import com.benjaamonti.ripperdoc.cannon.MachineGun;
import com.benjaamonti.ripperdoc.cannon.Missile;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager.InstallResult;
import com.benjaamonti.ripperdoc.registry.ModDataComponents;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** In-game tests for the arm machine gun and its mini missiles. */
@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MachineGunGameTests {
    private MachineGunGameTests() {}

    /** A survival player with a cyberarm, a battery and a machine gun loaded with the given ammo, looking straight up. */
    @SuppressWarnings("removal")
    private static ServerPlayer rig(GameTestHelper helper, int energy, ItemStack... ammo) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        CyberwareManager.install(player, new ItemStack(ModItems.CYBERARM_RIGHT.get()), true);
        CyberwareManager.install(player, new ItemStack(ModItems.INTERNAL_BATTERY.get()));
        CyberwareManager.install(player, new ItemStack(ModItems.ARM_MACHINE_GUN.get()));
        CyberwareManager.data(player).setStoredEnergy(energy);
        ArmWeapon.MACHINE_GUN.setMagazine(MachineGun.installed(player), List.of(ammo));
        Vec3 feet = helper.absoluteVec(new Vec3(1.5, 1, 1.5));
        player.moveTo(feet.x, feet.y, feet.z, 0, -90);
        return player;
    }

    private static void cleanUp(ServerPlayer player) {
        player.level().getServer().getPlayerList().remove(player);
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void machineGunFiresArrowsAlmostWithoutPause(GameTestHelper helper) {
        ServerPlayer player = rig(helper, 100, new ItemStack(Items.ARROW, 10));
        ItemStack gun = MachineGun.installed(player);
        int interval = RipperdocConfig.MACHINE_GUN_ARROW_INTERVAL.get();
        helper.assertTrue(interval <= 4, "at least five arrows a second, interval " + interval);

        helper.assertValueEqual(MachineGun.fire(player), Shot.FIRED, "first arrow");
        helper.assertValueEqual(ArmWeapon.selectedAmmo(gun).getCount(), 9, "arrows left");
        helper.assertValueEqual(CyberwareManager.data(player).storedEnergy(), 100 - RipperdocConfig.MACHINE_GUN_ENERGY.get(),
                "energy after one arrow");
        List<AbstractArrow> arrows = helper.getLevel().getEntitiesOfClass(AbstractArrow.class,
                player.getBoundingBox().inflate(8), MachineGun::isRound);
        helper.assertFalse(arrows.isEmpty(), "a machine gun arrow should be flying");
        helper.assertValueEqual(MachineGun.fire(player), Shot.COOLING_DOWN, "same tick");

        helper.runAfterDelay(interval, () -> {
            helper.assertValueEqual(MachineGun.fire(player), Shot.FIRED, "next arrow after " + interval + " ticks");
            helper.assertValueEqual(ArmWeapon.selectedAmmo(gun).getCount(), 8, "two arrows spent");
            cleanUp(player);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void machineGunMovesOnToTheNextLoadedSlot(GameTestHelper helper) {
        ServerPlayer player = rig(helper, 100, new ItemStack(Items.ARROW, 1), ItemStack.EMPTY, new ItemStack(Items.SPECTRAL_ARROW, 3));
        ItemStack gun = MachineGun.installed(player);
        helper.assertValueEqual(MachineGun.fire(player), Shot.FIRED, "the last plain arrow");
        helper.assertValueEqual(ArmWeapon.selected(gun), 2, "the empty slot hands over to the next loaded one");
        helper.assertTrue(ArmWeapon.selectedAmmo(gun).is(Items.SPECTRAL_ARROW), "spectral arrows next");

        gun.set(ModDataComponents.ARM_CANNON_SELECTED.get(), 1);
        helper.runAfterDelay(RipperdocConfig.MACHINE_GUN_ARROW_INTERVAL.get(), () -> {
            helper.assertValueEqual(MachineGun.fire(player), Shot.FIRED, "an empty selected slot fires the next loaded one");
            helper.assertValueEqual(ArmWeapon.selectedAmmo(gun).getCount(), 2, "one spectral arrow spent");
            cleanUp(player);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void machineGunOnlyTakesArrowsAndMiniMissiles(GameTestHelper helper) {
        ServerPlayer player = rig(helper, 100, new ItemStack(Items.IRON_NUGGET, 4), new ItemStack(ModItems.MISSILE.get(), 2),
                new ItemStack(Items.SPECTRAL_ARROW, 2), new ItemStack(ModItems.MINI_MISSILE.get(), 2));
        List<ItemStack> magazine = ArmWeapon.magazine(MachineGun.installed(player));
        helper.assertTrue(magazine.get(0).isEmpty(), "nuggets are cannon ammo");
        helper.assertTrue(magazine.get(1).isEmpty(), "full missiles are cannon ammo");
        helper.assertTrue(magazine.get(2).is(Items.SPECTRAL_ARROW), "any arrow fits");
        helper.assertTrue(magazine.get(3).is(ModItems.MINI_MISSILE.get()), "mini missiles fit");
        helper.assertFalse(ArmWeapon.CANNON.isAmmo(new ItemStack(ModItems.MINI_MISSILE.get())), "the cannon takes no mini missiles");
        cleanUp(player);
        helper.succeed();
    }

    @GameTest(template = "shaft", timeoutTicks = 60)
    public static void machineGunMiniMissileExplodes(GameTestHelper helper) {
        Pig pig = helper.spawn(EntityType.PIG, new Vec3(1.5, 7, 1.5));
        pig.setNoAi(true);
        pig.setNoGravity(true);
        ServerPlayer player = rig(helper, 100, new ItemStack(ModItems.MINI_MISSILE.get(), 3));
        helper.assertValueEqual(MachineGun.fire(player), Shot.FIRED, "mini missile");
        List<Missile> missiles = helper.getEntities(ModEntities.MISSILE.get());
        helper.assertFalse(missiles.isEmpty(), "a mini missile should be flying");
        helper.assertTrue(missiles.get(0).isMini(), "it is the small kind");
        helper.assertValueEqual(MachineGun.fire(player), Shot.COOLING_DOWN, "same tick");
        int interval = MachineGun.interval(new ItemStack(ModItems.MINI_MISSILE.get()));
        helper.assertTrue(interval <= 2, "at least ten mini missiles a second, interval " + interval);
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getEntities(ModEntities.MISSILE.get()).isEmpty(), "the mini missile should have gone off");
            helper.assertTrue(!pig.isAlive() || pig.getHealth() < pig.getMaxHealth(), "the blast should hurt the pig");
            cleanUp(player);
        });
    }

    @GameTest(template = "shaft", timeoutTicks = 80)
    public static void machineGunMiniMissilesAllLand(GameTestHelper helper) {
        // Each mini missile hits, then blows up, and leaves no invulnerable time, so the next one hurts as much.
        IronGolem golem = helper.spawn(EntityType.IRON_GOLEM, new Vec3(1.5, 7, 1.5));
        golem.setNoAi(true);
        golem.setNoGravity(true);
        ServerPlayer player = rig(helper, 100, new ItemStack(ModItems.MINI_MISSILE.get(), 10));
        float full = golem.getHealth();
        float hit = RipperdocConfig.MINI_MISSILE_HIT_DAMAGE.get().floatValue();
        float[] afterFirst = {-1};
        helper.assertValueEqual(MachineGun.fire(player), Shot.FIRED, "first mini missile");
        helper.onEachTick(() -> {
            if (afterFirst[0] < 0 && golem.getHealth() < full) {
                afterFirst[0] = golem.getHealth();
                helper.assertTrue(full - afterFirst[0] >= hit,
                        "one mini missile should take at least its hit damage, took " + (full - afterFirst[0]));
                helper.assertValueEqual(golem.invulnerableTime, 0, "no invulnerable time after a mini missile");
                MachineGun.fire(player);
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(afterFirst[0] > 0 && afterFirst[0] - golem.getHealth() >= hit,
                    "the second mini missile should hurt as much, health " + golem.getHealth() + " after first " + afterFirst[0]);
            cleanUp(player);
        });
    }

    @GameTest(template = "shaft", timeoutTicks = 60)
    public static void machineGunMiniMissileBreaksBlocks(GameTestHelper helper) {
        BlockPos dirt = new BlockPos(1, 8, 1);
        helper.setBlock(dirt, Blocks.DIRT);
        ServerPlayer player = rig(helper, 100, new ItemStack(ModItems.MINI_MISSILE.get(), 1));
        helper.assertTrue(RipperdocConfig.MINI_MISSILES_BREAK_BLOCKS.get(), "mini missiles break blocks by default");
        helper.assertValueEqual(MachineGun.fire(player), Shot.FIRED, "mini missile");
        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(Blocks.DIRT, dirt);
            helper.assertTrue(player.getHealth() == player.getMaxHealth(), "the blast spares the shooter");
            cleanUp(player);
        });
    }

    @GameTest(template = "shaft", timeoutTicks = 80)
    public static void machineGunArrowsAllLand(GameTestHelper helper) {
        // Each arrow leaves no invulnerable time, so a second arrow right after the first still hurts.
        Pig pig = helper.spawn(EntityType.PIG, new Vec3(1.5, 6, 1.5));
        pig.setNoAi(true);
        pig.setNoGravity(true);
        pig.setHealth(pig.getMaxHealth());
        ServerPlayer player = rig(helper, 100, new ItemStack(Items.ARROW, 10));
        float full = pig.getHealth();
        float[] afterFirst = {-1};
        helper.assertValueEqual(MachineGun.fire(player), Shot.FIRED, "first arrow");
        helper.onEachTick(() -> {
            if (afterFirst[0] < 0 && pig.getHealth() < full) {
                afterFirst[0] = pig.getHealth();
                helper.assertValueEqual(pig.invulnerableTime, 0, "no invulnerable time after a machine gun arrow");
                MachineGun.fire(player);
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(afterFirst[0] > 0 && pig.getHealth() < afterFirst[0],
                    "the second arrow should hurt too, health " + pig.getHealth() + " after first " + afterFirst[0]);
            cleanUp(player);
        });
    }

    @GameTest(template = "empty")
    public static void machineGunSharesTheArmWithTheCannons(GameTestHelper helper) {
        @SuppressWarnings("removal")
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        CyberwareManager.install(player, new ItemStack(ModItems.CYBERARM_RIGHT.get()), true);
        helper.assertValueEqual(CyberwareManager.install(player, new ItemStack(ModItems.ARM_MACHINE_GUN.get())),
                InstallResult.SUCCESS, "machine gun");
        helper.assertValueEqual(CyberwareManager.install(player, new ItemStack(ModItems.ARM_CANNON.get())),
                InstallResult.INCOMPATIBLE, "arm cannon beside the machine gun");
        helper.assertValueEqual(CyberwareManager.install(player, new ItemStack(ModItems.ARC_CANNON.get())),
                InstallResult.INCOMPATIBLE, "arc cannon beside the machine gun");
        helper.assertValueEqual(ArmWeapon.of(player), ArmWeapon.MACHINE_GUN, "the machine gun is the arm weapon");
        cleanUp(player);
        helper.succeed();
    }
}
