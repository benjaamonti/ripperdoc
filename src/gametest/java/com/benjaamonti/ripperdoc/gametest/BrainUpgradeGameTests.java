package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager.InstallResult;
import com.benjaamonti.ripperdoc.implant.BrainUpgrades;
import com.benjaamonti.ripperdoc.netrun.Netrunning;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Brain upgrades from Cybernetics: ramdeck, neural processor, kerenzikov, berserk, eye of defender and IDEM. */
@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BrainUpgradeGameTests {
    private BrainUpgradeGameTests() {}

    /** A survival player with a battery, a generator and plenty of energy. */
    @SuppressWarnings("removal")
    private static ServerPlayer powered(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        CyberwareManager.install(player, new ItemStack(ModItems.INTERNAL_BATTERY.get()));
        CyberwareManager.install(player, new ItemStack(ModItems.METABOLIC_GENERATOR.get()));
        CyberwareManager.data(player).setStoredEnergy(1000);
        CyberwareManager.refresh(player);
        return player;
    }

    private static InstallResult install(ServerPlayer player, Supplier<? extends Item> item) {
        InstallResult result = CyberwareManager.install(player, new ItemStack(item.get()));
        CyberwareManager.refresh(player);
        return result;
    }

    private static void cleanUp(ServerPlayer... players) {
        for (ServerPlayer player : players) player.level().getServer().getPlayerList().remove(player);
    }

    private static DamageSource attackBy(GameTestHelper helper, ServerPlayer player) {
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(0, 1, 0));
        zombie.setNoAi(true);
        return player.damageSources().mobAttack(zombie);
    }

    @GameTest(template = "empty")
    public static void ramdecksAndNeuralProcessorAddRam(GameTestHelper helper) {
        ServerPlayer player = powered(helper);
        helper.assertValueEqual(install(player, ModItems.RAMDECK), InstallResult.MISSING_REQUIREMENT, "a ramdeck needs a cyberdeck");
        install(player, ModItems.CYBERDECK);
        helper.assertValueEqual(Netrunning.maxRam(player), Netrunning.maxRam(), "a plain deck");
        for (int i = 0; i < 3; i++) helper.assertValueEqual(install(player, ModItems.RAMDECK), InstallResult.SUCCESS, "ramdeck " + (i + 1));
        helper.assertValueEqual(install(player, ModItems.RAMDECK), InstallResult.LIMIT_REACHED, "three ramdecks at most");
        helper.assertValueEqual(Netrunning.maxRam(player), Netrunning.maxRam() + 3 * Netrunning.RAMDECK_RAM, "three ramdecks");
        helper.assertValueEqual(install(player, ModItems.NEURAL_PROCESSOR), InstallResult.SUCCESS, "neural processor");
        int max = Netrunning.maxRam() + 3 * Netrunning.RAMDECK_RAM + Netrunning.NEURAL_PROCESSOR_RAM;
        helper.assertValueEqual(Netrunning.maxRam(player), max, "with the processor");
        helper.assertValueEqual(Netrunning.ram(player), max, "a fresh deck is full");
        Netrunning.setRam(player, 3);
        helper.assertValueEqual(Netrunning.ram(player), 3, "RAM spent");
        cleanUp(player);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void neuralProcessorSpeedsSwingsAndLearning(GameTestHelper helper) {
        ServerPlayer player = powered(helper);
        player.removeAllEffects();
        double before = player.getAttributeValue(Attributes.ATTACK_SPEED);
        helper.assertValueEqual(install(player, ModItems.NEURAL_PROCESSOR), InstallResult.SUCCESS, "neural processor");
        player.removeAllEffects();
        helper.assertTrue(Math.abs(player.getAttributeValue(Attributes.ATTACK_SPEED) - before - 0.5) < 1.0e-6, "faster swings");

        helper.assertValueEqual(BrainUpgrades.boosted(10, 0.9), 15, "half again");
        helper.assertValueEqual(BrainUpgrades.boosted(1, 0.4), 2, "a half rounds up on a low roll");
        helper.assertValueEqual(BrainUpgrades.boosted(1, 0.6), 1, "and down on a high one");

        PlayerXpEvent.XpChange command = new PlayerXpEvent.XpChange(player, 10);
        BrainUpgrades.onXpChange(command);
        helper.assertValueEqual(command.getAmount(), 10, "experience that isn't from an orb");

        ExperienceOrb orb = new ExperienceOrb(player.level(), player.getX(), player.getY(), player.getZ(), 10);
        BrainUpgrades.onPickupXp(new PlayerXpEvent.PickupXp(player, orb));
        PlayerXpEvent.XpChange picked = new PlayerXpEvent.XpChange(player, 10);
        BrainUpgrades.onXpChange(picked);
        helper.assertValueEqual(picked.getAmount(), 15, "an orb is worth more");
        cleanUp(player);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void kerenzikovSidestepsAndClashesWithBerserk(GameTestHelper helper) {
        ServerPlayer player = powered(helper);
        Vec3 feet = helper.absoluteVec(new Vec3(0.5, 1, 0.5));
        player.moveTo(feet.x + 2, feet.y, feet.z, 0, 0);
        DamageSource attack = attackBy(helper, player);
        helper.assertFalse(BrainUpgrades.kerenzikov(player, attack, 0f), "no implant, no dodge");
        helper.assertValueEqual(install(player, ModItems.KERENZIKOV), InstallResult.SUCCESS, "kerenzikov");
        helper.assertValueEqual(install(player, ModItems.BERSERK), InstallResult.INCOMPATIBLE, "berserk clashes");

        helper.assertFalse(BrainUpgrades.kerenzikov(player, attack, 0.9f), "the reflexes don't always fire");
        player.setDeltaMovement(Vec3.ZERO);
        helper.assertTrue(BrainUpgrades.kerenzikov(player, attack, 0f), "a sidestep");
        Vec3 push = player.getDeltaMovement();
        helper.assertTrue(Math.hypot(push.x, push.z) > 0.5, "dashed aside, moving " + push);
        helper.assertFalse(BrainUpgrades.kerenzikov(player, attack, 0f), "not again straight away");
        helper.assertFalse(BrainUpgrades.isAvoidable(player.damageSources().fall()), "falls can't be sidestepped");
        cleanUp(player);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void berserkRagesWhenBadlyHurt(GameTestHelper helper) {
        ServerPlayer player = powered(helper);
        helper.assertValueEqual(install(player, ModItems.BERSERK), InstallResult.SUCCESS, "berserk");
        player.removeAllEffects();
        player.setHealth(10);
        helper.assertFalse(BrainUpgrades.berserk(player), "half health isn't bad enough");
        player.setHealth(4);
        helper.assertTrue(BrainUpgrades.berserk(player), "a quarter health is");
        helper.assertTrue(BrainUpgrades.isRaging(player), "raging");
        var strength = player.getEffect(MobEffects.DAMAGE_BOOST);
        helper.assertTrue(strength != null && strength.getAmplifier() == 1, "Strength II");
        helper.assertTrue(player.hasEffect(MobEffects.MOVEMENT_SPEED), "Speed");
        helper.assertFalse(BrainUpgrades.berserk(player), "it needs time to recover");

        int energy = CyberwareManager.data(player).storedEnergy();
        BrainUpgrades.berserkTick(player, ItemStack.EMPTY, true);
        helper.assertValueEqual(CyberwareManager.data(player).storedEnergy(), energy - BrainUpgrades.BERSERK_ENERGY, "a rage burns energy");
        CyberwareManager.data(player).setStoredEnergy(0);
        BrainUpgrades.berserkTick(player, ItemStack.EMPTY, true);
        helper.assertFalse(BrainUpgrades.isRaging(player), "out of energy, the rage ends");
        helper.assertFalse(player.hasEffect(MobEffects.DAMAGE_BOOST), "and so does the strength");
        cleanUp(player);
        helper.succeed();
    }

    @GameTest(template = "shaft")
    public static void eyeOfDefenderBlinksAwayAndRespectsJammers(GameTestHelper helper) {
        ServerPlayer player = powered(helper);
        Vec3 feet = helper.absoluteVec(new Vec3(1.5, 1, 1.5));
        player.moveTo(feet.x, feet.y, feet.z, 0, 0);
        helper.assertFalse(BrainUpgrades.blinkAway(player), "no implant, no blink");
        helper.assertValueEqual(install(player, ModItems.EYE_OF_DEFENDER), InstallResult.SUCCESS, "eye of defender");
        helper.assertTrue(BrainUpgrades.blinkAway(player), "blinked");
        helper.assertTrue(player.position().distanceTo(feet) > 1, "somewhere else now");
        helper.assertFalse(BrainUpgrades.blinkAway(player), "a moment to recover");

        ServerPlayer jammer = powered(helper);
        jammer.moveTo(player.getX(), player.getY(), player.getZ(), 0, 0);
        install(jammer, ModItems.ENDER_JAMMER);
        player.getPersistentData().remove(Ripperdoc.MOD_ID + "_brain");
        Vec3 before = player.position();
        helper.assertFalse(BrainUpgrades.blinkAway(player), "an ender jammer stops the blink");
        helper.assertTrue(player.position().equals(before), "still in place");
        cleanUp(player, jammer);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void idemShiftsToTheNetherAndBack(GameTestHelper helper) {
        ServerPlayer player = powered(helper);
        Vec3 feet = helper.absoluteVec(new Vec3(0.5, 1, 0.5));
        player.moveTo(feet.x, feet.y, feet.z, 0, 0);
        DamageSource attack = attackBy(helper, player);
        helper.assertValueEqual(BrainUpgrades.idem(player, attack), BrainUpgrades.IdemResult.NOT_ACTIVE, "no implant");
        helper.assertValueEqual(install(player, ModItems.IDEM), InstallResult.SUCCESS, "IDEM");
        helper.assertValueEqual(BrainUpgrades.idem(player, player.damageSources().genericKill()), BrainUpgrades.IdemResult.UNAVOIDABLE,
                "nothing escapes /kill");
        helper.assertValueEqual(BrainUpgrades.destination(Level.NETHER), Level.OVERWORLD, "the Nether sends you home");

        int energy = CyberwareManager.data(player).storedEnergy();
        helper.assertValueEqual(BrainUpgrades.idem(player, attack), BrainUpgrades.IdemResult.SHIFTED, "shifted out");
        helper.assertValueEqual(player.level().dimension(), Level.NETHER, "in the Nether");
        helper.assertTrue(BrainUpgrades.canStand(player.level(), player.blockPosition()), "somewhere to stand");
        helper.assertValueEqual(CyberwareManager.data(player).storedEnergy(), energy - BrainUpgrades.IDEM_ENERGY, "it cost energy");
        helper.assertValueEqual(BrainUpgrades.ticksUntilReturn(player), BrainUpgrades.IDEM_RETURN, "the way back is set");
        helper.assertValueEqual(BrainUpgrades.idem(player, attack), BrainUpgrades.IdemResult.ALREADY_OUT, "one trip at a time");

        BrainUpgrades.bringBack(player);
        helper.assertValueEqual(player.level().dimension(), Level.OVERWORLD, "home again");
        helper.assertTrue(player.position().distanceTo(feet) < 0.01, "right where it started, at " + player.position());
        helper.assertValueEqual(BrainUpgrades.idem(player, attack), BrainUpgrades.IdemResult.COOLDOWN, "it needs time to recover");
        cleanUp(player);
        helper.succeed();
    }
}
