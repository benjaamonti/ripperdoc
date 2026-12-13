package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.entity.CyberZombie;
import com.benjaamonti.ripperdoc.netrun.BreachPuzzle;
import com.benjaamonti.ripperdoc.netrun.Ice;
import com.benjaamonti.ripperdoc.netrun.Netrunning;
import com.benjaamonti.ripperdoc.netrun.Quickhack;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** In-game tests for quickhacks, ICE, trace-backs and the breach protocol. */
@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NetrunningGameTests {
    /** Ticks a new player can't be hurt for. */
    private static final int SPAWN_PROTECTION = 70;

    private NetrunningGameTests() {}

    /** A survival player at the bottom of the shaft, looking up, with a powered cyberdeck. */
    @SuppressWarnings("removal")
    private static ServerPlayer hacker(GameTestHelper helper, boolean withDeck) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        CyberwareManager.install(player, new ItemStack(ModItems.INTERNAL_BATTERY.get()));
        if (withDeck) CyberwareManager.install(player, new ItemStack(ModItems.CYBERDECK.get()));
        CyberwareManager.data(player).setStoredEnergy(500);
        CyberwareManager.refresh(player);
        Vec3 feet = helper.absoluteVec(new Vec3(1.5, 1, 1.5));
        player.moveTo(feet.x, feet.y, feet.z, 0, -90);
        return player;
    }

    /** A player up the shaft with the given implants. Creative, so they don't suffer from missing parts. */
    @SafeVarargs
    @SuppressWarnings("removal")
    private static ServerPlayer victim(GameTestHelper helper, Supplier<? extends Item>... implants) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        CyberwareManager.install(player, new ItemStack(ModItems.INTERNAL_BATTERY.get()));
        for (Supplier<? extends Item> implant : implants) CyberwareManager.install(player, new ItemStack(implant.get()), true);
        CyberwareManager.data(player).setStoredEnergy(500);
        CyberwareManager.refresh(player);
        Vec3 feet = helper.absoluteVec(new Vec3(1.5, 7, 1.5));
        player.moveTo(feet.x, feet.y, feet.z, 0, 90);
        return player;
    }

    @SafeVarargs
    private static CyberZombie zombie(GameTestHelper helper, Supplier<? extends Item>... implants) {
        CyberZombie zombie = helper.spawn(ModEntities.CYBERZOMBIE.get(), new Vec3(1.5, 7, 1.5));
        zombie.setNoAi(true);
        zombie.setNoGravity(true);
        for (Supplier<? extends Item> implant : implants) zombie.implants().add(new ItemStack(implant.get()));
        return zombie;
    }

    private static void cleanUp(ServerPlayer... players) {
        for (ServerPlayer player : players) player.level().getServer().getPlayerList().remove(player);
    }

    @GameTest(template = "shaft")
    public static void quickhacksNeedACyberdeckAndImplantsToHack(GameTestHelper helper) {
        ServerPlayer noDeck = hacker(helper, false);
        CyberZombie zombie = zombie(helper, ModItems.CYBEREYES);
        helper.assertValueEqual(Netrunning.cast(noDeck, zombie, Quickhack.PING, -1), Netrunning.Result.NO_CYBERDECK, "no cyberdeck");
        cleanUp(noDeck);

        ServerPlayer hacker = hacker(helper, true);
        Pig pig = helper.spawn(EntityType.PIG, new Vec3(1.5, 4, 1.5));
        pig.setNoAi(true);
        helper.assertValueEqual(Netrunning.cast(hacker, pig, Quickhack.PING, -1), Netrunning.Result.NOT_IMPLANTED, "a pig");

        CyberZombie noEyes = zombie(helper, ModItems.BONELACING);
        helper.assertValueEqual(Netrunning.cast(hacker, noEyes, Quickhack.REBOOT_OPTICS, -1), Netrunning.Result.MISSING_SYSTEM,
                "reboot optics needs eye implants");
        helper.assertValueEqual(Netrunning.cast(hacker, zombie, Quickhack.SHUTDOWN, 0), Netrunning.Result.MISSING_SYSTEM,
                "mobs can't have one implant shut down");
        cleanUp(hacker);
        helper.succeed();
    }

    @GameTest(template = "shaft")
    public static void shortCircuitUploadsAndHurtsAnImplantedZombie(GameTestHelper helper) {
        ServerPlayer hacker = hacker(helper, true);
        CyberZombie zombie = zombie(helper, ModItems.CYBEREYES, ModItems.BONELACING, ModItems.HUDLENS);
        float health = zombie.getHealth();
        helper.assertValueEqual(Netrunning.cast(hacker, zombie, Quickhack.SHORT_CIRCUIT, -1), Netrunning.Result.STARTED, "cast");
        helper.assertValueEqual(Netrunning.ram(hacker), Netrunning.maxRam() - Quickhack.SHORT_CIRCUIT.ram(), "RAM spent");
        helper.assertValueEqual(Netrunning.cast(hacker, zombie, Quickhack.PING, -1), Netrunning.Result.BUSY, "one upload at a time");
        helper.assertValueEqual(Netrunning.upload(hacker).total(), Quickhack.SHORT_CIRCUIT.uploadTicks(), "no ICE, no delay");
        helper.assertTrue(zombie.getHealth() == health, "nothing happens before the upload ends");
        helper.runAfterDelay(Quickhack.SHORT_CIRCUIT.uploadTicks() + 2, () -> {
            helper.assertTrue(zombie.getHealth() <= health - 5, "2 damage plus 1 per implant, got " + (health - zombie.getHealth()));
            helper.assertFalse(Netrunning.isBusy(hacker), "upload finished");
            cleanUp(hacker);
            helper.succeed();
        });
    }

    @GameTest(template = "shaft", timeoutTicks = 200)
    public static void iceSlowsUploadsAndBlackIceBurnsTheHacker(GameTestHelper helper) {
        helper.assertValueEqual(Ice.uploadTicks(20, Ice.NONE), 20, "no ICE");
        helper.assertValueEqual(Ice.uploadTicks(20, Ice.BLACK), 50, "black ICE");
        helper.assertFalse(Ice.blocks(Ice.NONE, 0.0f), "no ICE never blocks");
        helper.assertTrue(Ice.blocks(Ice.BLACK, 0.44f), "black ICE blocks a low roll");
        helper.assertFalse(Ice.blocks(Ice.BLACK, 0.46f), "black ICE lets a high roll through");

        ServerPlayer hacker = hacker(helper, true);
        CyberZombie zombie = zombie(helper, ModItems.CYBEREYES, ModItems.BLACK_ICE);
        helper.assertValueEqual(Ice.tier(zombie), Ice.BLACK, "zombie's ICE");
        // New players can't be hurt for their first few seconds.
        helper.runAfterDelay(SPAWN_PROTECTION, () -> {
            helper.assertValueEqual(Netrunning.cast(hacker, zombie, Quickhack.PING, -1), Netrunning.Result.STARTED, "cast");
            Netrunning.Upload upload = Netrunning.upload(hacker);
            helper.assertValueEqual(upload.total(), Ice.uploadTicks(Quickhack.PING.uploadTicks(), Ice.BLACK), "upload time");
            float health = hacker.getHealth();
            Netrunning.complete(upload, 0.0f);
            helper.assertFalse(zombie.hasEffect(MobEffects.GLOWING), "the ping was stopped");
            helper.assertValueEqual(hacker.getHealth(), health - Ice.FEEDBACK_DAMAGE, "black ICE feedback");
            helper.assertTrue(hacker.hasEffect(MobEffects.GLOWING), "the hacker is marked");
            helper.assertFalse(Netrunning.isBusy(hacker), "upload over");
            cleanUp(hacker);
            helper.succeed();
        });
    }

    @GameTest(template = "shaft")
    public static void hackingPlayersFollowsTheServerSetting(GameTestHelper helper) {
        //? if >=26.3 {
        /*helper.getLevel().getGameRules().set(net.minecraft.world.level.gamerules.GameRules.PVP, true, helper.getLevel().getServer());
        *///?} else {
        helper.getLevel().getServer().setPvpAllowed(true);
        //?}
        ServerPlayer hacker = hacker(helper, true);
        ServerPlayer victim = victim(helper, ModItems.CYBEREYES);
        boolean before = RipperdocConfig.NETRUN_PVP.get();
        try {
            RipperdocConfig.NETRUN_PVP.set(false);
            helper.assertValueEqual(Netrunning.cast(hacker, victim, Quickhack.PING, -1), Netrunning.Result.PVP_DISABLED, "turned off");
            RipperdocConfig.NETRUN_PVP.set(true);
            helper.assertValueEqual(Netrunning.cast(hacker, victim, Quickhack.PING, -1), Netrunning.Result.STARTED, "turned on");
        } finally {
            RipperdocConfig.NETRUN_PVP.set(before);
        }
        cleanUp(hacker, victim);
        helper.succeed();
    }

    @GameTest(template = "shaft")
    public static void aTraceRevealsTheHackerAndACyberdeckCutsThemOff(GameTestHelper helper) {
        //? if >=26.3 {
        /*helper.getLevel().getGameRules().set(net.minecraft.world.level.gamerules.GameRules.PVP, true, helper.getLevel().getServer());
        *///?} else {
        helper.getLevel().getServer().setPvpAllowed(true);
        //?}
        ServerPlayer hacker = hacker(helper, true);
        ServerPlayer bare = victim(helper, ModItems.CYBEREYES);
        helper.assertValueEqual(Netrunning.trace(bare), Netrunning.TraceResult.NOTHING, "nothing coming in");
        helper.assertValueEqual(Netrunning.cast(hacker, bare, Quickhack.REBOOT_OPTICS, -1), Netrunning.Result.STARTED, "cast");
        helper.assertValueEqual(Netrunning.trace(bare), Netrunning.TraceResult.NO_GEAR, "no cyberdeck or ICE");
        Netrunning.complete(Netrunning.upload(hacker), 0.99f);
        helper.assertTrue(bare.hasEffect(MobEffects.BLINDNESS), "reboot optics blinds");
        cleanUp(bare);

        ServerPlayer netrunner = victim(helper, ModItems.CYBEREYES, ModItems.CYBERDECK);
        // Running a creative victim would make the trace free.
        netrunner.setGameMode(GameType.SURVIVAL);
        netrunner.getAbilities().invulnerable = true;
        helper.assertValueEqual(Netrunning.cast(hacker, netrunner, Quickhack.REBOOT_OPTICS, -1), Netrunning.Result.STARTED, "cast");
        helper.assertValueEqual(Netrunning.trace(netrunner), Netrunning.TraceResult.CUT, "cut off");
        helper.assertFalse(Netrunning.isBusy(hacker), "the upload is gone");
        helper.assertTrue(hacker.hasEffect(MobEffects.GLOWING), "the hacker is marked");
        helper.assertValueEqual(Netrunning.ram(netrunner), Netrunning.maxRam() - Netrunning.TRACE_RAM, "trace RAM");
        cleanUp(hacker, netrunner);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void breachPuzzlesAreSolvableAndFollowTheRules(GameTestHelper helper) {
        RandomSource random = RandomSource.create(42);
        for (int n = 0; n < 50; n++) {
            BreachPuzzle puzzle = BreachPuzzle.generate(random);
            for (int d = 0; d < puzzle.daemons().size(); d++) {
                List<Integer> solution = puzzle.solutions().get(d);
                helper.assertTrue(BreachPuzzle.isLegal(solution, BreachPuzzle.BUFFER), "solution " + d + " is legal");
                helper.assertTrue(puzzle.solved(solution)[d], "solution " + d + " runs its daemon");
            }
        }
        helper.assertFalse(BreachPuzzle.isLegal(List.of(5), BreachPuzzle.BUFFER), "the first pick comes from the top row");
        helper.assertFalse(BreachPuzzle.isLegal(List.of(2, 2), BreachPuzzle.BUFFER), "no cell twice");
        helper.assertTrue(BreachPuzzle.isLegal(List.of(2, 17, 15), BreachPuzzle.BUFFER), "top row, its column, that row");
        helper.assertFalse(BreachPuzzle.isLegal(List.of(2, 16), BreachPuzzle.BUFFER), "second pick off the column");
        helper.assertFalse(BreachPuzzle.isLegal(List.of(0, 5, 6, 1, 2, 7, 8), BreachPuzzle.BUFFER), "longer than the buffer");
        helper.succeed();
    }

    @GameTest(template = "shaft")
    public static void aBreachExposesImplantsForAShutdown(GameTestHelper helper) {
        //? if >=26.3 {
        /*helper.getLevel().getGameRules().set(net.minecraft.world.level.gamerules.GameRules.PVP, true, helper.getLevel().getServer());
        *///?} else {
        helper.getLevel().getServer().setPvpAllowed(true);
        //?}
        ServerPlayer hacker = hacker(helper, true);
        ServerPlayer victim = victim(helper, ModItems.CYBEREYES, ModItems.NEURAL_CONTEXTUALIZER);
        helper.assertValueEqual(Netrunning.cast(hacker, victim, Quickhack.SHUTDOWN, 0), Netrunning.Result.NOT_EXPOSED, "breach first");

        helper.assertValueEqual(Netrunning.cast(hacker, victim, Quickhack.BREACH, -1), Netrunning.Result.STARTED, "breach");
        Netrunning.Breach breach = Netrunning.breach(hacker);
        boolean[] bad = Netrunning.submitBreach(hacker, breach.session(), List.of(5));
        helper.assertFalse(bad[BreachPuzzle.EXPOSE], "an illegal answer runs nothing");
        helper.assertFalse(Netrunning.isExposed(hacker, victim), "not exposed");

        helper.assertValueEqual(Netrunning.cast(hacker, victim, Quickhack.BREACH, -1), Netrunning.Result.STARTED, "breach again");
        breach = Netrunning.breach(hacker);
        boolean[] solved = Netrunning.submitBreach(hacker, breach.session(), breach.puzzle().solutions().get(BreachPuzzle.EXPOSE));
        helper.assertTrue(solved[BreachPuzzle.EXPOSE], "expose daemon ran");
        helper.assertTrue(Netrunning.isExposed(hacker, victim), "exposed");

        List<ItemStack> candidates = Netrunning.shutdownCandidates(victim);
        int index = -1;
        for (int i = 0; i < candidates.size(); i++) {
            if (candidates.get(i).is(ModItems.NEURAL_CONTEXTUALIZER.get())) index = i;
        }
        helper.assertTrue(index >= 0, "the contextualizer can be picked");
        helper.assertFalse(candidates.stream().anyMatch(stack -> stack.is(ModItems.CYBEREYES.get())), "body parts can't be picked");
        helper.assertValueEqual(Netrunning.cost(hacker, victim, Quickhack.SHUTDOWN), Quickhack.SHUTDOWN.ram() - 1, "exposed discount");
        helper.assertValueEqual(Netrunning.cast(hacker, victim, Quickhack.SHUTDOWN, index), Netrunning.Result.STARTED, "shutdown");
        Netrunning.complete(Netrunning.upload(hacker), 0.99f);

        ItemStack installed = CyberwareManager.data(victim).findInstalled(ModItems.NEURAL_CONTEXTUALIZER.get());
        helper.assertTrue(ImplantItem.isJammed(installed), "shut down");
        helper.assertFalse(ImplantItem.isEnabled(installed), "not working");
        for (int i = 0; i < Quickhack.SHUTDOWN_SECONDS; i++) CyberwareManager.tickSecond(victim);
        helper.assertFalse(ImplantItem.isJammed(installed), "back after the shutdown");
        helper.assertTrue(ImplantItem.isEnabled(installed), "working again");
        cleanUp(hacker, victim);
        helper.succeed();
    }

    @GameTest(template = "shaft", timeoutTicks = 200)
    public static void aFailedBreachAgainstBlackIceBurns(GameTestHelper helper) {
        ServerPlayer hacker = hacker(helper, true);
        CyberZombie zombie = zombie(helper, ModItems.CYBEREYES, ModItems.BLACK_ICE);
        helper.runAfterDelay(SPAWN_PROTECTION, () -> {
            helper.assertValueEqual(Netrunning.cast(hacker, zombie, Quickhack.BREACH, -1), Netrunning.Result.STARTED, "breach");
            float health = hacker.getHealth();
            Netrunning.expireBreach(hacker);
            helper.assertValueEqual(hacker.getHealth(), health - Ice.FEEDBACK_DAMAGE, "burned");
            helper.assertFalse(Netrunning.isBusy(hacker), "breach over");
            cleanUp(hacker);
            helper.succeed();
        });
    }
}
