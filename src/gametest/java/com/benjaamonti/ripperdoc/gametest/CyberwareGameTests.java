package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.BodySlot;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager.InstallResult;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.Essential;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.cyberware.Wear;
import com.benjaamonti.ripperdoc.event.DeathRules;
import com.benjaamonti.ripperdoc.item.ExperienceCapsuleItem;
import com.benjaamonti.ripperdoc.registry.ModBlocks;
import com.benjaamonti.ripperdoc.registry.ModDamageTypes;
import com.benjaamonti.ripperdoc.registry.ModItems;
import com.benjaamonti.ripperdoc.surgery.LegacyRobosurgeonBlock;
import com.benjaamonti.ripperdoc.surgery.SurgeryChamberBlock;
import com.benjaamonti.ripperdoc.surgery.SurgeryChamberBlockEntity;
import com.benjaamonti.ripperdoc.surgery.SurgeryPlan;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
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
            helper.getLevel().getServer().getPlayerList().remove(player);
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
            helper.assertValueEqual(data.storedEnergy(), 3 * com.benjaamonti.ripperdoc.implant.ImplantTickers.METABOLIC_OUTPUT,
                    "stored energy after 3 seconds");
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
            int heart = ModItems.CYBERHEART.get().energyUse();
            int threatMatrix = ModItems.THREAT_MATRIX.get().energyUse();
            CyberwareManager.data(player).setStoredEnergy(heart + threatMatrix);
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

    /** Builds a Surgery Chamber with its foot, where its block entity lives, at (1, 1, 0), pointing south. */
    private static SurgeryChamberBlock.Machine buildChamber(GameTestHelper helper) {
        SurgeryChamberBlock block = ModBlocks.SURGERY_CHAMBER.get();
        SurgeryChamberBlock.Machine local = new SurgeryChamberBlock.Machine(new BlockPos(1, 1, 0), Direction.SOUTH);
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                for (int z = 0; z < 3; z++) helper.setBlock(local.part(x, y, z), block.part(Direction.SOUTH, x, y, z));
            }
        }
        // Room to step off at the foot of the table, past the test's barrier.
        helper.setBlock(new BlockPos(1, 1, -1), Blocks.AIR);
        helper.setBlock(new BlockPos(1, 2, -1), Blocks.AIR);
        return new SurgeryChamberBlock.Machine(helper.absolutePos(local.foot()), Direction.SOUTH);
    }

    @GameTest(template = "empty", timeoutTicks = 200, batch = "surgery")
    @SuppressWarnings("removal")
    public static void surgeryChamberOperates(GameTestHelper helper) {
        SurgeryChamberBlock.Machine machine = buildChamber(helper);
        //? if >=26.3 {
        /*SurgeryChamberBlockEntity surgeon = helper.getBlockEntity(new BlockPos(1, 1, 0), SurgeryChamberBlockEntity.class);
        *///?} else {
        SurgeryChamberBlockEntity surgeon = helper.getBlockEntity(new BlockPos(1, 1, 0));
        //?}
        helper.assertTrue(machine.equals(surgeon.chamber()), "the block entity at the foot runs the machine");
        helper.assertTrue(helper.getLevel().getBlockEntity(machine.part(1, 2, 1)) == null, "the other parts have none");

        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos exit = machine.exit();
        player.moveTo(exit.getX() + 0.5, exit.getY(), exit.getZ() + 0.5);
        CyberwareManager.ensureInitialized(player);

        surgeon.startPlan(player);
        surgeon.staged().setStackInSlot(0, stack(ModItems.CYBEREYES.get()));
        surgeon.onPatientLay(player);
        helper.assertTrue(surgeon.isOperating(), "operation should start");
        helper.assertTrue(player.isSleeping() && machine.bed().equals(player.getSleepingPos().orElse(null)),
                "the patient lies on the table");
        //? if >=26.3 {
        /*helper.assertTrue(player.getRespawnConfig() == null, "the table is not a bed: no spawn point");
        *///?} else {
        helper.assertTrue(player.getRespawnPosition() == null, "the table is not a bed: no spawn point");
        //?}

        helper.succeedWhen(() -> {
            helper.assertFalse(surgeon.isOperating(), "still operating");
            CyberwareData data = CyberwareManager.data(player);
            helper.assertValueEqual(data.countInstalled(ModItems.CYBEREYES.get()), 1, "cybereyes installed");
            helper.assertTrue(player.getInventory().contains(new ItemStack(ModItems.naturalPart(Essential.EYES))), "natural eyes handed back");
            helper.assertTrue(surgeon.staged().getStackInSlot(0).isEmpty(), "staged slot used up");
            helper.assertFalse(player.isSleeping(), "the patient gets up");
            helper.assertTrue(player.blockPosition().equals(machine.exit()), "at the foot of the machine");
            //? if >=26.3 {
            /*helper.assertTrue(player.getRespawnConfig() == null, "still no spawn point");
            *///?} else {
            helper.assertTrue(player.getRespawnPosition() == null, "still no spawn point");
            //?}
            helper.getLevel().getServer().getPlayerList().remove(player);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200, batch = "surgery_get_up")
    public static void thePatientStaysOnTheTableUntilItsDone(GameTestHelper helper) {
        SurgeryChamberBlock.Machine machine = buildChamber(helper);
        //? if >=26.3 {
        /*SurgeryChamberBlockEntity surgeon = helper.getBlockEntity(new BlockPos(1, 1, 0), SurgeryChamberBlockEntity.class);
        *///?} else {
        SurgeryChamberBlockEntity surgeon = helper.getBlockEntity(new BlockPos(1, 1, 0));
        //?}
        ServerPlayer player = TestPlayers.survivor(helper);
        BlockPos exit = machine.exit();
        player.moveTo(exit.getX() + 0.5, exit.getY(), exit.getZ() + 0.5);
        CyberwareManager.ensureInitialized(player);

        surgeon.startPlan(player);
        surgeon.staged().setStackInSlot(0, stack(ModItems.CYBEREYES.get()));
        surgeon.onPatientLay(player);
        helper.assertTrue(surgeon.isOperating(), "operation should start");
        helper.runAfterDelay(5, () -> player.stopSleepInBed(false, true));
        helper.runAfterDelay(7, () -> {
            helper.assertTrue(surgeon.isOperating(), "getting up doesn't call it off");
            helper.assertTrue(player.isSleeping(), "back on the table");
            player.invulnerableTime = 0;
            player.hurt(ModDamageTypes.rejection(helper.getLevel()), 1.0f);
            helper.assertTrue(player.isSleeping(), "pain from inside the body doesn't get them up");
        });
        helper.runAfterDelay(9, () -> helper.assertTrue(surgeon.isOperating(), "rejection doesn't call it off"));
        // The robot cuts every ten ticks; someone laid back down after each cut would have slept ten ticks at most.
        helper.runAfterDelay(55, () -> {
            helper.assertTrue(surgeon.isOperating(), "still on the table");
            helper.assertTrue(player.getHealth() < player.getMaxHealth(), "the robot's cuts hurt");
            helper.assertTrue(player.getSleepTimer() > 30, "the cuts don't get them up");
            helper.assertTrue(Math.abs(player.getY() - (machine.bed().getY() + SurgeryChamberBlock.TABLE_TOP)) < 1.0E-6,
                    "lying on top of the table, not sunk into it");
        });

        helper.succeedWhen(() -> {
            helper.assertFalse(surgeon.isOperating(), "still operating");
            helper.assertValueEqual(CyberwareManager.data(player).countInstalled(ModItems.CYBEREYES.get()), 1, "cybereyes installed");
            helper.assertFalse(player.isSleeping(), "the patient gets up at the end");
            helper.getLevel().getServer().getPlayerList().remove(player);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100, batch = "surgery_attack")
    public static void anAttackStopsTheSurgeryAndFreesThePatient(GameTestHelper helper) {
        SurgeryChamberBlock.Machine machine = buildChamber(helper);
        //? if >=26.3 {
        /*SurgeryChamberBlockEntity surgeon = helper.getBlockEntity(new BlockPos(1, 1, 0), SurgeryChamberBlockEntity.class);
        *///?} else {
        SurgeryChamberBlockEntity surgeon = helper.getBlockEntity(new BlockPos(1, 1, 0));
        //?}
        ServerPlayer player = TestPlayers.survivor(helper);
        BlockPos exit = machine.exit();
        player.moveTo(exit.getX() + 0.5, exit.getY(), exit.getZ() + 0.5);
        CyberwareManager.ensureInitialized(player);

        surgeon.startPlan(player);
        surgeon.staged().setStackInSlot(0, stack(ModItems.CYBEREYES.get()));
        surgeon.onPatientLay(player);
        helper.assertTrue(surgeon.isOperating(), "operation should start");
        helper.runAfterDelay(5, () -> {
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().onFire(), 1.0f);
        });

        helper.succeedWhen(() -> {
            helper.assertFalse(surgeon.isOperating(), "the operation stops");
            helper.assertFalse(player.isSleeping(), "the patient is let go");
            helper.assertValueEqual(CyberwareManager.data(player).countInstalled(ModItems.CYBEREYES.get()), 0, "nothing installed");
            helper.assertTrue(surgeon.staged().getStackInSlot(0).is(ModItems.CYBEREYES.get()), "the part stays in the chamber");
            helper.getLevel().getServer().getPlayerList().remove(player);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20, batch = "surgery_break")
    public static void breakingOnePartTakesTheWholeChamber(GameTestHelper helper) {
        SurgeryChamberBlock.Machine machine = buildChamber(helper);
        //? if >=26.3 {
        /*SurgeryChamberBlockEntity surgeon = helper.getBlockEntity(new BlockPos(1, 1, 0), SurgeryChamberBlockEntity.class);
        *///?} else {
        SurgeryChamberBlockEntity surgeon = helper.getBlockEntity(new BlockPos(1, 1, 0));
        //?}
        surgeon.staged().setStackInSlot(0, stack(ModItems.CYBEREYES.get()));
        helper.getLevel().destroyBlock(machine.part(2, 2, 2), true);
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, machine.box().inflate(2),
                e -> e.getItem().is(ModItems.CYBEREYES.get())).size() == 1, "the planned parts drop");
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                for (int z = 0; z < 3; z++) {
                    helper.assertTrue(helper.getLevel().getBlockState(machine.part(x, y, z)).isAir(), "every part is gone");
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void anOldRobosurgeonEmptiesItselfIntoItsItem(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.LEGACY_ROBOSURGEON.get());
        //? if >=26.3 {
        /*LegacyRobosurgeonBlock.Leftover old = helper.getBlockEntity(pos, LegacyRobosurgeonBlock.Leftover.class);
        *///?} else {
        LegacyRobosurgeonBlock.Leftover old = helper.getBlockEntity(pos);
        //?}
        old.staged().setStackInSlot(0, stack(ModItems.CYBEREYES.get()));
        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(ModBlocks.LEGACY_ROBOSURGEON.get(), pos);
            helper.assertItemEntityPresent(ModItems.CYBEREYES.get(), pos, 2);
            helper.assertItemEntityPresent(ModBlocks.ROBOSURGEON_ITEM.get(), pos, 2);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200, batch = "surgery_on_others")
    @SuppressWarnings("removal")
    public static void surgeryOnSomeoneElseNeedsTheirConsent(GameTestHelper helper) {
        SurgeryChamberBlock.Machine machine = buildChamber(helper);
        //? if >=26.3 {
        /*SurgeryChamberBlockEntity surgeon = helper.getBlockEntity(new BlockPos(1, 1, 0), SurgeryChamberBlockEntity.class);
        *///?} else {
        SurgeryChamberBlockEntity surgeon = helper.getBlockEntity(new BlockPos(1, 1, 0));
        //?}
        BlockPos table = machine.part(1, 0, 1);

        ServerPlayer patient = helper.makeMockServerPlayerInLevel();
        patient.moveTo(table.getX() + 0.5, table.getY() + 11.0 / 16.0, table.getZ() + 0.5);
        CyberwareManager.ensureInitialized(patient);
        CyberwareManager.install(patient, stack(ModItems.BONELACING.get()));
        ServerPlayer doctor = helper.makeMockServerPlayerInLevel();
        BlockPos exit = machine.exit();
        doctor.moveTo(exit.getX() + 0.5, exit.getY(), exit.getZ() + 0.5);
        CyberwareManager.ensureInitialized(doctor);

        helper.assertTrue(surgeon.occupant(doctor) == patient, "the patient is the one on the table");
        surgeon.startPlan(doctor, surgeon.occupant(doctor));
        helper.assertTrue(surgeon.isPlanner(doctor) && surgeon.isSubject(patient), "the doctor plans for the patient");
        helper.assertFalse(surgeon.isSubject(doctor), "not for the doctor's own body");

        List<CyberwareData.Entry> entries = CyberwareManager.data(patient).entries();
        int lacing = -1;
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).stack().is(ModItems.BONELACING.get())) lacing = i;
        }
        surgeon.toggleMark(doctor, lacing);
        surgeon.staged().setStackInSlot(0, new ItemStack(ModItems.CYBEREYES.get(), 2));

        surgeon.onPatientLay(doctor);
        helper.assertFalse(surgeon.isOperating(), "the doctor can't start it for the patient");
        helper.assertFalse(doctor.isSleeping() || patient.isSleeping(), "nobody is put on the table");

        surgeon.onPatientLay(patient);
        helper.assertTrue(surgeon.isOperating(), "the patient lying down agrees");

        helper.succeedWhen(() -> {
            helper.assertFalse(surgeon.isOperating(), "still operating");
            CyberwareData data = CyberwareManager.data(patient);
            helper.assertValueEqual(data.countInstalled(ModItems.CYBEREYES.get()), 1, "cybereyes go into the patient");
            helper.assertValueEqual(data.countInstalled(ModItems.BONELACING.get()), 0, "bonelacing comes out");
            helper.assertTrue(patient.getInventory().contains(new ItemStack(ModItems.BONELACING.get())), "the patient keeps their bonelacing");
            helper.assertTrue(patient.getInventory().contains(new ItemStack(ModItems.naturalPart(Essential.EYES))), "and their natural eyes");
            helper.assertValueEqual(surgeon.staged().getStackInSlot(0).getCount(), 1, "the spare cybereyes wait for the doctor");
            helper.assertTrue(surgeon.isPlanner(doctor), "the chamber stays the doctor's while it holds their parts");
            helper.getLevel().getServer().getPlayerList().remove(patient);
            helper.getLevel().getServer().getPlayerList().remove(doctor);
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
            //? if >=26.3 {
            /*AnvilUpdateEvent anvil = new AnvilUpdateEvent(worn, new ItemStack(BuiltInRegistries.ITEM.get(Ripperdoc.id("chrome_plating")), 3), "", ItemStack.EMPTY, 0, 0, player);
            *///?} else {
            AnvilUpdateEvent anvil = new AnvilUpdateEvent(worn, new ItemStack(BuiltInRegistries.ITEM.get(Ripperdoc.id("chrome_plating")), 3), "", 0, player);
            //?}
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
                        //? if >=26.3 {
                        /*player.createCommandSourceStack().withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER).withSuppressedOutput());
                        *///?} else {
                        player.createCommandSourceStack().withPermission(4).withSuppressedOutput());
                        //?}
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
