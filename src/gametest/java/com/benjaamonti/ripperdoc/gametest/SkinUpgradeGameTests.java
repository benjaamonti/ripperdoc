package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager.InstallResult;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.implant.SkinUpgrades;
import com.benjaamonti.ripperdoc.registry.ModDamageTypes;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Skin and muscle upgrades from Cybernetics. */
@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SkinUpgradeGameTests {
    private SkinUpgradeGameTests() {}

    @SuppressWarnings("removal")
    private static ServerPlayer powered(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        CyberwareManager.install(player, new ItemStack(ModItems.INTERNAL_BATTERY.get()));
        CyberwareManager.install(player, new ItemStack(ModItems.METABOLIC_GENERATOR.get()));
        CyberwareManager.data(player).setStoredEnergy(1000);
        CyberwareManager.refresh(player);
        player.removeAllEffects();
        return player;
    }

    private static InstallResult install(ServerPlayer player, ItemStack stack) {
        InstallResult result = CyberwareManager.install(player, stack, true).result();
        CyberwareManager.refresh(player);
        player.removeAllEffects();
        return result;
    }

    private static InstallResult install(ServerPlayer player, Supplier<? extends Item> item) {
        return install(player, new ItemStack(item.get()));
    }

    private static void cleanUp(ServerPlayer... players) {
        for (ServerPlayer player : players) player.level().getServer().getPlayerList().remove(player);
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 1.0e-4;
    }

    @GameTest(template = "empty")
    public static void arterialTurbineWorksHarderWhenYouDo(GameTestHelper helper) {
        ServerPlayer player = powered(helper);
        for (int i = 0; i < 3; i++) helper.assertValueEqual(install(player, ModItems.ARTERIAL_TURBINE), InstallResult.SUCCESS, "turbine " + i);
        helper.assertValueEqual(install(player, ModItems.ARTERIAL_TURBINE), InstallResult.LIMIT_REACHED, "three turbines at most");
        ItemStack turbine = new ItemStack(ModItems.ARTERIAL_TURBINE.get());
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtTime = 0;
        helper.assertValueEqual(SkinUpgrades.turbine(player, turbine), SkinUpgrades.TURBINE_STILL, "standing still");
        player.setDeltaMovement(0.2, 0, 0);
        helper.assertValueEqual(SkinUpgrades.turbine(player, turbine), SkinUpgrades.TURBINE_WALK, "walking");
        player.setSprinting(true);
        helper.assertValueEqual(SkinUpgrades.turbine(player, turbine), SkinUpgrades.TURBINE_EXERTION, "sprinting");
        player.hurtTime = 10;
        helper.assertValueEqual(SkinUpgrades.turbine(player, turbine), SkinUpgrades.TURBINE_STRAIN, "hurt");
        cleanUp(player);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chromatophoresHideYouWhileOn(GameTestHelper helper) {
        ServerPlayer player = powered(helper);
        helper.assertValueEqual(install(player, ModItems.SYNTHETIC_CHROMATOPHORES), InstallResult.SUCCESS, "chromatophores");
        ItemStack stack = CyberwareManager.data(player).findInstalled(ModItems.SYNTHETIC_CHROMATOPHORES.get());
        SkinUpgrades.chromatophores(player, stack, false);
        helper.assertFalse(player.hasEffect(MobEffects.INVISIBILITY), "switched off, nothing");
        SkinUpgrades.chromatophores(player, stack, true);
        helper.assertTrue(player.hasEffect(MobEffects.INVISIBILITY), "invisible");
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 2000));
        SkinUpgrades.chromatophores(player, stack, true);
        helper.assertTrue(player.getEffect(MobEffects.INVISIBILITY).getDuration() > 1000, "a potion's longer invisibility stays");
        cleanUp(player);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void faceplateShowsItsName(GameTestHelper helper) {
        ServerPlayer player = powered(helper);
        //? if >=26.3 {
        /*String real = player.getGameProfile().name();
        *///?} else {
        String real = player.getGameProfile().getName();
        //?}
        ItemStack plate = new ItemStack(ModItems.INTERCHANGEABLE_FACEPLATE.get());
        plate.set(DataComponents.CUSTOM_NAME, Component.literal("Johnny"));
        helper.assertValueEqual(install(player, plate), InstallResult.SUCCESS, "faceplate");
        ItemStack installed = CyberwareManager.data(player).findInstalled(ModItems.INTERCHANGEABLE_FACEPLATE.get());
        SkinUpgrades.faceplate(player, installed, true);
        helper.assertValueEqual(player.getDisplayName().getString(), "Johnny", "shown name");
        helper.assertValueEqual(player.getTabListDisplayName().getString(), "Johnny", "player list");

        ImplantItem.setEnabled(installed, false);
        CyberwareManager.refresh(player);
        SkinUpgrades.faceplate(player, installed, false);
        helper.assertValueEqual(player.getDisplayName().getString(), real, "switched off, the real name");

        ImplantItem.setEnabled(installed, true);
        installed.remove(DataComponents.CUSTOM_NAME);
        CyberwareManager.refresh(player);
        SkinUpgrades.faceplate(player, installed, true);
        helper.assertTrue(!player.getDisplayName().getString().equals(real), "an unnamed plate hides the name");
        cleanUp(player);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void platingThreadingTendonsAndGelTakeTheEdgeOff(GameTestHelper helper) {
        ServerPlayer player = powered(helper);
        DamageSource lava = player.damageSources().lava();
        DamageSource lightning = player.damageSources().lightningBolt();
        DamageSource shortCircuit = ModDamageTypes.source(player.level(), ModDamageTypes.SHORT_CIRCUIT);
        DamageSource blast = player.damageSources().explosion(null, null);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(0, 1, 0));
        zombie.setNoAi(true);
        DamageSource bite = player.damageSources().mobAttack(zombie);

        helper.assertTrue(near(SkinUpgrades.reduce(player, lava, 4), 4), "no implants, full damage");
        install(player, ModItems.ISOTHERMAL_PLATING);
        helper.assertTrue(near(SkinUpgrades.reduce(player, lava, 4), 0), "lava can't hurt");
        helper.assertTrue(near(SkinUpgrades.reduce(player, player.damageSources().inFire(), 4), 0), "nor fire");

        install(player, ModItems.EMP_THREADING);
        helper.assertTrue(near(SkinUpgrades.reduce(player, lightning, 10), 5), "lightning halved");
        helper.assertTrue(near(SkinUpgrades.reduce(player, shortCircuit, 6), 3), "short circuits halved");

        install(player, ModItems.BALLISTIC_GEL);
        helper.assertTrue(near(SkinUpgrades.reduce(player, blast, 9), 6), "a third off explosions");

        helper.assertValueEqual(install(player, ModItems.REINFORCED_TENDONS), InstallResult.MISSING_REQUIREMENT, "tendons need myomer");
        install(player, ModItems.MYOMER_MUSCLE);
        helper.assertValueEqual(install(player, ModItems.REINFORCED_TENDONS), InstallResult.SUCCESS, "tendons");
        helper.assertTrue(near(SkinUpgrades.reduce(player, bite, 10), 9), "a tenth off a bite");
        cleanUp(player);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armorPlatingAndGelAddUp(GameTestHelper helper) {
        ServerPlayer player = powered(helper);
        double armor = player.getAttributeValue(Attributes.ARMOR);
        double toughness = player.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        for (int i = 0; i < 3; i++) install(player, ModItems.SUBDERMAL_ARMOR);
        helper.assertTrue(near(player.getAttributeValue(Attributes.ARMOR), armor + 12), "three layers of subdermal armor");
        helper.assertValueEqual(install(player, ModItems.METAL_PLATING), InstallResult.SUCCESS, "metal plating replaces the skin");
        install(player, ModItems.BALLISTIC_GEL);
        helper.assertTrue(near(player.getAttributeValue(Attributes.ARMOR_TOUGHNESS), toughness + 11), "plating and gel toughness");
        cleanUp(player);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void setulesClimbWalls(GameTestHelper helper) {
        ServerPlayer player = powered(helper);
        Vec3 air = helper.absoluteVec(new Vec3(0.5, 6, 0.5));
        player.moveTo(air.x, air.y, air.z, 0, 0);
        player.setOnGround(false);
        player.horizontalCollision = true;
        player.setDeltaMovement(Vec3.ZERO);
        SkinUpgrades.climb(player, true);
        helper.assertTrue(near(player.getDeltaMovement().y, 0), "no setules, no climbing");
        install(player, ModItems.SYNTHETIC_SETULES);
        player.fallDistance = 5;
        SkinUpgrades.climb(player, true);
        helper.assertTrue(near(player.getDeltaMovement().y, SkinUpgrades.CLIMB_SPEED), "up the wall");
        helper.assertTrue(player.fallDistance == 0, "no fall building up");
        player.setDeltaMovement(0, -0.5, 0);
        SkinUpgrades.climb(player, false);
        helper.assertTrue(near(player.getDeltaMovement().y, SkinUpgrades.SLIDE_SPEED), "a slow slide down");
        player.setShiftKeyDown(true);
        SkinUpgrades.climb(player, false);
        helper.assertTrue(near(player.getDeltaMovement().y, 0), "sneaking holds on");
        player.horizontalCollision = false;
        player.setDeltaMovement(0, -0.5, 0);
        SkinUpgrades.climb(player, true);
        helper.assertTrue(near(player.getDeltaMovement().y, -0.5), "nothing to grip in the open");
        cleanUp(player);
        helper.succeed();
    }
}
