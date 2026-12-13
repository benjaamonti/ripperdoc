package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.BodySlot;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager.InstallResult;
import com.benjaamonti.ripperdoc.cyberware.Essential;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.cyberware.Wear;
import com.benjaamonti.ripperdoc.event.DeathRules;
import com.benjaamonti.ripperdoc.item.ExperienceCapsuleItem;
import com.benjaamonti.ripperdoc.registry.ModBlocks;
import com.benjaamonti.ripperdoc.registry.ModItems;
import com.benjaamonti.ripperdoc.surgery.RobosurgeonBlockEntity;
import com.benjaamonti.ripperdoc.surgery.SurgeryChamberBlock;
import com.benjaamonti.ripperdoc.surgery.SurgeryPlan;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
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
            helper.assertValueEqual(data.storedEnergy(), 75, "stored energy after 3 seconds");
            helper.assertValueEqual(data.energyCapacity(), 3000, "capacity");
            helper.assertValueEqual(data.humanity(), 90, "humanity");
        });
    }

    @GameTest(template = "empty")
    public static void unpoweredImplantGivesNoBonus(GameTestHelper helper) {
        withPlayer(helper, player -> {
            double baseSpeed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);

            CyberwareManager.install(player, stack(ModItems.MYOMER_MUSCLE.get()), true);
            helper.assertValueEqual(CyberwareManager.data(player).countActive(ModItems.MYOMER_MUSCLE.get()), 0, "myomer should be unpowered with no energy source");
            helper.assertValueEqual(player.getAttributeValue(Attributes.MOVEMENT_SPEED), baseSpeed, "speed without power");

            CyberwareManager.install(player, stack(ModItems.METABOLIC_GENERATOR.get()));
            helper.assertTrue(player.getAttributeValue(Attributes.MOVEMENT_SPEED) > baseSpeed, "speed should rise once powered");
        });
    }

    @GameTest(template = "empty")
    public static void bonelacingStacksUpToLimit(GameTestHelper helper) {
        withPlayer(helper, player -> {
            for (int i = 0; i < 5; i++) {
                helper.assertValueEqual(CyberwareManager.install(player, stack(ModItems.BONELACING.get())), InstallResult.SUCCESS, "bonelacing " + i);
            }
            helper.assertValueEqual(CyberwareManager.install(player, stack(ModItems.BONELACING.get())), InstallResult.LIMIT_REACHED, "sixth bonelacing");
            helper.assertValueEqual(player.getMaxHealth(), 40.0f, "max health with 5 bonelacing");
            helper.assertValueEqual(CyberwareManager.data(player).humanity(), RipperdocConfig.MAX_HUMANITY.get() - 15, "stacked bonelacing cost");

            CyberwareManager.Removal removal = CyberwareManager.remove(player, BodySlot.BONE, 1);
            helper.assertValueEqual(removal.result(), CyberwareManager.RemoveResult.SUCCESS, "removal");
            helper.assertValueEqual(player.getMaxHealth(), 36.0f, "max health after removing one");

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
                CyberwareManager.install(player, stack(ModItems.MYOMER_MUSCLE.get()), true);
                CyberwareData data = CyberwareManager.data(player);
                helper.assertValueEqual(data.humanity(), 5, "humanity");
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
                    CyberwareManager.install(player, stack(ModItems.MYOMER_MUSCLE.get()), true).result(), InstallResult.DISABLED, "disabled install"));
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
            helper.assertValueEqual(loaded.entries().size(), Essential.values().length + 2, "implant count");
            helper.assertTrue(loaded.get(BodySlot.BONE).get(1).is(ModItems.BONELACING.get()), "bonelacing kept");
            helper.assertTrue(loaded.isInitialized(), "initialized flag kept");
        });
    }

    @GameTest(template = "empty")
    public static void bodyStartsWithNaturalParts(GameTestHelper helper) {
        withPlayer(helper, player -> {
            CyberwareData data = CyberwareManager.ensureInitialized(player);
            for (Essential essential : Essential.values()) {
                CyberwareData.Entry entry = data.findEssential(essential);
                helper.assertTrue(entry != null, "missing natural " + essential.id());
                helper.assertTrue(entry.stack().is(ModItems.naturalPart(essential)), "wrong part for " + essential.id());
            }
            helper.assertTrue(data.hasNoCyberware(), "natural parts aren't cyberware");
            CyberwareManager.refresh(player);
            helper.assertValueEqual(data.humanity(), RipperdocConfig.MAX_HUMANITY.get(), "natural parts cost no humanity");
        });
    }

    @GameTest(template = "empty")
    public static void replacingEssentialReturnsNaturalPart(GameTestHelper helper) {
        withPlayer(helper, player -> {
            helper.assertValueEqual(CyberwareManager.install(player, stack(ModItems.MYOMER_MUSCLE.get())),
                    InstallResult.ESSENTIAL_OCCUPIED, "install without replacing");
            CyberwareManager.Installation installation = CyberwareManager.install(player, stack(ModItems.MYOMER_MUSCLE.get()), true);
            helper.assertValueEqual(installation.result(), InstallResult.SUCCESS, "install replacing");
            helper.assertTrue(installation.replaced().is(ModItems.naturalPart(Essential.MUSCLE)), "natural muscles come out");
            CyberwareData data = CyberwareManager.data(player);
            helper.assertValueEqual(data.get(BodySlot.MUSCLE).size(), 1, "one muscle part");

            List<ItemStack> removed = CyberwareManager.clear(player);
            helper.assertValueEqual(removed.size(), 1, "clear returns the myomer");
            helper.assertTrue(data.findEssential(Essential.MUSCLE).stack().is(ModItems.naturalPart(Essential.MUSCLE)), "natural muscles back");
        });
    }

    @GameTest(template = "empty")
    public static void scavengedCostsMore(GameTestHelper helper) {
        ItemStack fresh = stack(ModItems.METABOLIC_GENERATOR.get());
        ItemStack salvaged = ImplantItem.scavenged(stack(ModItems.METABOLIC_GENERATOR.get()));
        ImplantItem implant = ModItems.METABOLIC_GENERATOR.get();
        helper.assertValueEqual(implant.humanityCost(fresh), 5, "fresh cost");
        helper.assertValueEqual(implant.humanityCost(salvaged), 8, "scavenged cost");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mobDropsComeWorn(GameTestHelper helper) {
        boolean worn = RipperdocConfig.WORN_DROPS.get();
        try {
            RipperdocConfig.WORN_DROPS.set(true);
            var random = net.minecraft.util.RandomSource.create(42);
            int broken = 0;
            for (int i = 0; i < 60; i++) {
                ItemStack drop = com.benjaamonti.ripperdoc.entity.ChromedMobs.salvage(stack(ModItems.METABOLIC_GENERATOR.get()), random);
                helper.assertTrue(ImplantItem.isScavenged(drop), "drops are scavenged");
                helper.assertTrue(Wear.get(drop) >= Wear.MAX * 2 / 5, "drops are at least 40% worn: " + Wear.get(drop));
                if (Wear.isBroken(drop)) broken++;
            }
            helper.assertTrue(broken > 5 && broken < 40, "about a third come broken: " + broken);
            ItemStack arm = com.benjaamonti.ripperdoc.entity.ChromedMobs.salvage(stack(ModItems.CYBERARM_RIGHT.get()), random);
            helper.assertValueEqual(Wear.get(arm), 0, "a cyberarm never wears, so it drops intact");

            RipperdocConfig.WORN_DROPS.set(false);
            ItemStack clean = com.benjaamonti.ripperdoc.entity.ChromedMobs.salvage(stack(ModItems.METABOLIC_GENERATOR.get()), random);
            helper.assertValueEqual(Wear.get(clean), 0, "no wear when the server turned it off");
            helper.succeed();
        } finally {
            RipperdocConfig.WORN_DROPS.set(worn);
        }
    }

    @GameTest(template = "empty")
    public static void missingBrainKills(GameTestHelper helper) {
        withPlayer(helper, player -> {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            CyberwareData data = CyberwareManager.ensureInitialized(player);
            CyberwareData.Entry brain = data.findEssential(Essential.BRAIN);
            CyberwareManager.remove(player, brain.slot(), brain.index());
            CyberwareManager.tickSecond(player);
            helper.assertTrue(player.isDeadOrDying(), "no brain should be fatal");
        });
    }

    @GameTest(template = "empty")
    public static void unpoweredLegsSlowYouDown(GameTestHelper helper) {
        withPlayer(helper, player -> {
            double baseSpeed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
            CyberwareData data = CyberwareManager.ensureInitialized(player);
            CyberwareData.Entry leg = data.findEssential(Essential.LEFT_LEG);
            CyberwareManager.remove(player, leg.slot(), leg.index());
            helper.assertTrue(player.getAttributeValue(Attributes.MOVEMENT_SPEED) < baseSpeed, "one leg missing is slower");
        });
    }

    @GameTest(template = "empty")
    public static void stackedCopiesCostLess(GameTestHelper helper) {
        ImplantItem battery = ModItems.INTERNAL_BATTERY.get();
        ItemStack fresh = stack(battery);
        helper.assertValueEqual(battery.humanityCost(fresh, 0), 5, "first battery");
        helper.assertValueEqual(battery.humanityCost(fresh, 1), 2, "second battery");
        helper.assertValueEqual(battery.humanityCost(fresh, 3), 2, "fourth battery");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void switchedOffImplantGivesNoBonus(GameTestHelper helper) {
        withPlayer(helper, player -> {
            double baseSpeed = player.getAttributeValue(Attributes.ATTACK_SPEED);
            CyberwareManager.install(player, stack(ModItems.METABOLIC_GENERATOR.get()));
            CyberwareManager.install(player, stack(ModItems.WIRED_REFLEXES.get()));
            CyberwareManager.install(player, stack(ModItems.WIRED_REFLEXES.get()));
            CyberwareManager.tickSecond(player);
            helper.assertValueEqual(player.getAttributeValue(Attributes.ATTACK_SPEED), baseSpeed + 1.5, "reflexes bonus counts once");

            List<ItemStack> muscle = CyberwareManager.data(player).get(BodySlot.MUSCLE);
            for (int i = 0; i < muscle.size(); i++) {
                if (muscle.get(i).is(ModItems.WIRED_REFLEXES.get())) {
                    helper.assertTrue(CyberwareManager.toggle(player, BodySlot.MUSCLE, i), "toggle reflexes " + i);
                }
            }
            helper.assertValueEqual(player.getAttributeValue(Attributes.ATTACK_SPEED), baseSpeed, "switched off");
            helper.assertValueEqual(CyberwareManager.data(player).countActive(ModItems.WIRED_REFLEXES.get()), 0, "none active");
        });
    }

    @GameTest(template = "empty")
    public static void unpoweredCyberheartKills(GameTestHelper helper) {
        withPlayer(helper, player -> {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            CyberwareManager.install(player, stack(ModItems.CYBERHEART.get()), true);
            CyberwareManager.tickSecond(player);
            helper.assertTrue(player.isDeadOrDying(), "a heart with no power should be fatal");
        });
    }

    @GameTest(template = "empty")
    public static void heartIsPoweredBeforeBrainImplants(GameTestHelper helper) {
        withPlayer(helper, player -> {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            CyberwareManager.install(player, stack(ModItems.INTERNAL_BATTERY.get()));
            CyberwareManager.install(player, stack(ModItems.THREAT_MATRIX.get()));
            CyberwareManager.install(player, stack(ModItems.CRANIAL_BROADCASTER.get()));
            CyberwareManager.install(player, stack(ModItems.CYBERHEART.get()), true);
            // Enough for the heart and the threat matrix, not for everything.
            CyberwareManager.data(player).setStoredEnergy(10);
            CyberwareManager.tickSecond(player);

            CyberwareData data = CyberwareManager.data(player);
            helper.assertTrue(player.isAlive(), "the heart gets power before the brain implants");
            helper.assertTrue(data.hasWorkingEssential(Essential.HEART), "heart powered");
            helper.assertValueEqual(data.countActive(ModItems.CRANIAL_BROADCASTER.get()), 0, "broadcaster left without power");
        });
    }

    @GameTest(template = "empty")
    public static void respawnGivesEmergencyPower(GameTestHelper helper) {
        withPlayer(helper, player -> {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            CyberwareManager.install(player, stack(ModItems.CYBERHEART.get()), true);
            CyberwareManager.startEmergencyPower(player);
            CyberwareManager.tickSecond(player);
            helper.assertTrue(player.isAlive(), "an unpowered heart doesn't kill right after respawning");

            com.benjaamonti.ripperdoc.implant.Implants.state(player).emergencyPowerUntil = helper.getLevel().getGameTime();
            CyberwareManager.tickSecond(player);
            helper.assertTrue(player.isDeadOrDying(), "once the emergency power runs out, it does");
        });
    }

    // Its own batch: it switches the server to DROP mode, which must not reach tests running beside it.
    @GameTest(template = "empty", batch = "death_drop")
    public static void corticalStackDoesNotDuplicateExperience(GameTestHelper helper) {
        RipperdocConfig.DeathMode before = RipperdocConfig.DEATH_MODE.get();
        RipperdocConfig.DEATH_MODE.set(RipperdocConfig.DeathMode.DROP);
        try {
            withPlayer(helper, player -> {
                CyberwareManager.install(player, stack(ModItems.CORTICAL_STACK.get()));
                player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                player.giveExperiencePoints(160);
                // Mock players stand near the world spawn, where earlier runs may have left orbs and items.
                var area = player.getBoundingBox().inflate(4);
                var earlier = helper.getLevel().getEntities((net.minecraft.world.entity.Entity) null, area,
                        e -> true).stream().map(net.minecraft.world.entity.Entity::getId).collect(java.util.stream.Collectors.toSet());
                player.die(player.damageSources().generic());

                var orbs = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, area,
                        orb -> !earlier.contains(orb.getId()));
                var capsules = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, area,
                        item -> !earlier.contains(item.getId()) && item.getItem().is(ModItems.EXPERIENCE_CAPSULE.get())
                                && ExperienceCapsuleItem.storedExperience(item.getItem()) == 160);
                helper.assertValueEqual(capsules.size(), 1, "the stack drops a capsule with all the experience");
                helper.assertValueEqual(orbs.size(), 0, "no loose experience on top of the capsule");
                helper.assertValueEqual(CyberwareManager.data(player).countInstalled(ModItems.CORTICAL_STACK.get()), 0,
                        "the stack itself dropped");
            });
        } finally {
            RipperdocConfig.DEATH_MODE.set(before);
        }
    }

    @GameTest(template = "empty")
    public static void defibrillatorSavesOnce(GameTestHelper helper) {
        withPlayer(helper, player -> {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            CyberwareManager.install(player, stack(ModItems.INTERNAL_BATTERY.get()));
            CyberwareManager.install(player, stack(ModItems.INTERNAL_DEFIBRILLATOR.get()));
            CyberwareManager.data(player).setStoredEnergy(1000);
            // Mock players keep their spawn protection, so call the death path directly.
            player.die(player.damageSources().generic());
            helper.assertTrue(player.isAlive(), "defibrillator should bring you back");
            helper.assertValueEqual(CyberwareManager.data(player).countActive(ModItems.INTERNAL_DEFIBRILLATOR.get()), 0, "defibrillator is used up");
            helper.assertValueEqual(CyberwareManager.data(player).storedEnergy(), 500, "defibrillator energy");
        });
    }

    private static SurgeryPlan.Mark markFor(CyberwareData data, ItemLike item) {
        for (CyberwareData.Entry entry : data.entries()) {
            if (entry.stack().is(item.asItem())) return new SurgeryPlan.Mark(entry.slot(), entry.index(), entry.stack().getItem());
        }
        throw new IllegalStateException("not installed: " + item);
    }

    @GameTest(template = "empty")
    public static void surgeryPreviewMatchesTheRules(GameTestHelper helper) {
        withPlayer(helper, player -> {
            CyberwareData data = CyberwareManager.ensureInitialized(player);
            int max = data.maxHumanity();

            SurgeryPlan.Outcome brainless = SurgeryPlan.simulate(data, List.of(markFor(data, ModItems.naturalPart(Essential.BRAIN))), List.of(), max);
            helper.assertTrue(brainless.fatal(), "taking the brain out is fatal");

            SurgeryPlan.Outcome eyes = SurgeryPlan.simulate(data, List.of(), List.of(stack(ModItems.CYBEREYES.get())), max);
            helper.assertValueEqual(eyes.consumed()[0], 1, "cybereyes go in");
            helper.assertTrue(eyes.returned().get(0).is(ModItems.naturalPart(Essential.EYES)), "natural eyes come out");
            helper.assertValueEqual(eyes.humanity(), max - 8, "cybereyes humanity");
            helper.assertTrue(eyes.missing().isEmpty(), "nothing missing");

            SurgeryPlan.Outcome overlay = SurgeryPlan.simulate(data, List.of(), List.of(stack(ModItems.TARGETING_OVERLAY.get())), max);
            helper.assertValueEqual(overlay.failures().get(0).reason(), InstallResult.MISSING_REQUIREMENT, "overlay needs cybereyes and a hudjack");

            CyberwareManager.install(player, stack(ModItems.CYBERARM_RIGHT.get()), true);
            CyberwareManager.install(player, stack(ModItems.RETRACTABLE_CLAWS.get()));
            data = CyberwareManager.data(player);
            SurgeryPlan.Outcome armless = SurgeryPlan.simulate(data, List.of(markFor(data, ModItems.CYBERARM_RIGHT.get())), List.of(), max);
            helper.assertTrue(armless.stranded().stream().anyMatch(s -> s.is(ModItems.RETRACTABLE_CLAWS.get())), "claws would be left without an arm");
            helper.assertTrue(armless.blocked(), "the arm can't come out while the claws are on it");
            helper.assertTrue(armless.missing().contains(Essential.RIGHT_ARM), "right arm missing");
            helper.assertFalse(armless.fatal(), "an arm isn't fatal");

            data = CyberwareManager.data(player);
            SurgeryPlan.Outcome both = SurgeryPlan.simulate(data, List.of(markFor(data, ModItems.CYBERARM_RIGHT.get()),
                    markFor(data, ModItems.RETRACTABLE_CLAWS.get())), List.of(), max);
            helper.assertFalse(both.blocked(), "arm and claws can come out together");
            helper.assertTrue(both.returned().stream().anyMatch(s -> s.is(ModItems.RETRACTABLE_CLAWS.get())), "claws come out");

            SurgeryPlan.Outcome breathless = SurgeryPlan.simulate(data, List.of(markFor(data, ModItems.naturalPart(Essential.LUNGS))), List.of(), max);
            helper.assertTrue(breathless.blocked(), "the lungs can't come out without a replacement");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    @SuppressWarnings("removal")
    public static void surgeryChamberOperates(GameTestHelper helper) {
        BlockPos lower = new BlockPos(0, 1, 0);
        BlockState chamber = ModBlocks.SURGERY_CHAMBER.get().defaultBlockState();
        helper.setBlock(lower, chamber);
        helper.setBlock(lower.above(), chamber.setValue(SurgeryChamberBlock.HALF, DoubleBlockHalf.UPPER));
        helper.setBlock(lower.above(2), ModBlocks.ROBOSURGEON.get());

        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos absolute = helper.absolutePos(lower);
        player.moveTo(absolute.getX() + 0.5, absolute.getY() + 1.0 / 16.0, absolute.getZ() + 0.5);
        CyberwareManager.ensureInitialized(player);

        RobosurgeonBlockEntity surgeon = helper.getBlockEntity(lower.above(2));
        surgeon.startPlan(player);
        surgeon.staged().setStackInSlot(0, stack(ModItems.CYBEREYES.get()));
        SurgeryChamberBlock.setOpen(helper.getLevel(), absolute, false);
        surgeon.onDoorClosed(absolute, player);
        helper.assertTrue(surgeon.isOperating(), "operation should start");

        helper.succeedWhen(() -> {
            helper.assertFalse(surgeon.isOperating(), "still operating");
            CyberwareData data = CyberwareManager.data(player);
            helper.assertValueEqual(data.countInstalled(ModItems.CYBEREYES.get()), 1, "cybereyes installed");
            helper.assertTrue(player.getInventory().contains(new ItemStack(ModItems.naturalPart(Essential.EYES))), "natural eyes handed back");
            helper.assertTrue(surgeon.staged().getStackInSlot(0).isEmpty(), "staged slot used up");
            helper.assertTrue(helper.getBlockState(lower).getValue(SurgeryChamberBlock.OPEN), "door opens again");
            player.getServer().getPlayerList().remove(player);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200, batch = "surgery_on_others")
    @SuppressWarnings("removal")
    public static void surgeryOnSomeoneElseNeedsTheirConsent(GameTestHelper helper) {
        BlockPos lower = new BlockPos(0, 1, 0);
        BlockState chamber = ModBlocks.SURGERY_CHAMBER.get().defaultBlockState();
        helper.setBlock(lower, chamber);
        helper.setBlock(lower.above(), chamber.setValue(SurgeryChamberBlock.HALF, DoubleBlockHalf.UPPER));
        helper.setBlock(lower.above(2), ModBlocks.ROBOSURGEON.get());
        BlockPos absolute = helper.absolutePos(lower);

        ServerPlayer patient = helper.makeMockServerPlayerInLevel();
        patient.moveTo(absolute.getX() + 0.5, absolute.getY() + 1.0 / 16.0, absolute.getZ() + 0.5);
        CyberwareManager.ensureInitialized(patient);
        CyberwareManager.install(patient, stack(ModItems.BONELACING.get()));
        ServerPlayer doctor = helper.makeMockServerPlayerInLevel();
        doctor.moveTo(absolute.getX() + 0.5, absolute.getY(), absolute.getZ() + 3.5);
        CyberwareManager.ensureInitialized(doctor);

        RobosurgeonBlockEntity surgeon = helper.getBlockEntity(lower.above(2));
        helper.assertTrue(surgeon.occupant() == patient, "the patient is the one in the chamber");
        surgeon.startPlan(doctor, surgeon.occupant());
        helper.assertTrue(surgeon.isPlanner(doctor) && surgeon.isSubject(patient), "the doctor plans for the patient");
        helper.assertFalse(surgeon.isSubject(doctor), "not for the doctor's own body");

        List<CyberwareData.Entry> entries = CyberwareManager.data(patient).entries();
        int lacing = -1;
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).stack().is(ModItems.BONELACING.get())) lacing = i;
        }
        surgeon.toggleMark(doctor, lacing);
        surgeon.staged().setStackInSlot(0, new ItemStack(ModItems.CYBEREYES.get(), 2));

        SurgeryChamberBlock.setOpen(helper.getLevel(), absolute, false);
        surgeon.onDoorClosed(absolute, doctor);
        helper.assertFalse(surgeon.isOperating(), "the doctor can't start it for the patient");
        helper.assertTrue(helper.getBlockState(lower).getValue(SurgeryChamberBlock.OPEN), "the door opens again");

        SurgeryChamberBlock.setOpen(helper.getLevel(), absolute, false);
        surgeon.onDoorClosed(absolute, patient);
        helper.assertTrue(surgeon.isOperating(), "the patient closing the door agrees");

        helper.succeedWhen(() -> {
            helper.assertFalse(surgeon.isOperating(), "still operating");
            CyberwareData data = CyberwareManager.data(patient);
            helper.assertValueEqual(data.countInstalled(ModItems.CYBEREYES.get()), 1, "cybereyes go into the patient");
            helper.assertValueEqual(data.countInstalled(ModItems.BONELACING.get()), 0, "bonelacing comes out");
            helper.assertTrue(patient.getInventory().contains(new ItemStack(ModItems.BONELACING.get())), "the patient keeps their bonelacing");
            helper.assertTrue(patient.getInventory().contains(new ItemStack(ModItems.naturalPart(Essential.EYES))), "and their natural eyes");
            helper.assertValueEqual(surgeon.staged().getStackInSlot(0).getCount(), 1, "the spare cybereyes wait for the doctor");
            helper.assertTrue(surgeon.isPlanner(doctor), "the Robosurgeon stays the doctor's while it holds their parts");
            patient.getServer().getPlayerList().remove(patient);
            doctor.getServer().getPlayerList().remove(doctor);
        });
    }

    @GameTest(template = "empty")
    public static void implantsWearOutAndGetRepaired(GameTestHelper helper) {
        withPlayer(helper, player -> {
            double baseHealth = player.getAttributeValue(Attributes.MAX_HEALTH);
            CyberwareManager.install(player, stack(ModItems.BONELACING.get()));
            CyberwareManager.install(player, stack(ModItems.CYBERHEART.get()), true);
            CyberwareManager.install(player, stack(ModItems.INTERNAL_BATTERY.get()));
            CyberwareData data = CyberwareManager.data(player);
            data.setStoredEnergy(1000);
            CyberwareManager.tickSecond(player);
            helper.assertTrue(player.getAttributeValue(Attributes.MAX_HEALTH) > baseHealth, "bonelacing adds health");

            ItemStack lacing = data.get(BodySlot.BONE).stream().filter(s -> s.is(ModItems.BONELACING.get())).findFirst().orElseThrow();
            Wear.set(lacing, Wear.MAX - 1);
            Wear.wearDown(player);
            helper.assertTrue(Wear.isBroken(lacing), "bonelacing wore out");
            helper.assertFalse(ImplantItem.isEnabled(lacing), "a broken implant doesn't work");
            helper.assertValueEqual(player.getAttributeValue(Attributes.MAX_HEALTH), baseHealth, "no bonus from a broken implant");

            ItemStack heart = data.get(BodySlot.HEART).get(0);
            helper.assertFalse(Wear.canWear(heart), "a cyberheart never wears");
            helper.assertFalse(Wear.canWear(stack(ModItems.naturalPart(Essential.EYES))), "natural parts never wear");

            ItemStack worn = stack(ModItems.BONELACING.get());
            Wear.set(worn, Wear.MAX);
            AnvilUpdateEvent anvil = new AnvilUpdateEvent(worn, new ItemStack(BuiltInRegistries.ITEM.get(Ripperdoc.id("chrome_plating")), 3), "", 0, player);
            Wear.onAnvil(anvil);
            helper.assertValueEqual(Wear.get(anvil.getOutput()), Wear.MAX - 3 * Wear.REPAIR_PER_PLATING, "three platings repair three quarters");
            helper.assertValueEqual(anvil.getMaterialCost(), 3, "uses three platings");
        });
    }

    @GameTest(template = "empty")
    public static void deathCanDropImplants(GameTestHelper helper) {
        withPlayer(helper, player -> {
            CyberwareManager.install(player, stack(ModItems.CYBEREYES.get()), true);
            CyberwareManager.install(player, stack(ModItems.BONELACING.get()));
            List<ItemStack> dropped = DeathRules.dropImplants(player, RipperdocConfig.DeathMode.DROP, player.getRandom());
            helper.assertValueEqual(dropped.size(), 2, "both implants drop");
            CyberwareData data = CyberwareManager.data(player);
            helper.assertValueEqual(data.countInstalled(ModItems.naturalPart(Essential.EYES)), 1, "natural eyes back");
            helper.assertValueEqual(data.countInstalled(ModItems.BONELACING.get()), 0, "bonelacing gone");
        });
    }

    @GameTest(template = "empty")
    public static void resetCommandRestoresTheBody(GameTestHelper helper) {
        withPlayer(helper, player -> {
            CyberwareManager.install(player, stack(ModItems.CYBERARM_RIGHT.get()), true);
            CyberwareManager.install(player, stack(ModItems.RETRACTABLE_CLAWS.get()));
            CyberwareData data = CyberwareManager.data(player);
            data.remove(BodySlot.HEART, 0);
            helper.assertTrue(data.findEssential(Essential.HEART) == null, "heartless before the reset");

            var server = helper.getLevel().getServer();
            try {
                server.getCommands().getDispatcher().execute("ripperdoc reset @s",
                        player.createCommandSourceStack().withPermission(4).withSuppressedOutput());
            } catch (Exception e) {
                throw new IllegalStateException("reset failed: " + e.getMessage(), e);
            }

            data = CyberwareManager.data(player);
            helper.assertTrue(data.findEssential(Essential.HEART) != null, "heart back");
            helper.assertValueEqual(data.countInstalled(ModItems.naturalPart(Essential.RIGHT_ARM)), 1, "natural arm back");
            helper.assertTrue(player.getInventory().contains(stack(ModItems.RETRACTABLE_CLAWS.get())), "claws handed back");
        });
    }
}
