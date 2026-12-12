package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.BodySlot;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager.InstallResult;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * In-game tests. Run with {@code ./gradlew runGameTestServer}.
 */
@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CyberwareGameTests {
    private CyberwareGameTests() {}

    @SuppressWarnings("removal")
    private static void withPlayer(GameTestHelper helper, Consumer<ServerPlayer> test) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            test.accept(player);
            helper.succeed();
        } finally {
            player.getServer().getPlayerList().remove(player);
        }
    }

    private static ItemStack stack(ItemLike item) {
        return new ItemStack(item);
    }

    @GameTest(template = "empty")
    public static void generatorChargesBattery(GameTestHelper helper) {
        withPlayer(helper, player -> {
            helper.assertValueEqual(CyberwareManager.install(player, stack(ModItems.INTERNAL_BATTERY.get())), InstallResult.SUCCESS, "battery install");
            helper.assertValueEqual(CyberwareManager.install(player, stack(ModItems.METABOLIC_GENERATOR.get())), InstallResult.SUCCESS, "generator install");

            for (int i = 0; i < 3; i++) CyberwareManager.tickSecond(player);

            CyberwareData data = CyberwareManager.data(player);
            helper.assertValueEqual(data.storedEnergy(), 12, "stored energy after 3 seconds");
            helper.assertValueEqual(data.energyCapacity(), 2000, "capacity");
            helper.assertValueEqual(data.humanity(), 93, "humanity");
        });
    }

    @GameTest(template = "empty")
    public static void unpoweredImplantGivesNoBonus(GameTestHelper helper) {
        withPlayer(helper, player -> {
            double baseSpeed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);

            CyberwareManager.install(player, stack(ModItems.MYOMER_MUSCLE.get()));
            helper.assertTrue(!CyberwareManager.data(player).powered()[0], "myomer should be unpowered with no energy source");
            helper.assertValueEqual(player.getAttributeValue(Attributes.MOVEMENT_SPEED), baseSpeed, "speed without power");

            CyberwareManager.install(player, stack(ModItems.METABOLIC_GENERATOR.get()));
            helper.assertTrue(player.getAttributeValue(Attributes.MOVEMENT_SPEED) > baseSpeed, "speed should rise once powered");
        });
    }

    @GameTest(template = "empty")
    public static void bonelacingStacksUpToLimit(GameTestHelper helper) {
        withPlayer(helper, player -> {
            for (int i = 0; i < 3; i++) {
                helper.assertValueEqual(CyberwareManager.install(player, stack(ModItems.BONELACING.get())), InstallResult.SUCCESS, "bonelacing " + i);
            }
            helper.assertValueEqual(CyberwareManager.install(player, stack(ModItems.BONELACING.get())), InstallResult.LIMIT_REACHED, "fourth bonelacing");
            helper.assertValueEqual(player.getMaxHealth(), 32.0f, "max health with 3 bonelacing");

            CyberwareManager.Removal removal = CyberwareManager.remove(player, BodySlot.BONE, 0);
            helper.assertValueEqual(removal.result(), CyberwareManager.RemoveResult.SUCCESS, "removal");
            helper.assertValueEqual(player.getMaxHealth(), 28.0f, "max health after removing one");

            CyberwareManager.clear(player);
            helper.assertValueEqual(player.getMaxHealth(), 20.0f, "max health after clearing");
        });
    }

    @GameTest(template = "empty")
    public static void nonImplantIsRejected(GameTestHelper helper) {
        withPlayer(helper, player -> helper.assertValueEqual(
                CyberwareManager.install(player, stack(Items.DIRT)), InstallResult.NOT_AN_IMPLANT, "dirt install"));
    }

    @GameTest(template = "empty")
    public static void lowHumanityCausesPsychosis(GameTestHelper helper) {
        int previous = RipperdocConfig.MAX_HUMANITY.get();
        RipperdocConfig.MAX_HUMANITY.set(20);
        try {
            withPlayer(helper, player -> {
                CyberwareManager.install(player, stack(ModItems.MYOMER_MUSCLE.get()));
                CyberwareData data = CyberwareManager.data(player);
                helper.assertValueEqual(data.humanity(), 10, "humanity");
                helper.assertValueEqual(data.psychosisLevel(), 2, "psychosis level");
            });
        } finally {
            RipperdocConfig.MAX_HUMANITY.set(previous);
        }
    }

    @GameTest(template = "empty")
    public static void disabledImplantCantBeInstalled(GameTestHelper helper) {
        List<? extends String> previous = RipperdocConfig.DISABLED_IMPLANTS.get();
        RipperdocConfig.DISABLED_IMPLANTS.set(List.of("ripperdoc:myomer_muscle"));
        try {
            withPlayer(helper, player -> helper.assertValueEqual(
                    CyberwareManager.install(player, stack(ModItems.MYOMER_MUSCLE.get())), InstallResult.DISABLED, "disabled install"));
        } finally {
            RipperdocConfig.DISABLED_IMPLANTS.set(previous);
        }
    }

    @GameTest(template = "empty")
    public static void dataSurvivesSaving(GameTestHelper helper) {
        withPlayer(helper, player -> {
            CyberwareManager.install(player, stack(ModItems.INTERNAL_BATTERY.get()));
            CyberwareManager.install(player, stack(ModItems.BONELACING.get()));
            CyberwareManager.data(player).setStoredEnergy(150);

            var ops = player.registryAccess().createSerializationContext(NbtOps.INSTANCE);
            Tag saved = CyberwareData.CODEC.encodeStart(ops, CyberwareManager.data(player)).getOrThrow();
            CyberwareData loaded = CyberwareData.CODEC.parse(ops, saved).getOrThrow();

            helper.assertValueEqual(loaded.storedEnergy(), 150, "stored energy");
            helper.assertValueEqual(loaded.entries().size(), 2, "implant count");
            helper.assertTrue(loaded.get(BodySlot.BONE).get(0).is(ModItems.BONELACING.get()), "bonelacing kept");
        });
    }
}
