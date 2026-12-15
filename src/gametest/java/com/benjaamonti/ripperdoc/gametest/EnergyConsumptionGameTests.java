package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager.InstallResult;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.implant.PowerSources;
import com.benjaamonti.ripperdoc.implant.QuickCharge;
import com.benjaamonti.ripperdoc.item.ChargeCapsuleItem;
import com.benjaamonti.ripperdoc.mixin.FoodDataAccessor;
import com.benjaamonti.ripperdoc.registry.ModDataComponents;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** How the body's power is spent and got back: what the generators charge for it, and the quick ways to recharge. */
@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EnergyConsumptionGameTests {
    private EnergyConsumptionGameTests() {}

    private static void withSurvivor(GameTestHelper helper, Consumer<ServerPlayer> test) {
        ServerPlayer player = TestPlayers.survivor(helper);
        try {
            test.accept(player);
            helper.succeed();
        } finally {
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
    }

    private static void install(GameTestHelper helper, ServerPlayer player, ItemLike item) {
        InstallResult result = CyberwareManager.install(player, new ItemStack(item), true).result();
        helper.assertValueEqual(result, InstallResult.SUCCESS, "installing " + item.asItem());
    }

    private static void feed(ServerPlayer player) {
        FoodData food = player.getFoodData();
        food.setFoodLevel(20);
        food.setSaturation(0);
        ((FoodDataAccessor) food).ripperdoc$setExhaustion(0);
    }

    /** Food points and saturation together, with the exhaustion that's on its way to eat into them. */
    private static float hunger(ServerPlayer player) {
        FoodData food = player.getFoodData();
        return food.getFoodLevel() + food.getSaturationLevel() - ((FoodDataAccessor) food).ripperdoc$getExhaustion() / 4.0f;
    }

    @GameTest(template = "empty")
    public static void metabolicGeneratorBurnsNoFoodForPowerNobodyUses(GameTestHelper helper) {
        withSurvivor(helper, player -> {
            install(helper, player, ModItems.METABOLIC_GENERATOR.get());
            CyberwareManager.refresh(player);
            feed(player);
            for (int i = 0; i < 120; i++) CyberwareManager.tickSecond(player);
            helper.assertValueEqual(hunger(player), 20.0f, "two minutes with nothing to power eat no food");
        });
    }

    @GameTest(template = "empty")
    public static void metabolicGeneratorBurnsNoFoodWithAFullBatteryAndNothingToPower(GameTestHelper helper) {
        withSurvivor(helper, player -> {
            install(helper, player, ModItems.INTERNAL_BATTERY.get());
            install(helper, player, ModItems.METABOLIC_GENERATOR.get());
            CyberwareManager.refresh(player);
            CyberwareManager.data(player).setStoredEnergy(CyberwareManager.data(player).energyCapacity());
            feed(player);
            for (int i = 0; i < 120; i++) CyberwareManager.tickSecond(player);
            helper.assertValueEqual(hunger(player), 20.0f, "a full battery and nothing to power eat no food");
        });
    }

    @GameTest(template = "empty")
    public static void metabolicGeneratorBurnsFoodForWhatTheBodyUses(GameTestHelper helper) {
        withSurvivor(helper, player -> {
            install(helper, player, ModItems.INTERNAL_BATTERY.get());
            install(helper, player, ModItems.METABOLIC_GENERATOR.get());
            install(helper, player, ModItems.THREAT_MATRIX.get());
            install(helper, player, ModItems.CYBEREYES.get());
            CyberwareManager.refresh(player);
            CyberwareManager.data(player).setStoredEnergy(CyberwareManager.data(player).energyCapacity());
            int demand = CyberwareManager.data(player).energyDemand();
            helper.assertTrue(demand > 0, "something to power");
            feed(player);
            int seconds = 600;
            int before = CyberwareManager.data(player).storedEnergy();
            for (int i = 0; i < seconds; i++) CyberwareManager.tickSecond(player);
            int fromBattery = before - CyberwareManager.data(player).storedEnergy();
            float eaten = 20.0f - hunger(player);
            float expected = (float) (demand * seconds - fromBattery) / com.benjaamonti.ripperdoc.implant.ImplantTickers.METABOLIC_ENERGY_PER_FOOD;
            helper.assertTrue(Math.abs(eaten - expected) <= 0.05f,
                    "food eaten " + eaten + " should match the energy used, " + expected);
        });
    }

    @GameTest(template = "empty")
    public static void jammedReactorBurnsNoFuel(GameTestHelper helper) {
        withSurvivor(helper, player -> {
            install(helper, player, ModItems.INTERNAL_BATTERY.get());
            install(helper, player, ModItems.INTERNAL_REACTOR.get());
            ItemStack reactor = PowerSources.installedReactor(player);
            reactor.set(ModDataComponents.JAMMED.get(), 30);
            CyberwareManager.refresh(player);
            CyberwareManager.data(player).setStoredEnergy(0);
            int fuel = PowerSources.fuel(reactor);
            CyberwareManager.tickSecond(player);
            helper.assertValueEqual(CyberwareManager.data(player).storedEnergy(), 0, "a jammed reactor gives nothing");
            helper.assertValueEqual(PowerSources.fuel(PowerSources.installedReactor(player)), fuel, "and burns nothing");
        });
    }

    @GameTest(template = "empty")
    public static void chargeCapsuleTopsUpTheBattery(GameTestHelper helper) {
        withSurvivor(helper, player -> {
            ItemStack capsules = new ItemStack(ModItems.CHARGE_CAPSULE.get(), 3);
            helper.assertValueEqual(ChargeCapsuleItem.use(player, capsules), 0, "nothing goes in without a battery");
            helper.assertValueEqual(capsules.getCount(), 3, "and the capsule isn't spent");

            install(helper, player, ModItems.INTERNAL_BATTERY.get());
            CyberwareManager.refresh(player);
            CyberwareManager.data(player).setStoredEnergy(0);
            int energy = RipperdocConfig.CHARGE_CAPSULE_ENERGY.getAsInt();
            helper.assertValueEqual(ChargeCapsuleItem.use(player, capsules), energy, "a capsule's worth goes in");
            helper.assertValueEqual(CyberwareManager.data(player).storedEnergy(), energy, "stored");
            helper.assertValueEqual(capsules.getCount(), 2, "one capsule spent");

            int capacity = CyberwareManager.data(player).energyCapacity();
            CyberwareManager.data(player).setStoredEnergy(capacity - 100);
            helper.assertValueEqual(ChargeCapsuleItem.use(player, capsules), 100, "only what fits goes in");
            helper.assertValueEqual(ChargeCapsuleItem.use(player, capsules), 0, "a full battery takes nothing");
            helper.assertValueEqual(capsules.getCount(), 1, "and spends no capsule");
        });
    }

    @GameTest(template = "empty")
    public static void sleepingThroughTheNightFillsTheBattery(GameTestHelper helper) {
        withSurvivor(helper, player -> {
            install(helper, player, ModItems.INTERNAL_BATTERY.get());
            CyberwareManager.refresh(player);
            CyberwareManager.data(player).setStoredEnergy(100);
            int capacity = CyberwareManager.data(player).energyCapacity();
            helper.assertValueEqual(QuickCharge.sleptThroughTheNight(player), capacity - 100, "the night fills what's missing");
            helper.assertValueEqual(CyberwareManager.data(player).storedEnergy(), capacity, "full in the morning");
        });
    }

    @GameTest(template = "empty")
    public static void eatingGivesTheMetabolicGeneratorABurst(GameTestHelper helper) {
        withSurvivor(helper, player -> {
            install(helper, player, ModItems.INTERNAL_BATTERY.get());
            CyberwareManager.refresh(player);
            CyberwareManager.data(player).setStoredEnergy(0);
            helper.assertValueEqual(QuickCharge.ate(player, new ItemStack(Items.COOKED_BEEF)), 0, "no burst without a generator");

            install(helper, player, ModItems.METABOLIC_GENERATOR.get());
            CyberwareManager.refresh(player);
            CyberwareManager.data(player).setStoredEnergy(0);
            int perPoint = RipperdocConfig.ENERGY_PER_FOOD_EATEN.getAsInt();
            helper.assertValueEqual(QuickCharge.ate(player, new ItemStack(Items.COOKED_BEEF)), 8 * perPoint, "a steak is eight food points");
            helper.assertValueEqual(QuickCharge.ate(player, new ItemStack(Items.STICK)), 0, "only food counts");
            helper.assertValueEqual(CyberwareManager.data(player).storedEnergy(), 8 * perPoint, "stored");
        });
    }
}
