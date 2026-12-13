package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.borg.FullBorg;
import com.benjaamonti.ripperdoc.cyberware.BodySlot;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager.Grip;
import com.benjaamonti.ripperdoc.cyberware.Essential;
import com.benjaamonti.ripperdoc.machine.ChargerBlockEntity;
import com.benjaamonti.ripperdoc.npc.RipperdocNpc;
import com.benjaamonti.ripperdoc.registry.ModBlocks;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import com.benjaamonti.ripperdoc.registry.ModItems;
import com.benjaamonti.ripperdoc.surgery.SurgeryChamberBlock;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Cyberlimbs without power never leave a player stuck: a dead cyberarm still eats, opens things and
 * fights, only weakly, and a hand with no arm at all can still reach a surgery chamber or a ripperdoc.
 */
@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class UnpoweredLimbGameTests {
    private UnpoweredLimbGameTests() {}

    private static final String BATCH = "unpowered_limbs";

    @SuppressWarnings("removal")
    private static void withPlayer(GameTestHelper helper, Consumer<ServerPlayer> test) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        try {
            CyberwareManager.ensureInitialized(player);
            test.accept(player);
            helper.succeed();
        } finally {
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
    }

    private static void install(ServerPlayer player, Supplier<? extends Item> item) {
        CyberwareManager.install(player, new ItemStack(item.get()), true);
    }

    /** Two iron cyberarms and nothing to power them. */
    private static void deadArms(ServerPlayer player) {
        install(player, ModItems.CYBERARM_LEFT);
        install(player, ModItems.CYBERARM_RIGHT);
        CyberwareManager.data(player).setStoredEnergy(0);
        CyberwareManager.tickSecond(player);
        player.removeAllEffects();
    }

    /** Takes both arms out with nothing in their place. */
    private static void noArms(ServerPlayer player) {
        CyberwareData data = CyberwareManager.data(player);
        while (!data.get(BodySlot.ARM).isEmpty()) data.remove(BodySlot.ARM, 0);
        CyberwareManager.refresh(player);
    }

    /** True if right-clicking the block with the main hand goes through, as far as the body is concerned. */
    private static boolean canUseBlock(ServerPlayer player, BlockPos pos) {
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        return !NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, pos, hit)).isCanceled();
    }

    private static boolean canUseItem(ServerPlayer player) {
        return !NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(player, InteractionHand.MAIN_HAND)).isCanceled();
    }

    private static boolean canTalkTo(ServerPlayer player, net.minecraft.world.entity.Entity target) {
        //? if >=26.3 {
        /*PlayerInteractEvent.EntityInteract event = new PlayerInteractEvent.EntityInteract(player, InteractionHand.MAIN_HAND, target, target.position());
        *///?} else {
        PlayerInteractEvent.EntityInteract event = new PlayerInteractEvent.EntityInteract(player, InteractionHand.MAIN_HAND, target);
        //?}
        return !NeoForge.EVENT_BUS.post(event).isCanceled();
    }

    private static boolean canAttack(ServerPlayer player, net.minecraft.world.entity.Entity target) {
        return !NeoForge.EVENT_BUS.post(new AttackEntityEvent(player, target)).isCanceled();
    }

    private static float digSpeed(ServerPlayer player, BlockState state, BlockPos pos) {
        //? if >=26.3 {
        /*return player.getDestroySpeed(state, pos);
        *///?} else {
        return player.getDigSpeed(state, pos);
        //?}
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void deadCyberarmsStillOpenThingsAndEat(GameTestHelper helper) {
        withPlayer(helper, player -> {
            deadArms(player);
            CyberwareData data = CyberwareManager.data(player);
            helper.assertFalse(data.hasWorkingEssential(Essential.RIGHT_ARM), "the right arm has no power");
            helper.assertValueEqual(CyberwareManager.grip(player, true), Grip.WEAK, "a dead cyberarm is weak");
            helper.assertTrue(CyberwareManager.canUseHand(player, true) && CyberwareManager.canUseHand(player, false),
                    "but both hands still work");

            BlockPos chest = helper.absolutePos(new BlockPos(1, 1, 1));
            helper.getLevel().setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
            helper.assertTrue(canUseBlock(player, chest), "a chest can be opened");
            BlockPos generator = helper.absolutePos(new BlockPos(2, 1, 1));
            helper.getLevel().setBlockAndUpdate(generator, ModBlocks.COMBUSTION_GENERATOR.get().defaultBlockState());
            helper.assertTrue(canUseBlock(player, generator), "so can the combustion generator");
            helper.assertTrue(canUseItem(player), "items can be used");
            Pig pig = helper.spawn(EntityType.PIG, new BlockPos(1, 1, 2));
            helper.assertTrue(canAttack(player, pig), "and creatures hit");

            player.getFoodData().setFoodLevel(10);
            ItemStack bread = new ItemStack(Items.BREAD, 4);
            player.setItemInHand(InteractionHand.MAIN_HAND, bread);
            player.gameMode.useItem(player, player.level(), bread, InteractionHand.MAIN_HAND);
            helper.assertTrue(player.isUsingItem(), "bread can be eaten");
            player.stopUsingItem();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void deadCyberarmsMineAndHitWeakly(GameTestHelper helper) {
        withPlayer(helper, player -> {
            BlockState stone = Blocks.STONE.defaultBlockState();
            BlockPos pos = helper.absolutePos(BlockPos.ZERO);
            float natural = digSpeed(player, stone, pos);
            deadArms(player);
            float weak = digSpeed(player, stone, pos);
            double expected = natural * RipperdocConfig.UNPOWERED_ARM_MINING.get();
            helper.assertTrue(weak > 0 && Math.abs(weak - expected) < 1.0e-4,
                    "a dead cyberarm still digs, at " + weak + " instead of " + natural);

            Pig pig = helper.spawn(EntityType.PIG, new BlockPos(1, 1, 1));
            float before = pig.getHealth();
            pig.hurt(player.damageSources().playerAttack(player), 4.0f);
            float dealt = before - pig.getHealth();
            helper.assertTrue(Math.abs(dealt - 4.0f * RipperdocConfig.UNPOWERED_ARM_DAMAGE.get()) < 1.0e-4,
                    "a blow from a dead cyberarm lands weakly, dealt " + dealt);
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void poweredCyberarmsHitAtFullStrength(GameTestHelper helper) {
        withPlayer(helper, player -> {
            install(player, ModItems.INTERNAL_BATTERY);
            install(player, ModItems.CYBERARM_LEFT);
            install(player, ModItems.CYBERARM_RIGHT);
            CyberwareManager.data(player).setStoredEnergy(3000);
            CyberwareManager.tickSecond(player);
            player.removeAllEffects();
            helper.assertValueEqual(CyberwareManager.grip(player, true), Grip.FULL, "a powered cyberarm works fully");

            Pig pig = helper.spawn(EntityType.PIG, new BlockPos(1, 1, 1));
            float before = pig.getHealth();
            pig.hurt(player.damageSources().playerAttack(player), 4.0f);
            helper.assertTrue(Math.abs(before - pig.getHealth() - 4.0f) < 1.0e-4, "a powered arm hits in full");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void withNoArmsOnlyTheChamberAnswers(GameTestHelper helper) {
        withPlayer(helper, player -> {
            noArms(player);
            helper.assertValueEqual(CyberwareManager.grip(player, true), Grip.NONE, "no arm, no grip");
            helper.assertFalse(CyberwareManager.canUseHand(player, true), "the hand can't be used");

            BlockPos chest = helper.absolutePos(new BlockPos(0, 1, 4));
            helper.getLevel().setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
            helper.assertFalse(canUseBlock(player, chest), "a chest stays shut");
            helper.assertFalse(canUseItem(player), "nothing can be used");
            Pig pig = helper.spawn(EntityType.PIG, new BlockPos(0, 1, 5));
            helper.assertFalse(canAttack(player, pig), "or hit");
            helper.assertFalse(canTalkTo(player, pig), "or touched");

            SurgeryChamberBlock block = ModBlocks.SURGERY_CHAMBER.get();
            SurgeryChamberBlock.Machine machine = new SurgeryChamberBlock.Machine(helper.absolutePos(new BlockPos(1, 1, 0)), Direction.SOUTH);
            for (int x = 0; x < 3; x++) {
                for (int y = 0; y < 3; y++) {
                    for (int z = 0; z < 3; z++) helper.getLevel().setBlockAndUpdate(machine.part(x, y, z), block.part(Direction.SOUTH, x, y, z));
                }
            }
            helper.assertTrue(canUseBlock(player, machine.part(2, 1, 0)), "the chamber's screens still work, so the surgery can be planned");
            helper.assertTrue(canUseBlock(player, machine.bed()), "and you can lie down on its table");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void withNoArmsARipperdocStillTrades(GameTestHelper helper) {
        withPlayer(helper, player -> {
            noArms(player);
            RipperdocNpc npc = helper.spawn(ModEntities.RIPPERDOC.get(), new BlockPos(1, 1, 1));
            helper.assertTrue(canTalkTo(player, npc), "the ripperdoc still talks to you");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void deadCyberlegsStillClimbOneBlock(GameTestHelper helper) {
        withPlayer(helper, player -> {
            double jump = player.getAttributeValue(Attributes.JUMP_STRENGTH);
            install(player, ModItems.CYBERLEG_LEFT);
            install(player, ModItems.CYBERLEG_RIGHT);
            CyberwareManager.data(player).setStoredEnergy(0);
            CyberwareManager.tickSecond(player);
            player.removeAllEffects();
            CyberwareData data = CyberwareManager.data(player);
            helper.assertFalse(data.hasWorkingEssential(Essential.LEFT_LEG), "the legs have no power");
            double dead = player.getAttributeValue(Attributes.JUMP_STRENGTH);
            helper.assertTrue(Math.abs(dead - jump * (1 - CyberwareManager.UNPOWERED_LEGS_JUMP_LOSS)) < 1.0e-6,
                    "dead legs keep most of the jump, got " + dead + " of " + jump);
            helper.assertTrue(maxJumpHeight(dead) >= 1.0, "enough to step up a block, " + maxJumpHeight(dead));

            while (!data.get(BodySlot.LEG).isEmpty()) data.remove(BodySlot.LEG, 0);
            CyberwareManager.refresh(player);
            helper.assertValueEqual(player.getAttributeValue(Attributes.JUMP_STRENGTH), 0.0, "with no legs at all there's no jump");
        });
    }

    /** How high a jump of this strength goes, with the game's gravity and drag. */
    private static double maxJumpHeight(double velocity) {
        double y = 0;
        double peak = 0;
        for (int tick = 0; tick < 40; tick++) {
            y += velocity;
            peak = Math.max(peak, y);
            velocity = (velocity - 0.08) * 0.98;
        }
        return peak;
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aRebootedBorgCanUseItsDeadArms(GameTestHelper helper) {
        withPlayer(helper, player -> {
            install(player, ModItems.INTERNAL_BATTERY);
            install(player, ModItems.CYBERHEART);
            install(player, ModItems.CYBERARM_LEFT);
            install(player, ModItems.CYBERARM_RIGHT);
            CyberwareManager.data(player).setBorg(true);
            CyberwareManager.data(player).setStoredEnergy(0);
            CyberwareManager.tickSecond(player);
            helper.assertTrue(player.isAlive(), "a borg doesn't die of an empty battery");
            helper.assertTrue(FullBorg.isShutDown(player), "an empty borg shuts down");

            // Standing on a charger needs no hands, so it brings a shut down borg back.
            BlockPos chargerPos = helper.absolutePos(new BlockPos(1, 1, 1));
            helper.getLevel().setBlockAndUpdate(chargerPos, ModBlocks.CHARGER.get().defaultBlockState());
            //? if >=26.3 {
            /*ChargerBlockEntity charger = helper.getBlockEntity(new BlockPos(1, 1, 1), ChargerBlockEntity.class);
            *///?} else {
            ChargerBlockEntity charger = helper.getBlockEntity(new BlockPos(1, 1, 1));
            //?}
            charger.energy().receiveEnergy(ChargerBlockEntity.CAPACITY, false);
            player.moveTo(chargerPos.getX() + 0.5, chargerPos.getY() + 1, chargerPos.getZ() + 0.5);
            charger.chargeNow(helper.getLevel());
            helper.assertTrue(CyberwareManager.data(player).storedEnergy() > 0, "the charger tops up a borg that's shut down");

            CyberwareManager.data(player).setStoredEnergy(0);
            for (int i = 0; i < RipperdocConfig.FULL_BORG_SHUTDOWN_SECONDS.get(); i++) FullBorg.tickSecond(player);
            helper.assertFalse(FullBorg.isShutDown(player), "it reboots");
            CyberwareManager.tickSecond(player);
            helper.assertValueEqual(CyberwareManager.grip(player, true), Grip.WEAK, "its arms still have no power");
            helper.assertTrue(CyberwareManager.canUseHand(player, true), "but it can use them to get some");
        });
    }
}
