package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.borg.BorgState;
import com.benjaamonti.ripperdoc.borg.FinalSurgery;
import com.benjaamonti.ripperdoc.borg.FullBorg;
import com.benjaamonti.ripperdoc.borg.Trial;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager.InstallResult;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.LimbTier;
import com.benjaamonti.ripperdoc.cyberware.Wear;
import com.benjaamonti.ripperdoc.entity.Cyberpsycho;
import com.benjaamonti.ripperdoc.fabrication.Components;
import com.benjaamonti.ripperdoc.forge.IridiumForge;
import com.benjaamonti.ripperdoc.registry.ModBlocks;
import com.benjaamonti.ripperdoc.registry.ModDamageTypes;
import com.benjaamonti.ripperdoc.registry.ModDataComponents;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import com.benjaamonti.ripperdoc.registry.ModItems;
import com.benjaamonti.ripperdoc.surgery.SurgeryChamberBlock;
import com.benjaamonti.ripperdoc.surgery.SurgeryChamberBlockEntity;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The full borg conversion and iridium. Tests that change the config share a batch, so they can't step on each other. */
@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BorgGameTests {
    private static final String BATCH = "full_borg";

    private BorgGameTests() {}

    @SuppressWarnings("removal")
    private static void withPlayer(GameTestHelper helper, Consumer<ServerPlayer> test) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            test.accept(player);
            helper.succeed();
        } finally {
            Trial.dismissSquad(player);
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
    }

    /** A test player that takes damage and spends energy like a real one. */
    private static void withSurvivor(GameTestHelper helper, Consumer<ServerPlayer> test) {
        ServerPlayer player = TestPlayers.survivor(helper);
        try {
            test.accept(player);
            helper.succeed();
        } finally {
            Trial.dismissSquad(player);
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
    }

    private static ItemStack stack(ItemLike item) {
        return new ItemStack(item);
    }

    private static String key(Component component) {
        return component != null && component.getContents() instanceof TranslatableContents t ? t.getKey() : String.valueOf(component);
    }

    private static void installAll(GameTestHelper helper, ServerPlayer player, ItemLike... items) {
        for (ItemLike item : items) {
            InstallResult result = CyberwareManager.install(player, stack(item), true).result();
            helper.assertValueEqual(result, InstallResult.SUCCESS, "installing " + item.asItem());
        }
    }

    /** Everything the final surgery asks for, in titanium. */
    private static void buildReadyBody(GameTestHelper helper, ServerPlayer player) {
        installAll(helper, player, ModItems.CYBERHEART.get(), ModItems.CYBEREYES.get(),
                ModItems.CYBERARM_LEFT.get(), ModItems.CYBERARM_RIGHT.get(),
                ModItems.CYBERLEG_LEFT.get(), ModItems.CYBERLEG_RIGHT.get(),
                ModItems.FLEXIBLE_TITANIUM_SKELETON.get(), ModItems.TITANIUM_SKULL.get());
    }

    // ---- The final surgery ----

    @GameTest(template = "empty")
    public static void finalSurgeryNeedsTheWholeBody(GameTestHelper helper) {
        withPlayer(helper, player -> {
            CyberwareManager.ensureInitialized(player);
            helper.assertValueEqual(key(FinalSurgery.refusal(player)), "ripperdoc.borg.missing", "a natural body is refused");
            // Six natural essentials, no skull, no skeleton.
            helper.assertValueEqual(FinalSurgery.missingParts(CyberwareManager.data(player)).size(), 8, "missing parts");

            installAll(helper, player, ModItems.CYBERHEART.get(), ModItems.CYBEREYES.get(),
                    ModItems.CYBERARM_LEFT.get(), ModItems.CYBERARM_RIGHT.get(),
                    ModItems.CYBERLEG_LEFT.get(), ModItems.CYBERLEG_RIGHT.get());
            helper.assertValueEqual(FinalSurgery.missingParts(CyberwareManager.data(player)).size(), 2,
                    "the skull and the skeleton are still missing");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void finalSurgeryWaitsForLowHumanity(GameTestHelper helper) {
        int previous = RipperdocConfig.FULL_BORG_MAX_HUMANITY.get();
        try {
            withPlayer(helper, player -> {
                buildReadyBody(helper, player);
                CyberwareData data = CyberwareManager.data(player);
                helper.assertTrue(FinalSurgery.missingParts(data).isEmpty(), "the titanium body has every part");

                RipperdocConfig.FULL_BORG_MAX_HUMANITY.set(data.humanity() - 1);
                helper.assertValueEqual(key(FinalSurgery.refusal(player)), "ripperdoc.borg.too_human", "too much humanity left");

                RipperdocConfig.FULL_BORG_MAX_HUMANITY.set(data.humanity());
                helper.assertTrue(FinalSurgery.refusal(player) == null, "ready once humanity is down to the limit");
            });
        } finally {
            RipperdocConfig.FULL_BORG_MAX_HUMANITY.set(previous);
        }
    }

    @GameTest(template = "empty")
    public static void iridiumPartsCountForTheSurgery(GameTestHelper helper) {
        withPlayer(helper, player -> {
            installAll(helper, player, ModItems.CYBERHEART.get(), ModItems.CYBEREYES.get(),
                    ModItems.IRIDIUM_CYBERARM_LEFT.get(), ModItems.IRIDIUM_CYBERARM_RIGHT.get(),
                    ModItems.IRIDIUM_CYBERLEG_LEFT.get(), ModItems.IRIDIUM_CYBERLEG_RIGHT.get(),
                    ModItems.FLEXIBLE_IRIDIUM_SKELETON.get(), ModItems.IRIDIUM_SKULL.get());
            helper.assertTrue(FinalSurgery.missingParts(CyberwareManager.data(player)).isEmpty(), "iridium counts");
        });
    }

    @GameTest(template = "empty")
    public static void onlyALoneCoreMakesAFinalPlan(GameTestHelper helper) {
        ItemStack core = stack(ModItems.NEURAL_CORE.get());
        helper.assertTrue(FinalSurgery.isCorePlan(List.of(core, ItemStack.EMPTY), false), "a lone core");
        helper.assertFalse(FinalSurgery.isCorePlan(List.of(core, stack(ModItems.CYBEREYES.get())), false), "a core with chrome");
        helper.assertFalse(FinalSurgery.isCorePlan(List.of(core), true), "a core with removals");
        helper.assertFalse(FinalSurgery.isCorePlan(List.of(core.copyWithCount(2)), false), "two cores");
        helper.assertFalse(FinalSurgery.isCorePlan(List.of(ItemStack.EMPTY), false), "nothing");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void finalSurgeryDrainsTheBody(GameTestHelper helper) {
        withSurvivor(helper, player -> {
            installAll(helper, player, ModItems.ULTRADENSE_CAPACITOR.get());
            CyberwareData data = CyberwareManager.data(player);
            int cost = RipperdocConfig.FULL_BORG_SURGERY_ENERGY.get();
            data.setStoredEnergy(cost * 3);
            FinalSurgery.begin(player, player.blockPosition());
            int seconds = FinalSurgery.state(player).secondsLeft();

            helper.assertValueEqual(FinalSurgery.second(player), FinalSurgery.Tick.GOING, "first second paid for");
            helper.assertValueEqual(data.storedEnergy(), cost * 2, "energy left");
            helper.assertValueEqual(FinalSurgery.state(player).secondsLeft(), seconds - 1, "clock moved");

            data.setStoredEnergy(cost - 1);
            helper.assertValueEqual(FinalSurgery.second(player), FinalSurgery.Tick.OUT_OF_POWER, "not enough for a second");
            helper.assertValueEqual(data.storedEnergy(), 0, "the battery is emptied");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void failedSurgeryKillsAndBreaksChrome(GameTestHelper helper) {
        int previous = RipperdocConfig.FULL_BORG_BREAK_PERCENT.get();
        RipperdocConfig.FULL_BORG_BREAK_PERCENT.set(100);
        try {
            withSurvivor(helper, player -> {
                installAll(helper, player, ModItems.CYBEREYES.get(), ModItems.SUBDERMAL_ARMOR.get());
                FinalSurgery.begin(player, player.blockPosition());
                FinalSurgery.fail(player);
                helper.assertTrue(player.isDeadOrDying(), "the patient dies on the table");
                helper.assertValueEqual(FinalSurgery.state(player).stage(), BorgState.Stage.NONE, "the surgery is over");
                helper.assertFalse(CyberwareManager.data(player).isBorg(), "no conversion");
                for (CyberwareData.Entry entry : CyberwareManager.data(player).entries()) {
                    if (Wear.canWear(entry.stack())) {
                        helper.assertTrue(Wear.isBroken(entry.stack()), entry.stack() + " should have burnt out");
                    }
                }
            });
        } finally {
            RipperdocConfig.FULL_BORG_BREAK_PERCENT.set(previous);
        }
    }

    private static SurgeryChamberBlock.Machine buildChamber(GameTestHelper helper) {
        SurgeryChamberBlock block = ModBlocks.SURGERY_CHAMBER.get();
        SurgeryChamberBlock.Machine local = new SurgeryChamberBlock.Machine(new BlockPos(1, 1, 0), Direction.SOUTH);
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                for (int z = 0; z < 3; z++) helper.setBlock(local.part(x, y, z), block.part(Direction.SOUTH, x, y, z));
            }
        }
        helper.setBlock(new BlockPos(1, 1, -1), Blocks.AIR);
        helper.setBlock(new BlockPos(1, 2, -1), Blocks.AIR);
        return new SurgeryChamberBlock.Machine(helper.absolutePos(local.foot()), Direction.SOUTH);
    }

    /** A player with the whole body the conversion asks for, standing at the foot of the table, the core planned. */
    @SuppressWarnings("removal")
    private static ServerPlayer readyPatient(GameTestHelper helper, SurgeryChamberBlock.Machine machine, SurgeryChamberBlockEntity surgeon) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos exit = machine.exit();
        player.moveTo(exit.getX() + 0.5, exit.getY(), exit.getZ() + 0.5);
        buildReadyBody(helper, player);
        surgeon.startPlan(player);
        surgeon.staged().setStackInSlot(0, stack(ModItems.NEURAL_CORE.get()));
        return player;
    }

    @GameTest(template = "empty", timeoutTicks = 200, batch = BATCH)
    public static void theChamberRunsTheFinalSurgery(GameTestHelper helper) {
        int previousSeconds = RipperdocConfig.FULL_BORG_SURGERY_SECONDS.get();
        int previousHumanity = RipperdocConfig.FULL_BORG_MAX_HUMANITY.get();
        RipperdocConfig.FULL_BORG_SURGERY_SECONDS.set(2);
        RipperdocConfig.FULL_BORG_MAX_HUMANITY.set(RipperdocConfig.MAX_HUMANITY.get());

        SurgeryChamberBlock.Machine machine = buildChamber(helper);
        //? if >=26.3 {
        /*SurgeryChamberBlockEntity surgeon = helper.getBlockEntity(new BlockPos(1, 1, 0), SurgeryChamberBlockEntity.class);
        *///?} else {
        SurgeryChamberBlockEntity surgeon = helper.getBlockEntity(new BlockPos(1, 1, 0));
        //?}
        ServerPlayer player = readyPatient(helper, machine, surgeon);
        surgeon.onPatientLay(player);
        helper.assertTrue(surgeon.isOperating(), "the final surgery should start");
        helper.assertTrue(player.isSleeping(), "the patient lies on the table");
        helper.assertValueEqual(FinalSurgery.state(player).stage(), BorgState.Stage.SURGERY, "stage");
        helper.assertTrue(surgeon.staged().getStackInSlot(0).isEmpty(), "the core is spent");

        helper.succeedWhen(() -> {
            helper.assertFalse(surgeon.isOperating(), "still operating");
            helper.assertValueEqual(FinalSurgery.state(player).stage(), BorgState.Stage.TRIAL, "on to the trial");
            helper.assertFalse(player.isSleeping(), "the patient gets up");
            Trial.lose(player);
            RipperdocConfig.FULL_BORG_SURGERY_SECONDS.set(previousSeconds);
            RipperdocConfig.FULL_BORG_MAX_HUMANITY.set(previousHumanity);
            helper.getLevel().getServer().getPlayerList().remove(player);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100, batch = BATCH)
    public static void anAttackStopsTheFinalSurgeryAndGivesTheCoreBack(GameTestHelper helper) {
        int previousHumanity = RipperdocConfig.FULL_BORG_MAX_HUMANITY.get();
        RipperdocConfig.FULL_BORG_MAX_HUMANITY.set(RipperdocConfig.MAX_HUMANITY.get());

        SurgeryChamberBlock.Machine machine = buildChamber(helper);
        //? if >=26.3 {
        /*SurgeryChamberBlockEntity surgeon = helper.getBlockEntity(new BlockPos(1, 1, 0), SurgeryChamberBlockEntity.class);
        *///?} else {
        SurgeryChamberBlockEntity surgeon = helper.getBlockEntity(new BlockPos(1, 1, 0));
        //?}
        ServerPlayer player = TestPlayers.survivor(helper);
        BlockPos exit = machine.exit();
        player.moveTo(exit.getX() + 0.5, exit.getY(), exit.getZ() + 0.5);
        buildReadyBody(helper, player);
        installAll(helper, player, ModItems.ULTRADENSE_CAPACITOR.get());
        CyberwareManager.data(player).setStoredEnergy(60000);
        surgeon.startPlan(player);
        surgeon.staged().setStackInSlot(0, stack(ModItems.NEURAL_CORE.get()));
        surgeon.onPatientLay(player);
        helper.assertTrue(surgeon.isOperating(), "the final surgery should start");
        helper.runAfterDelay(5, () -> {
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().onFire(), 1.0f);
        });

        helper.succeedWhen(() -> {
            helper.assertFalse(surgeon.isOperating(), "the surgery stops");
            helper.assertFalse(player.isSleeping(), "the patient is let go");
            helper.assertValueEqual(FinalSurgery.state(player).stage(), BorgState.Stage.NONE, "stage");
            helper.assertTrue(player.getInventory().contains(stack(ModItems.NEURAL_CORE.get())), "the core came back");
            RipperdocConfig.FULL_BORG_MAX_HUMANITY.set(previousHumanity);
            helper.getLevel().getServer().getPlayerList().remove(player);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100, batch = BATCH)
    public static void aHitDoesntGetThePatientOffTheTable(GameTestHelper helper) {
        int previousHumanity = RipperdocConfig.FULL_BORG_MAX_HUMANITY.get();
        RipperdocConfig.FULL_BORG_MAX_HUMANITY.set(RipperdocConfig.MAX_HUMANITY.get());

        SurgeryChamberBlock.Machine machine = buildChamber(helper);
        //? if >=26.3 {
        /*SurgeryChamberBlockEntity surgeon = helper.getBlockEntity(new BlockPos(1, 1, 0), SurgeryChamberBlockEntity.class);
        *///?} else {
        SurgeryChamberBlockEntity surgeon = helper.getBlockEntity(new BlockPos(1, 1, 0));
        //?}
        ServerPlayer player = TestPlayers.survivor(helper);
        BlockPos exit = machine.exit();
        player.moveTo(exit.getX() + 0.5, exit.getY(), exit.getZ() + 0.5);
        buildReadyBody(helper, player);
        installAll(helper, player, ModItems.ULTRADENSE_CAPACITOR.get());
        CyberwareManager.data(player).setStoredEnergy(60000);
        surgeon.startPlan(player);
        surgeon.staged().setStackInSlot(0, stack(ModItems.NEURAL_CORE.get()));
        surgeon.onPatientLay(player);
        helper.assertTrue(surgeon.isOperating(), "the final surgery should start");

        helper.runAfterDelay(5, () -> {
            player.invulnerableTime = 0;
            player.hurt(ModDamageTypes.rejection(helper.getLevel()), 1.0f);
        });
        helper.runAfterDelay(8, () -> player.stopSleepInBed(false, true));
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(surgeon.isOperating(), "still operating after the hit and getting up");
            helper.assertTrue(player.isSleeping(), "back on the table");
            helper.assertValueEqual(FinalSurgery.state(player).stage(), BorgState.Stage.SURGERY, "stage");
            surgeon.cancel();
            helper.assertTrue(player.getInventory().contains(stack(ModItems.NEURAL_CORE.get())), "taking the machine down gives the core back");
            RipperdocConfig.FULL_BORG_MAX_HUMANITY.set(previousHumanity);
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void abortedSurgeryGivesTheCoreBack(GameTestHelper helper) {
        withPlayer(helper, player -> {
            FinalSurgery.begin(player, player.blockPosition());
            FinalSurgery.abort(player);
            helper.assertValueEqual(FinalSurgery.state(player).stage(), BorgState.Stage.NONE, "stage");
            helper.assertTrue(player.getInventory().contains(stack(ModItems.NEURAL_CORE.get())), "the core came back");
        });
    }

    // ---- The trial ----

    @GameTest(template = "empty", batch = BATCH)
    public static void trialSendsASquadAndDeathEndsIt(GameTestHelper helper) {
        withSurvivor(helper, player -> {
            Trial.start(player);
            for (int i = 0; i <= Trial.FIRST_SPAWN_DELAY; i++) Trial.tickSecond(player);
            helper.assertTrue(FinalSurgery.state(player).sent() >= 1, "the squad started coming");
            ServerLevel level = helper.getLevel();
            AABB around = player.getBoundingBox().inflate(32);
            long squad = squadAround(level, player, around);
            helper.assertTrue(squad >= 1, "a squad came, got " + squad);

            //? if >=26.3 {
            /*player.kill(helper.getLevel());
            *///?} else {
            player.kill();
            //?}
            helper.assertValueEqual(FinalSurgery.state(player).stage(), BorgState.Stage.NONE, "dying ends the trial");
            helper.assertFalse(CyberwareManager.data(player).isBorg(), "no conversion");
            helper.assertValueEqual(squadAround(level, player, around), 0L, "the squad leaves");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void theSquadNeverStopsComing(GameTestHelper helper) {
        withSurvivor(helper, player -> {
            ServerLevel level = helper.getLevel();
            AABB around = player.getBoundingBox().inflate(48);
            Trial.start(player);
            int limit = Trial.squadLimit(1, RipperdocConfig.FULL_BORG_TRIAL_SQUAD.get());
            // The first minute, nobody fights back: the squad fills up to its limit and stops there.
            for (int i = 0; i < 50; i++) {
                player.setHealth(player.getMaxHealth());
                Trial.tickSecond(player);
            }
            long full = squadAround(level, player, around);
            helper.assertValueEqual(full, (long) limit, "the squad fills up to the first minute's limit");

            // Kill them all: new ones take their place a few seconds later.
            level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, around,
                    mob -> Trial.isSquadOf(mob, player.getUUID())).forEach(net.minecraft.world.entity.Entity::discard);
            int sentBefore = FinalSurgery.state(player).sent();
            for (int i = 0; i < 8; i++) {
                player.setHealth(player.getMaxHealth());
                Trial.tickSecond(player);
            }
            helper.assertTrue(FinalSurgery.state(player).sent() > sentBefore, "more came after the kills");
            helper.assertTrue(squadAround(level, player, around) >= 1, "they're back");
        });
    }

    private static long squadAround(ServerLevel level, ServerPlayer player, AABB around) {
        return level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, around,
                mob -> mob.isAlive() && Trial.isSquadOf(mob, player.getUUID())).size();
    }

    @GameTest(template = "empty")
    public static void theTrialGetsWorseEveryMinute(GameTestHelper helper) {
        helper.assertValueEqual(Trial.phase(0, 300), 1, "first minute");
        helper.assertValueEqual(Trial.phase(59, 300), 1, "still the first minute");
        helper.assertValueEqual(Trial.phase(60, 300), 2, "second minute");
        helper.assertValueEqual(Trial.phase(299, 300), Trial.PHASES, "last minute");
        helper.assertValueEqual(Trial.squadLimit(Trial.PHASES, 16), 16, "the whole squad at the end");
        for (int phase = 2; phase <= Trial.PHASES; phase++) {
            helper.assertTrue(Trial.squadLimit(phase, 16) > Trial.squadLimit(phase - 1, 16), "a bigger squad in phase " + phase);
            helper.assertTrue(Trial.spawnInterval(phase) <= Trial.spawnInterval(phase - 1), "they come faster in phase " + phase);
            helper.assertTrue(Trial.rejectionInterval(phase) <= Trial.rejectionInterval(phase - 1), "it hurts more in phase " + phase);
        }
        helper.assertValueEqual(Trial.wardenTime(0, 1, 300), 210, "the warden rises at 3:30");
        helper.assertValueEqual(Trial.wardenTime(1, 2, 300), 240, "a second warden by 4:00");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void everyKindOfChromedEnemyCanCome(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int lastMinute = 0;
        for (Trial.Kind kind : Trial.Kind.values()) {
            net.minecraft.world.entity.Mob mob = kind.create(level);
            helper.assertTrue(mob != null, "a " + kind + " can be made");
            helper.assertTrue(mob instanceof com.benjaamonti.ripperdoc.netrun.Chromed
                    || mob instanceof com.benjaamonti.ripperdoc.entity.DroneVex, kind + " is a chromed mob");
            if (kind.weight(Trial.PHASES) > 0) lastMinute++;
        }
        helper.assertTrue(lastMinute >= 12, "almost every kind comes in the last minute, got " + lastMinute);
        helper.assertValueEqual(Trial.Kind.ZOGLIN.weight(1), 0, "no zoglins in the first minute");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void theChromedWardenRisesAfterThePatient(GameTestHelper helper) {
        withSurvivor(helper, player -> {
            Trial.start(player);
            List<net.minecraft.world.entity.Mob> sent = Trial.sendWarden(player);
            helper.assertValueEqual(sent.size(), 1, "one warden");
            com.benjaamonti.ripperdoc.entity.ChromedWarden warden = (com.benjaamonti.ripperdoc.entity.ChromedWarden) sent.get(0);
            helper.assertTrue(Trial.isSquadOf(warden, player.getUUID()), "it belongs to the trial");
            helper.assertTrue(warden.hasPose(net.minecraft.world.entity.Pose.EMERGING), "it comes out of the ground");
            helper.assertTrue(warden.getAngerLevel().isAngry(), "it's angry");
            helper.assertTrue(warden.getEntityAngryAt().filter(player::equals).isPresent(), "at the patient");
            Trial.complete(player);
            helper.assertFalse(warden.isAlive(), "it leaves with the squad");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aChromedBruteStaysABruteAndGoesForThePatient(GameTestHelper helper) {
        withSurvivor(helper, player -> {
            net.minecraft.world.entity.Mob mob = Trial.Kind.ELITE_BRUTE.create(helper.getLevel());
            helper.assertTrue(mob instanceof com.benjaamonti.ripperdoc.entity.EliteBrute brute && !brute.isConverting(),
                    "it won't turn into a zombified piglin out of the Nether");
            mob.moveTo(player.getX() + 3, player.getY(), player.getZ());
            helper.getLevel().addFreshEntity(mob);
            Trial.aim(mob, player);
            helper.assertTrue(mob.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET)
                    .filter(player::equals).isPresent(), "its brain is set on the patient");
            mob.discard();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void neuropozyneDoesntHoldTheTrialBack(GameTestHelper helper) {
        withSurvivor(helper, player -> {
            Trial.start(player);
            player.addEffect(new MobEffectInstance(com.benjaamonti.ripperdoc.registry.ModEffects.NEUROPOZYNE, 6000));
            float health = player.getHealth();
            Trial.psychosis(player, 4, 0);
            helper.assertTrue(player.getHealth() < health, "rejection hurts");
            MobEffectInstance slow = player.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            helper.assertTrue(slow != null && slow.getAmplifier() == 1, "slowness II in the fourth minute");
            MobEffectInstance weak = player.getEffect(MobEffects.WEAKNESS);
            helper.assertTrue(weak != null && weak.getAmplifier() == 1, "weakness II in the fourth minute");
            helper.assertTrue(player.hasEffect(MobEffects.DIG_SLOWDOWN), "mining fatigue");
            helper.assertTrue(player.hasEffect(com.benjaamonti.ripperdoc.registry.ModEffects.REJECTION), "rejection marker");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void survivingMakesAFullBorg(GameTestHelper helper) {
        int previous = RipperdocConfig.MAX_HUMANITY.get();
        RipperdocConfig.MAX_HUMANITY.set(20);
        try {
            withPlayer(helper, player -> {
                CyberwareManager.install(player, stack(ModItems.MYOMER_MUSCLE.get()), true);
                CyberwareData data = CyberwareManager.data(player);
                helper.assertTrue(data.psychosisLevel() > 0, "psychotic before");
                int normal = data.slotCapacity();

                Trial.start(player);
                Trial.complete(player);
                data = CyberwareManager.data(player);
                helper.assertTrue(data.isBorg(), "a full borg now");
                helper.assertValueEqual(data.psychosisLevel(), 0, "no cyberpsychosis");
                helper.assertValueEqual(data.slotCapacity(), FullBorg.slotCapacity(), "borg slot capacity");
                helper.assertTrue(data.slotCapacity() > normal, "more room than before");
                helper.assertValueEqual(FinalSurgery.state(player).stage(), BorgState.Stage.NONE, "trial over");
                helper.assertValueEqual(key(FinalSurgery.refusal(player)), "ripperdoc.borg.already", "it can't be done twice");

                player.getFoodData().setFoodLevel(3);
                FullBorg.tickSecond(player);
                helper.assertValueEqual(player.getFoodData().getFoodLevel(), 20, "a borg doesn't get hungry");
            });
        } finally {
            RipperdocConfig.MAX_HUMANITY.set(previous);
        }
    }

    // ---- Life as a full borg ----

    @GameTest(template = "empty", batch = BATCH)
    public static void emptyBatteryShutsABorgDown(GameTestHelper helper) {
        withSurvivor(helper, player -> {
            installAll(helper, player, ModItems.CYBERHEART.get());
            CyberwareManager.data(player).setBorg(true);
            CyberwareManager.data(player).setStoredEnergy(0);
            CyberwareManager.tickSecond(player);
            helper.assertTrue(player.isAlive(), "a borg doesn't die of an empty battery");
            helper.assertTrue(FullBorg.isShutDown(player), "it shuts down instead");

            for (int i = 0; i < RipperdocConfig.FULL_BORG_SHUTDOWN_SECONDS.get(); i++) FullBorg.tickSecond(player);
            helper.assertFalse(FullBorg.isShutDown(player), "it reboots");
            helper.assertTrue(CyberwareManager.onEmergencyPower(player), "on emergency power");
            CyberwareManager.tickSecond(player);
            helper.assertTrue(player.isAlive(), "alive on emergency power");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void potionsWearOffFasterOnABorg(GameTestHelper helper) {
        withPlayer(helper, player -> {
            CyberwareManager.ensureInitialized(player).setBorg(true);
            Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
            player.addEffect(new MobEffectInstance(MobEffects.POISON, 400), zombie);
            helper.assertValueEqual(player.getEffect(MobEffects.POISON).getDuration(), FullBorg.shortened(400),
                    "a poison from someone else is shortened");
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400));
            helper.assertValueEqual(player.getEffect(MobEffects.NIGHT_VISION).getDuration(), 400,
                    "the body's own effects stay as they are");
            zombie.discard();
        });
    }

    @GameTest(template = "empty")
    public static void potionShorteningMath(GameTestHelper helper) {
        int percent = RipperdocConfig.FULL_BORG_POTION_PERCENT.get();
        helper.assertValueEqual(FullBorg.shortened(400), Math.max(1, 400 * percent / 100), "shortened");
        helper.assertValueEqual(FullBorg.shortened(-1), -1, "infinite stays infinite");
        helper.assertValueEqual(FullBorg.shortened(1), 1, "never zero");
        helper.succeed();
    }

    // ---- The neural core ----

    @GameTest(template = "empty")
    public static void cyberpsychoDropsANeuralCore(GameTestHelper helper) {
        BlockPos at = new BlockPos(2, 2, 2);
        Cyberpsycho psycho = helper.spawn(ModEntities.CYBERPSYCHO.get(), at);
        psycho.equip();
        //? if >=26.3 {
        /*psycho.kill(helper.getLevel());
        *///?} else {
        psycho.kill();
        //?}
        helper.succeedWhen(() -> {
            AABB box = new AABB(helper.absolutePos(at)).inflate(3);
            long cores = helper.getLevel().getEntitiesOfClass(ItemEntity.class, box).stream()
                    .filter(item -> item.getItem().is(ModItems.NEURAL_CORE.get()))
                    .count();
            helper.assertValueEqual(cores, 1L, "neural cores dropped");
        });
    }

    @GameTest(template = "empty")
    public static void lesserCyberpsychoDropsNothing(GameTestHelper helper) {
        BlockPos at = new BlockPos(2, 2, 2);
        Cyberpsycho psycho = helper.spawn(ModEntities.CYBERPSYCHO.get(), at);
        psycho.makeLesser();
        psycho.equip();
        helper.assertTrue(psycho.isLesser(), "lesser");
        helper.assertTrue(psycho.getMaxHealth() < Cyberpsycho.MAX_HEALTH, "weaker than the real thing");
        //? if >=26.3 {
        /*psycho.kill(helper.getLevel());
        *///?} else {
        psycho.kill();
        //?}
        helper.runAfterDelay(10, () -> {
            AABB box = new AABB(helper.absolutePos(at)).inflate(3);
            long cores = helper.getLevel().getEntitiesOfClass(ItemEntity.class, box).stream()
                    .filter(item -> item.getItem().is(ModItems.NEURAL_CORE.get()))
                    .count();
            helper.assertValueEqual(cores, 0L, "neural cores dropped");
            helper.succeed();
        });
    }

    // ---- Iridium ----

    @GameTest(template = "empty")
    public static void forgeUpgradesTitaniumParts(GameTestHelper helper) {
        ItemStack ingot = stack(ModItems.IRIDIUM_INGOT.get());
        ItemStack arm = stack(ModItems.TITANIUM_CYBERARM_LEFT.get());
        Wear.set(arm, 300);
        ItemStack upgraded = IridiumForge.result(arm, ingot);
        helper.assertTrue(upgraded.is(ModItems.IRIDIUM_CYBERARM_LEFT.get()), "titanium arm becomes iridium, got " + upgraded);
        helper.assertValueEqual(Wear.get(upgraded), 0, "no wear on the new part");

        helper.assertTrue(IridiumForge.result(stack(ModItems.FLEXIBLE_TITANIUM_SKELETON.get()), ingot)
                .is(ModItems.FLEXIBLE_IRIDIUM_SKELETON.get()), "skeleton upgrade");
        helper.assertTrue(IridiumForge.result(stack(ModItems.TITANIUM_SKULL.get()), ingot)
                .is(ModItems.IRIDIUM_SKULL.get()), "skull upgrade");
        helper.assertTrue(IridiumForge.result(stack(ModItems.TITANIUM_MANTIS_BLADE.get()), ingot)
                .is(ModItems.IRIDIUM_MANTIS_BLADE.get()), "blade upgrade");

        helper.assertTrue(IridiumForge.result(arm, stack(Items.DIAMOND)).isEmpty(), "only iridium works");
        helper.assertTrue(IridiumForge.result(stack(Items.DIRT), ingot).isEmpty(), "only implants");
        helper.assertValueEqual(LimbTier.of(ModItems.IRIDIUM_CYBERARM_LEFT.get()), LimbTier.IRIDIUM, "limb tier");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void iridiumNeverWears(GameTestHelper helper) {
        ItemStack ingot = stack(ModItems.IRIDIUM_INGOT.get());
        ItemStack armor = stack(ModItems.SUBDERMAL_ARMOR.get());
        helper.assertTrue(Wear.canWear(armor), "plain chrome wears");
        ItemStack coated = IridiumForge.result(armor, ingot);
        helper.assertTrue(coated.is(ModItems.SUBDERMAL_ARMOR.get()), "a coating keeps the implant");
        helper.assertTrue(Boolean.TRUE.equals(coated.get(ModDataComponents.IRIDIUM_COATED.get())), "coated");
        helper.assertFalse(Wear.canWear(coated), "a coated implant doesn't wear");
        helper.assertTrue(IridiumForge.result(coated, ingot).isEmpty(), "nothing more to do with it");

        for (ItemLike part : List.of(ModItems.IRIDIUM_CYBERARM_RIGHT.get(), ModItems.IRIDIUM_CYBERLEG_LEFT.get(),
                ModItems.IRIDIUM_SKULL.get(), ModItems.FLEXIBLE_IRIDIUM_SKELETON.get(), ModItems.IRIDIUM_MANTIS_BLADE.get())) {
            helper.assertFalse(Wear.canWear(stack(part)), part.asItem() + " never wears");
            helper.assertFalse(Components.blueprintable().contains(part.asItem()), part.asItem() + " isn't built from a blueprint");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void iridiumComesFromOreAndTitanium(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (ItemLike ore : List.of(ModBlocks.DEEPSLATE_IRIDIUM_ORE_ITEM.get(), ModBlocks.END_IRIDIUM_ORE_ITEM.get())) {
            for (var type : List.of(RecipeType.SMELTING, RecipeType.BLASTING)) {
                //? if >=26.3 {
                /*var recipe = level.recipeAccess().getRecipeFor(type, new SingleRecipeInput(stack(ore)), level);
                *///?} else {
                var recipe = level.getRecipeManager().getRecipeFor(type, new SingleRecipeInput(stack(ore)), level);
                //?}
                helper.assertTrue(recipe.isPresent(), "no " + type + " recipe for " + ore.asItem());
                //? if >=26.3 {
                /*helper.assertTrue(recipe.get().value().assemble(new SingleRecipeInput(stack(ore))).is(ModItems.IRIDIUM_SCRAP.get()),
                *///?} else {
                helper.assertTrue(recipe.get().value().getResultItem(level.registryAccess()).is(ModItems.IRIDIUM_SCRAP.get()),
                //?}
                        ore.asItem() + " smelts into scrap");
            }
        }
        for (Block ore : List.of(ModBlocks.DEEPSLATE_IRIDIUM_ORE.get(), ModBlocks.END_IRIDIUM_ORE.get())) {
            List<ItemStack> drops = Block.getDrops(ore.defaultBlockState(), level, helper.absolutePos(BlockPos.ZERO), null, null,
                    stack(Items.DIAMOND_PICKAXE));
            helper.assertTrue(drops.size() == 1 && drops.get(0).is(ore.asItem()), "the ore drops itself, got " + drops);
            helper.assertFalse(stack(Items.IRON_PICKAXE).isCorrectToolForDrops(ore.defaultBlockState()),
                    "an iron pickaxe can't mine iridium");
        }
        for (String id : List.of("iridium_ingot", "iridium_block", "iridium_ingot_from_iridium_block", "iridium_forge")) {
            //? if >=26.3 {
            /*helper.assertTrue(level.recipeAccess().byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, Ripperdoc.id(id))).isPresent(), "missing recipe " + id);
            *///?} else {
            helper.assertTrue(level.getRecipeManager().byKey(Ripperdoc.id(id)).isPresent(), "missing recipe " + id);
            //?}
        }
        //? if >=26.3 {
        /*var placed = level.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE);
        *///?} else {
        var placed = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        //?}
        for (String id : List.of("ore_iridium_deepslate", "ore_iridium_end")) {
            helper.assertTrue(placed.containsKey(ResourceKey.create(Registries.PLACED_FEATURE, Ripperdoc.id(id))),
                    "missing placed feature " + id);
        }
        helper.succeed();
    }
}
