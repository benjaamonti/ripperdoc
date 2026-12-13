package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cannon.ArmCannon;
import com.benjaamonti.ripperdoc.cannon.ArmWeapon;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.registry.ModDataComponents;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** In-game tests for the arm cannon. */
@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ArmCannonGameTests {
    private ArmCannonGameTests() {}

    /** A survival player with a cyberarm, a battery and an arm cannon loaded with the given ammo, looking straight up. */
    @SuppressWarnings("removal")
    private static ServerPlayer rig(GameTestHelper helper, int energy, ItemStack... ammo) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        CyberwareManager.install(player, new ItemStack(ModItems.CYBERARM_RIGHT.get()), true);
        CyberwareManager.install(player, new ItemStack(ModItems.INTERNAL_BATTERY.get()));
        CyberwareManager.install(player, new ItemStack(ModItems.ARM_CANNON.get()));
        CyberwareManager.data(player).setStoredEnergy(energy);
        ArmCannon.setMagazine(ArmCannon.installed(player), List.of(ammo));
        Vec3 feet = helper.absoluteVec(new Vec3(1.5, 1, 1.5));
        player.moveTo(feet.x, feet.y, feet.z, 0, -90);
        return player;
    }

    private static void cleanUp(ServerPlayer player) {
        player.level().getServer().getPlayerList().remove(player);
    }

    @GameTest(template = "empty")
    public static void armCannonDoesNotTakeArrows(GameTestHelper helper) {
        ServerPlayer player = rig(helper, 100, new ItemStack(Items.ARROW, 3));
        helper.assertTrue(ArmCannon.magazine(ArmCannon.installed(player)).get(0).isEmpty(), "arrows are machine gun ammo");
        helper.assertValueEqual(ArmCannon.fire(player), ArmCannon.Shot.EMPTY, "nothing to fire");
        helper.assertValueEqual(CyberwareManager.data(player).storedEnergy(), 100, "no energy spent");
        cleanUp(player);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armCannonNeedsEnergy(GameTestHelper helper) {
        ServerPlayer player = rig(helper, 0, new ItemStack(Items.IRON_NUGGET, 3));
        helper.assertValueEqual(ArmCannon.fire(player), ArmCannon.Shot.NO_ENERGY, "no energy");
        helper.assertValueEqual(ArmCannon.selectedAmmo(ArmCannon.installed(player)).getCount(), 3, "nothing spent");
        cleanUp(player);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void armCannonRechargesLikeASword(GameTestHelper helper) {
        ServerPlayer player = rig(helper, 1000, new ItemStack(Items.IRON_NUGGET, 4));
        ItemStack cannon = ArmCannon.installed(player);
        int light = RipperdocConfig.ARM_CANNON_COOLDOWN.get();
        helper.assertValueEqual(ArmCannon.cooldown(new ItemStack(Items.IRON_NUGGET)), light, "nugget cooldown");
        helper.assertValueEqual(ArmCannon.cooldown(new ItemStack(ModItems.MISSILE.get())),
                RipperdocConfig.ARM_CANNON_HEAVY_COOLDOWN.get(), "missile cooldown");
        helper.assertTrue(light <= 20, "a light shot recharges within a second");

        helper.assertValueEqual(ArmCannon.fire(player), ArmCannon.Shot.FIRED, "first shot is immediate");
        helper.assertValueEqual(ArmCannon.fire(player), ArmCannon.Shot.COOLING_DOWN, "can't spam it");
        helper.assertValueEqual(ArmCannon.selectedAmmo(cannon).getCount(), 3, "nothing spent while recharging");
        helper.runAfterDelay(light + 1, () -> {
            helper.assertValueEqual(ArmCannon.fire(player), ArmCannon.Shot.FIRED, "ready again after the cooldown");
            helper.assertValueEqual(ArmCannon.selectedAmmo(cannon).getCount(), 2, "second nugget spent");
            cleanUp(player);
            helper.succeed();
        });
    }

    @GameTest(template = "shaft", timeoutTicks = 60)
    public static void armCannonMissileExplodesOnWhatItHits(GameTestHelper helper) {
        Pig pig = helper.spawn(EntityType.PIG, new Vec3(1.5, 7, 1.5));
        pig.setNoAi(true);
        pig.setNoGravity(true);
        ServerPlayer player = rig(helper, 100, new ItemStack(ModItems.MISSILE.get(), 2));
        float playerHealth = player.getHealth();
        helper.assertValueEqual(ArmCannon.fire(player), ArmCannon.Shot.FIRED, "missile shot");
        helper.assertValueEqual(ArmCannon.selectedAmmo(ArmCannon.installed(player)).getCount(), 1, "one missile left");
        helper.assertFalse(helper.getEntities(ModEntities.MISSILE.get()).isEmpty(), "a missile should be flying");
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getEntities(ModEntities.MISSILE.get()).isEmpty(), "the missile should have gone off");
            helper.assertTrue(!pig.isAlive() || pig.getHealth() < pig.getMaxHealth(), "the blast should hurt the pig");
            helper.assertValueEqual(player.getHealth(), playerHealth, "the shooter is spared by default");
            cleanUp(player);
        });
    }

    @GameTest(template = "shaft")
    public static void armCannonNuggetHitsWhatItAimsAt(GameTestHelper helper) {
        Pig pig = helper.spawn(EntityType.PIG, new Vec3(1.5, 6, 1.5));
        pig.setNoAi(true);
        pig.setNoGravity(true);
        ServerPlayer player = rig(helper, 100, new ItemStack(Items.IRON_NUGGET, 4));
        float before = pig.getHealth();
        helper.assertValueEqual(ArmCannon.fire(player), ArmCannon.Shot.FIRED, "nugget shot");
        helper.assertTrue(pig.getHealth() < before, "the pig should be hurt, health " + pig.getHealth());
        cleanUp(player);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armCannonMagazineOnlyTakesAmmoAndCyclesLoadedSlots(GameTestHelper helper) {
        ServerPlayer player = rig(helper, 100,
                new ItemStack(Items.DIRT, 5), ItemStack.EMPTY, new ItemStack(Items.TNT, 2), new ItemStack(Items.GOLD_NUGGET, 9));
        ItemStack cannon = ArmCannon.installed(player);
        helper.assertTrue(ArmCannon.magazine(cannon).get(0).isEmpty(), "dirt is not ammo");
        helper.assertValueEqual(ArmCannon.fire(player), ArmCannon.Shot.EMPTY, "slot 0 is empty");
        ArmWeapon.cycle(player);
        helper.assertValueEqual(ArmCannon.selected(cannon), 2, "skips the empty slot to the TNT");
        ArmWeapon.cycle(player);
        helper.assertValueEqual(ArmCannon.selected(cannon), 3, "then the nuggets");
        ArmWeapon.cycle(player);
        helper.assertValueEqual(ArmCannon.selected(cannon), 2, "and wraps around");
        helper.assertTrue(cannon.has(ModDataComponents.ARM_CANNON_MAGAZINE.get()), "the magazine lives on the implant");
        cleanUp(player);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armCannonNeedsTheImplant(GameTestHelper helper) {
        @SuppressWarnings("removal")
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        helper.assertValueEqual(ArmCannon.fire(player), ArmCannon.Shot.NOT_INSTALLED, "no cannon");
        cleanUp(player);
        helper.succeed();
    }
}
