package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager.InstallResult;
import com.benjaamonti.ripperdoc.cyberware.LimbTier;
import com.benjaamonti.ripperdoc.implant.Crawling;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Limb tiers, the Linear Frame, the Titanium Skull and the flexible titanium skeleton. */
@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CyberneticsGameTests {
    /** New players can't be hurt for their first few seconds. */
    private static final int SPAWN_PROTECTION = 70;

    private CyberneticsGameTests() {}

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }

    private static void powered(ServerPlayer player) {
        CyberwareManager.install(player, new ItemStack(ModItems.INTERNAL_BATTERY.get()));
        CyberwareManager.install(player, new ItemStack(ModItems.METABOLIC_GENERATOR.get()));
        CyberwareManager.data(player).setStoredEnergy(1000);
        CyberwareManager.refresh(player);
    }

    private static InstallResult install(ServerPlayer player, Supplier<? extends Item> item) {
        return CyberwareManager.install(player, new ItemStack(item.get()), true).result();
    }

    private static void cleanUp(ServerPlayer... players) {
        for (ServerPlayer player : players) player.level().getServer().getPlayerList().remove(player);
    }

    @GameTest(template = "empty")
    public static void limbTiersGetStrongerWithBetterMetal(GameTestHelper helper) {
        helper.assertValueEqual(LimbTier.of(ModItems.COPPER_CYBERARM_LEFT.get()), LimbTier.COPPER, "copper arm tier");
        helper.assertValueEqual(LimbTier.of(ModItems.CYBERLEG_RIGHT.get()), LimbTier.IRON, "iron leg tier");
        helper.assertValueEqual(LimbTier.of(ModItems.TITANIUM_CYBERLEG_LEFT.get()), LimbTier.TITANIUM, "titanium leg tier");

        ServerPlayer player = player(helper);
        powered(player);
        double[] damage = new double[3];
        double[] speed = new double[3];
        List<List<Supplier<? extends Item>>> tiers = List.of(
                List.of(ModItems.COPPER_CYBERARM_RIGHT, ModItems.COPPER_CYBERLEG_LEFT, ModItems.COPPER_CYBERLEG_RIGHT),
                List.of(ModItems.CYBERARM_RIGHT, ModItems.CYBERLEG_LEFT, ModItems.CYBERLEG_RIGHT),
                List.of(ModItems.TITANIUM_CYBERARM_RIGHT, ModItems.TITANIUM_CYBERLEG_LEFT, ModItems.TITANIUM_CYBERLEG_RIGHT));
        for (int i = 0; i < tiers.size(); i++) {
            for (Supplier<? extends Item> limb : tiers.get(i)) {
                helper.assertValueEqual(install(player, limb), InstallResult.SUCCESS, "install " + limb.get());
            }
            CyberwareManager.tickSecond(player);
            // Three new limbs cost enough humanity for a bout of weakness; only the limbs count here.
            player.removeAllEffects();
            damage[i] = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            speed[i] = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        }
        helper.assertTrue(damage[0] < damage[1] && damage[1] < damage[2], "arm damage by tier: " + List.of(damage[0], damage[1], damage[2]));
        helper.assertTrue(speed[0] < speed[1] && speed[1] < speed[2], "leg speed by tier: " + List.of(speed[0], speed[1], speed[2]));
        helper.assertValueEqual(player.getAttributeValue(Attributes.ARMOR), 3.0, "three titanium limbs give an armor point each");
        cleanUp(player);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armUpgradesFitAnyTier(GameTestHelper helper) {
        for (Supplier<? extends Item> arm : List.of(ModItems.COPPER_CYBERARM_LEFT, ModItems.TITANIUM_CYBERARM_RIGHT)) {
            ServerPlayer player = player(helper);
            helper.assertValueEqual(install(player, ModItems.RETRACTABLE_CLAWS), InstallResult.MISSING_REQUIREMENT, "claws need an arm");
            helper.assertValueEqual(install(player, arm), InstallResult.SUCCESS, "arm " + arm.get());
            helper.assertValueEqual(install(player, ModItems.RETRACTABLE_CLAWS), InstallResult.SUCCESS, "claws on " + arm.get());
            cleanUp(player);
        }
        ServerPlayer runner = player(helper);
        helper.assertValueEqual(install(runner, ModItems.TITANIUM_CYBERLEG_LEFT), InstallResult.SUCCESS, "titanium leg");
        helper.assertValueEqual(install(runner, ModItems.FALL_BRACERS), InstallResult.SUCCESS, "fall bracers on a titanium leg");
        cleanUp(runner);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void linearFrameIsDeadWeightWithoutPower(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        helper.assertValueEqual(install(player, ModItems.LINEAR_FRAME), InstallResult.SUCCESS, "frame");
        CyberwareManager.tickSecond(player);
        helper.assertTrue(player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "an unpowered frame slows you");
        helper.assertValueEqual(player.getMaxHealth(), 20.0f, "no bonus health unpowered");

        powered(player);
        CyberwareManager.tickSecond(player);
        helper.assertValueEqual(player.getMaxHealth(), 28.0f, "powered frame health");
        helper.assertValueEqual(player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0.6, "powered frame knockback resistance");
        cleanUp(player);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void skeletonsAndSkullFollowTheRules(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        helper.assertValueEqual(install(player, ModItems.TITANIUM_SKULL), InstallResult.MISSING_REQUIREMENT, "the skull needs a frame or skeleton");
        helper.assertValueEqual(install(player, ModItems.FLEXIBLE_TITANIUM_SKELETON), InstallResult.SUCCESS, "skeleton");
        helper.assertValueEqual(install(player, ModItems.LINEAR_FRAME), InstallResult.INCOMPATIBLE, "frame with skeleton");
        helper.assertValueEqual(install(player, ModItems.CITRATE_ENHANCEMENT), InstallResult.INCOMPATIBLE, "citrate with skeleton");
        helper.assertValueEqual(install(player, ModItems.TITANIUM_SKULL), InstallResult.SUCCESS, "skull on the skeleton");
        cleanUp(player);

        ServerPlayer framed = player(helper);
        helper.assertValueEqual(install(framed, ModItems.LINEAR_FRAME), InstallResult.SUCCESS, "frame");
        helper.assertValueEqual(install(framed, ModItems.TITANIUM_SKULL), InstallResult.SUCCESS, "skull on the frame");
        cleanUp(framed);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void titaniumBonesSoftenHits(GameTestHelper helper) {
        ServerPlayer plain = player(helper);
        ServerPlayer flexible = player(helper);
        install(flexible, ModItems.FLEXIBLE_TITANIUM_SKELETON);
        install(flexible, ModItems.TITANIUM_SKULL);
        helper.runAfterDelay(SPAWN_PROTECTION, () -> {
            plain.causeFallDamage(10.0f, 1.0f, plain.damageSources().fall());
            flexible.causeFallDamage(10.0f, 1.0f, flexible.damageSources().fall());
            float plainLoss = plain.getMaxHealth() - plain.getHealth();
            float flexibleLoss = flexible.getMaxHealth() - flexible.getHealth();
            helper.assertValueEqual(plainLoss, 7.0f, "plain fall damage");
            //? if >=26.3 {
            /*// Minecraft 26.3 rounds fall damage down instead of up: 2.8 hearts of damage is 2.
            helper.assertValueEqual(flexibleLoss, 2.0f, "fall damage with the flexible skeleton");
            *///?} else {
            helper.assertValueEqual(flexibleLoss, 3.0f, "fall damage with the flexible skeleton");
            //?}

            flexible.invulnerableTime = 0;
            flexible.setHealth(flexible.getMaxHealth());
            flexible.hurt(flexible.damageSources().flyIntoWall(), 6.0f);
            helper.assertValueEqual(flexible.getHealth(), flexible.getMaxHealth(), "the skull shrugs off a wall");
            cleanUp(plain, flexible);
            helper.succeed();
        });
    }

    @GameTest(template = "shaft")
    public static void flexibleSkeletonCrawlsIntoGaps(GameTestHelper helper) {
        // A gap one block high just south of the player: open at the feet, a block at head height.
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                for (int y = 1; y < 4; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
            }
        }
        helper.setBlock(new BlockPos(1, 2, 1), Blocks.STONE);
        helper.setBlock(new BlockPos(1, 2, 2), Blocks.STONE);

        ServerPlayer plain = player(helper);
        ServerPlayer flexible = player(helper);
        install(flexible, ModItems.FLEXIBLE_TITANIUM_SKELETON);
        Vec3 start = helper.absoluteVec(new Vec3(1.5, 1, 0.5));
        for (ServerPlayer player : List.of(plain, flexible)) {
            player.moveTo(start.x, start.y, start.z, 0, 0);
            player.setOnGround(true);
            player.setShiftKeyDown(true);
        }
        helper.assertTrue(Crawling.gapAhead(flexible), "the gap is ahead");

        tick(plain);
        tick(flexible);
        helper.assertTrue(plain.getForcedPose() == null, "no skeleton, no crawling");
        helper.assertValueEqual(flexible.getForcedPose(), Pose.SWIMMING, "the skeleton drops to a crawl");

        // Inside the gap there's no room to stand, so letting go of sneak keeps you down.
        Vec3 inside = helper.absoluteVec(new Vec3(1.5, 1, 1.5));
        flexible.moveTo(inside.x, inside.y, inside.z, 0, 0);
        flexible.setShiftKeyDown(false);
        helper.assertFalse(Crawling.fits(flexible, Pose.CROUCHING), "no room to crouch in the gap");
        helper.assertTrue(Crawling.fits(flexible, Pose.SWIMMING), "room to crawl in the gap");
        tick(flexible);
        helper.assertValueEqual(flexible.getForcedPose(), Pose.SWIMMING, "still crawling in the gap");

        // Back out in the open, you stand up.
        flexible.moveTo(start.x, start.y, start.z, 0, 0);
        tick(flexible);
        helper.assertTrue(flexible.getForcedPose() == null, "standing again in the open");
        cleanUp(plain, flexible);
        helper.succeed();
    }

    /** Runs the end-of-tick handler for one player. */
    private static void tick(ServerPlayer player) {
        Crawling.onPlayerTick(new PlayerTickEvent.Post(player));
    }
}
