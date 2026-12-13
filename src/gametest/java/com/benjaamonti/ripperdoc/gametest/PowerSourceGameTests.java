package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager.InstallResult;
import com.benjaamonti.ripperdoc.forge.IridiumForge;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.implant.PowerSources;
import com.benjaamonti.ripperdoc.implant.PowerSources.Refuel;
import com.benjaamonti.ripperdoc.machine.ChargerBlockEntity;
import com.benjaamonti.ripperdoc.machine.CombustionGeneratorBlock;
import com.benjaamonti.ripperdoc.machine.CombustionGeneratorBlockEntity;
import com.benjaamonti.ripperdoc.registry.ModBlocks;
import com.benjaamonti.ripperdoc.registry.ModDamageTypes;
import com.benjaamonti.ripperdoc.registry.ModEffects;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The internal reactor, the iridium arterial turbine and the combustion generator. */
@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PowerSourceGameTests {
    private PowerSourceGameTests() {}

    /** A player that takes damage and spends energy like a real one, removed once the test is over. */
    private static void withSurvivor(GameTestHelper helper, Consumer<ServerPlayer> test) {
        ServerPlayer player = TestPlayers.survivor(helper);
        try {
            test.accept(player);
            helper.succeed();
        } finally {
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
    }

    private static ItemStack stack(ItemLike item) {
        return new ItemStack(item);
    }

    private static void install(GameTestHelper helper, ServerPlayer player, ItemLike item) {
        InstallResult result = CyberwareManager.install(player, stack(item), true).result();
        helper.assertValueEqual(result, InstallResult.SUCCESS, "installing " + item.asItem());
        CyberwareManager.refresh(player);
    }

    /** A body with a battery and a reactor, its battery half full. */
    private static ItemStack withReactor(GameTestHelper helper, ServerPlayer player) {
        install(helper, player, ModItems.INTERNAL_BATTERY.get());
        install(helper, player, ModItems.INTERNAL_REACTOR.get());
        CyberwareManager.data(player).setStoredEnergy(500);
        player.removeAllEffects();
        ItemStack reactor = PowerSources.installedReactor(player);
        helper.assertFalse(reactor.isEmpty(), "the reactor is installed");
        return reactor;
    }

    // ---- Internal reactor ----

    @GameTest(template = "empty")
    public static void reactorBurnsOnlyTheEnergyTheBodyTakes(GameTestHelper helper) {
        withSurvivor(helper, player -> {
            ItemStack reactor = withReactor(helper, player);
            int output = RipperdocConfig.get(RipperdocConfig.REACTOR_OUTPUT);
            helper.assertValueEqual(PowerSources.fuel(reactor), PowerSources.cellEnergy(), "a new reactor holds one cell");
            helper.assertValueEqual(PowerSources.reactor(player, reactor), output, "full output while fueled");

            int capacity = CyberwareManager.data(player).energyCapacity();
            CyberwareManager.data(player).setStoredEnergy(capacity);
            CyberwareManager.tickSecond(player);
            helper.assertValueEqual(PowerSources.fuel(PowerSources.installedReactor(player)), PowerSources.cellEnergy(),
                    "a full battery and nothing to run burns nothing");

            CyberwareManager.data(player).setStoredEnergy(0);
            CyberwareManager.tickSecond(player);
            int taken = Math.min(output, capacity);
            helper.assertValueEqual(CyberwareManager.data(player).storedEnergy(), taken, "the reactor filled the battery");
            helper.assertValueEqual(PowerSources.fuel(PowerSources.installedReactor(player)), PowerSources.cellEnergy() - taken,
                    "and burned exactly that");
        });
    }

    @GameTest(template = "empty")
    public static void spentReactorStopsAndPoisons(GameTestHelper helper) {
        withSurvivor(helper, player -> {
            ItemStack reactor = withReactor(helper, player);
            CyberwareManager.data(player).setStoredEnergy(0);
            PowerSources.setFuel(reactor, 1);
            CyberwareManager.tickSecond(player);
            reactor = PowerSources.installedReactor(player);
            helper.assertValueEqual(PowerSources.fuel(reactor), 0, "the last of the cell burned");
            helper.assertValueEqual(PowerSources.reactor(player, reactor), 0, "no output once spent");

            CyberwareManager.tickSecond(player);
            helper.assertTrue(player.hasEffect(ModEffects.IRIDIUM_POISONING), "a spent cell poisons the body");
            helper.assertFalse(player.hasEffect(MobEffects.WITHER), "with the mod's own poisoning, not wither");
            helper.assertValueEqual(player.getEffect(ModEffects.IRIDIUM_POISONING).getAmplifier(), PowerSources.POISON_AMPLIFIER,
                    "poisoning level");

            helper.assertValueEqual(PowerSources.refuel(player), Refuel.DONE, "a fresh cell goes in");
            reactor = PowerSources.installedReactor(player);
            helper.assertValueEqual(PowerSources.fuel(reactor), PowerSources.cellEnergy(), "one cell of fuel");
            helper.assertFalse(player.hasEffect(ModEffects.IRIDIUM_POISONING), "the fresh cell clears the poisoning");
            helper.assertValueEqual(PowerSources.reactor(player, reactor), RipperdocConfig.get(RipperdocConfig.REACTOR_OUTPUT),
                    "running again");
        });
    }

    @GameTest(template = "empty")
    public static void iridiumPoisoningHurts(GameTestHelper helper) {
        withSurvivor(helper, player -> {
            player.removeAllEffects();
            player.setHealth(player.getMaxHealth());
            // Hungry enough not to heal back, or a full stomach can undo the hit on the same tick.
            player.getFoodData().setFoodLevel(17);
            player.addEffect(new MobEffectInstance(ModEffects.IRIDIUM_POISONING, 200, PowerSources.POISON_AMPLIFIER));
            for (int i = 0; i < 25; i++) {
                player.invulnerableTime = 0;
                player.doTick();
            }
            helper.assertTrue(player.getHealth() < player.getMaxHealth(), "the poisoning hurts");
            helper.assertTrue(player.getLastDamageSource() != null
                    && player.getLastDamageSource().is(ModDamageTypes.IRIDIUM_POISONING), "as its own damage");
        });
    }

    @GameTest(template = "empty")
    public static void reactorHoldsALimitedNumberOfCells(GameTestHelper helper) {
        withSurvivor(helper, player -> {
            helper.assertValueEqual(PowerSources.refuel(player), Refuel.NO_REACTOR, "nothing to load without a reactor");
            withReactor(helper, player);
            int held = RipperdocConfig.get(RipperdocConfig.REACTOR_CELLS_HELD);
            for (int i = 1; i < held; i++) helper.assertValueEqual(PowerSources.refuel(player), Refuel.DONE, "cell " + (i + 1));
            helper.assertValueEqual(PowerSources.fuel(PowerSources.installedReactor(player)), PowerSources.maxFuel(), "full");
            helper.assertValueEqual(PowerSources.refuel(player), Refuel.FULL, "no room for another cell");
        });
    }

    @GameTest(template = "empty")
    public static void borgReactorNeedsNoCells(GameTestHelper helper) {
        withSurvivor(helper, player -> {
            ItemStack reactor = withReactor(helper, player);
            CyberwareManager.data(player).setBorg(true);
            PowerSources.setFuel(reactor, 0);
            helper.assertValueEqual(PowerSources.reactor(player, reactor), RipperdocConfig.get(RipperdocConfig.REACTOR_OUTPUT),
                    "a borg's reactor runs with no fuel");
            for (int i = 0; i < 3; i++) CyberwareManager.tickSecond(player);
            helper.assertFalse(player.hasEffect(ModEffects.IRIDIUM_POISONING), "and never poisons it");
            helper.assertValueEqual(PowerSources.fuel(PowerSources.installedReactor(player)), 0, "nothing burned");
            helper.assertValueEqual(PowerSources.refuel(player), Refuel.NOT_NEEDED, "cells are no use to a borg");
        });
    }

    @GameTest(template = "empty")
    public static void reactorReplacesTheMetabolicGenerator(GameTestHelper helper) {
        withSurvivor(helper, player -> {
            install(helper, player, ModItems.METABOLIC_GENERATOR.get());
            helper.assertValueEqual(CyberwareManager.install(player, stack(ModItems.INTERNAL_REACTOR.get()), true).result(),
                    InstallResult.INCOMPATIBLE, "one or the other");
        });
    }

    @GameTest(template = "empty")
    public static void forgeBuildsTheIridiumPowerParts(GameTestHelper helper) {
        ItemStack ingot = stack(ModItems.IRIDIUM_INGOT.get());
        ItemStack block = stack(ModBlocks.IRIDIUM_BLOCK_ITEM.get());
        ItemStack metabolic = stack(ModItems.METABOLIC_GENERATOR.get());
        helper.assertTrue(IridiumForge.result(metabolic, block).is(ModItems.INTERNAL_REACTOR.get()),
                "a metabolic generator and an iridium block make a reactor");
        helper.assertTrue(IridiumForge.result(metabolic, ingot).isEmpty(), "an ingot isn't enough for a reactor");
        helper.assertTrue(IridiumForge.result(stack(ModItems.ARTERIAL_TURBINE.get()), ingot).is(ModItems.IRIDIUM_ARTERIAL_TURBINE.get()),
                "a turbine and an ingot make the iridium turbine");
        helper.assertTrue(IridiumForge.result(stack(ModItems.ARTERIAL_TURBINE.get()), block).isEmpty(), "the turbine takes an ingot");
        helper.assertTrue(IridiumForge.isIridiumPart(ModItems.INTERNAL_REACTOR.get()), "the reactor counts as iridium");
        helper.succeed();
    }

    // ---- Iridium arterial turbine ----

    @GameTest(template = "empty")
    public static void iridiumTurbineOnlyWorksWhileYouDo(GameTestHelper helper) {
        withSurvivor(helper, player -> {
            install(helper, player, ModItems.INTERNAL_BATTERY.get());
            for (int i = 0; i < 3; i++) install(helper, player, ModItems.IRIDIUM_ARTERIAL_TURBINE.get());
            helper.assertValueEqual(CyberwareManager.install(player, stack(ModItems.IRIDIUM_ARTERIAL_TURBINE.get()), true).result(),
                    InstallResult.LIMIT_REACHED, "three at most");
            ItemStack turbine = stack(ModItems.IRIDIUM_ARTERIAL_TURBINE.get());
            Implants.state(player).lastCombatTime = Long.MIN_VALUE / 2;
            Implants.state(player).lastJumpTime = Long.MIN_VALUE / 2;
            player.setDeltaMovement(Vec3.ZERO);
            player.setSprinting(false);
            helper.assertValueEqual(PowerSources.iridiumTurbine(player, turbine), 0, "nothing standing still");
            player.setDeltaMovement(0.2, 0, 0);
            helper.assertValueEqual(PowerSources.iridiumTurbine(player, turbine), PowerSources.IRIDIUM_TURBINE_WALK, "walking");
            player.setSprinting(true);
            helper.assertValueEqual(PowerSources.iridiumTurbine(player, turbine), PowerSources.IRIDIUM_TURBINE_EXERTION, "running");

            player.setSprinting(false);
            player.setDeltaMovement(Vec3.ZERO);
            player.hurt(player.damageSources().fall(), 1.0f);
            helper.assertValueEqual(PowerSources.iridiumTurbine(player, turbine), 0, "a fall isn't a fight");
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().mobAttack(helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 2, 1))), 1.0f);
            helper.assertValueEqual(PowerSources.iridiumTurbine(player, turbine), PowerSources.IRIDIUM_TURBINE_COMBAT, "fighting");
            helper.assertValueEqual(CyberwareManager.install(player, stack(ModItems.ARTERIAL_TURBINE.get()), true).result(),
                    InstallResult.INCOMPATIBLE, "doesn't mix with the plain turbine");
            helper.killAllEntities();
        });
    }

    // ---- Combustion generator ----

    private static CombustionGeneratorBlockEntity generator(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, ModBlocks.COMBUSTION_GENERATOR.get());
        //? if >=26.3 {
        /*return helper.getBlockEntity(pos, CombustionGeneratorBlockEntity.class);
        *///?} else {
        return helper.getBlockEntity(pos);
        //?}
    }

    @GameTest(template = "empty")
    public static void generatorBurnsCoal(GameTestHelper helper) {
        CombustionGeneratorBlockEntity generator = generator(helper, new BlockPos(1, 1, 1));
        generator.items().setStackInSlot(CombustionGeneratorBlockEntity.FUEL, new ItemStack(Items.COAL, 2));
        generator.serverTick();
        helper.assertTrue(generator.isBurning(), "burning");
        helper.assertValueEqual(generator.items().getStackInSlot(CombustionGeneratorBlockEntity.FUEL).getCount(), 1, "one coal taken");
        helper.assertValueEqual(generator.energy().getEnergyStored(), CombustionGeneratorBlockEntity.perTick(), "energy made");
        helper.assertTrue(helper.getBlockState(new BlockPos(1, 1, 1)).getValue(CombustionGeneratorBlock.LIT), "the block lights up");
        helper.assertFalse(generator.energy().canReceive(), "it can't be charged from outside");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void generatorLeavesTheBucketFromLava(GameTestHelper helper) {
        CombustionGeneratorBlockEntity generator = generator(helper, new BlockPos(1, 1, 1));
        generator.items().setStackInSlot(CombustionGeneratorBlockEntity.FUEL, new ItemStack(Items.LAVA_BUCKET));
        generator.serverTick();
        helper.assertTrue(generator.isBurning(), "lava burns");
        helper.assertTrue(generator.items().getStackInSlot(CombustionGeneratorBlockEntity.FUEL).is(Items.BUCKET), "the bucket stays");
        helper.assertTrue(generator.automation().extractItem(CombustionGeneratorBlockEntity.FUEL, 1, true).is(Items.BUCKET),
                "a hopper can take the bucket out");

        generator.items().setStackInSlot(CombustionGeneratorBlockEntity.FUEL, new ItemStack(Items.COAL));
        helper.assertTrue(generator.automation().extractItem(CombustionGeneratorBlockEntity.FUEL, 1, true).isEmpty(),
                "but not the fuel");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void generatorFeedsAnAdjacentCharger(GameTestHelper helper) {
        CombustionGeneratorBlockEntity generator = generator(helper, new BlockPos(1, 1, 1));
        helper.setBlock(new BlockPos(2, 1, 1), ModBlocks.CHARGER.get());
        //? if >=26.3 {
        /*ChargerBlockEntity charger = helper.getBlockEntity(new BlockPos(2, 1, 1), ChargerBlockEntity.class);
        *///?} else {
        ChargerBlockEntity charger = helper.getBlockEntity(new BlockPos(2, 1, 1));
        //?}
        generator.items().setStackInSlot(CombustionGeneratorBlockEntity.FUEL, new ItemStack(Items.COAL));
        int ticks = 10;
        for (int i = 0; i < ticks; i++) generator.serverTick();
        helper.assertValueEqual(charger.energy().getEnergyStored(), ticks * CombustionGeneratorBlockEntity.perTick(),
                "everything made went into the charger");
        helper.assertValueEqual(generator.energy().getEnergyStored(), 0, "nothing left over");
        helper.succeed();
    }
}
