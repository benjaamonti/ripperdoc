package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cannon.ArcCannon;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager.InstallResult;
import com.benjaamonti.ripperdoc.cyberware.LimbTier;
import com.benjaamonti.ripperdoc.implant.ArmUpgrades;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.Holder;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The arm weapons from Cybernetics: drill fist, firestarter, pneumatic wrist, ripper claw, arc cannon, heavy knuckles and mantis blades. */
@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ArmWeaponGameTests {
    private ArmWeaponGameTests() {}

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }

    /** A player with power and a right cyberarm, the arm behind the main hand. */
    private static ServerPlayer armed(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        CyberwareManager.install(player, new ItemStack(ModItems.INTERNAL_BATTERY.get()));
        CyberwareManager.install(player, new ItemStack(ModItems.METABOLIC_GENERATOR.get()));
        CyberwareManager.install(player, new ItemStack(ModItems.CYBERARM_RIGHT.get()), true);
        CyberwareManager.data(player).setStoredEnergy(3000);
        CyberwareManager.refresh(player);
        return player;
    }

    private static InstallResult install(ServerPlayer player, Supplier<? extends Item> item) {
        return CyberwareManager.install(player, new ItemStack(item.get()), true).result();
    }

    private static void settle(ServerPlayer player) {
        CyberwareManager.tickSecond(player);
        ArmUpgrades.onPlayerTick(new PlayerTickEvent.Post(player));
        // New implants cost enough humanity for a bout of weakness; only the implants count here.
        player.removeAllEffects();
    }

    private static double value(ServerPlayer player, Holder<Attribute> attribute) {
        return player.getAttributeValue(attribute);
    }

    private static void cleanUp(ServerPlayer... players) {
        for (ServerPlayer player : players) player.level().getServer().getPlayerList().remove(player);
    }

    @GameTest(template = "empty")
    public static void handToolsTakeTheWholeHand(GameTestHelper helper) {
        ServerPlayer armless = player(helper);
        helper.assertValueEqual(install(armless, ModItems.DRILL_FIST), InstallResult.MISSING_REQUIREMENT, "the drill needs a cyberarm");
        helper.assertValueEqual(install(armless, ModItems.PNEUMATIC_WRIST), InstallResult.MISSING_REQUIREMENT, "the wrist needs a cyberarm");

        ServerPlayer player = armed(helper);
        helper.assertValueEqual(install(player, ModItems.DRILL_FIST), InstallResult.SUCCESS, "drill fist");
        for (Supplier<? extends Item> other : List.of(ModItems.RIPPER_CLAW, ModItems.HEAVY_KNUCKLES, ModItems.TITANIUM_MANTIS_BLADE,
                ModItems.RETRACTABLE_CLAWS, ModItems.REINFORCED_FIST)) {
            helper.assertValueEqual(install(player, other), InstallResult.INCOMPATIBLE, other.get() + " beside the drill");
        }
        helper.assertValueEqual(install(player, ModItems.FIRESTARTER), InstallResult.SUCCESS, "the firestarter fits beside a hand tool");
        helper.assertValueEqual(install(player, ModItems.PNEUMATIC_WRIST), InstallResult.SUCCESS, "pneumatic wrist");

        // One cannon to an arm, whichever went in first.
        helper.assertValueEqual(install(player, ModItems.ARC_CANNON), InstallResult.SUCCESS, "arc cannon");
        helper.assertValueEqual(install(player, ModItems.ARM_CANNON), InstallResult.INCOMPATIBLE, "arm cannon beside the arc cannon");
        ServerPlayer other = armed(helper);
        helper.assertValueEqual(install(other, ModItems.ARM_CANNON), InstallResult.SUCCESS, "arm cannon");
        helper.assertValueEqual(install(other, ModItems.ARC_CANNON), InstallResult.INCOMPATIBLE, "arc cannon beside the arm cannon");
        cleanUp(armless, player, other);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armWeaponsWorkOnlyWithAnEmptyHand(GameTestHelper helper) {
        ServerPlayer player = armed(helper);
        settle(player);
        double damage = value(player, Attributes.ATTACK_DAMAGE);
        double speed = value(player, Attributes.ATTACK_SPEED);
        double reach = value(player, Attributes.BLOCK_INTERACTION_RANGE);

        install(player, ModItems.PNEUMATIC_WRIST);
        settle(player);
        helper.assertValueEqual(value(player, Attributes.BLOCK_INTERACTION_RANGE), reach + 2.0, "the wrist reaches further");

        install(player, ModItems.HEAVY_KNUCKLES);
        settle(player);
        helper.assertValueEqual(value(player, Attributes.ATTACK_DAMAGE), damage + ArmUpgrades.KNUCKLES_DAMAGE, "knuckles hit harder");
        helper.assertValueEqual(value(player, Attributes.ATTACK_SPEED), speed + ArmUpgrades.KNUCKLES_SPEED, "knuckles swing slower");

        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        settle(player);
        helper.assertValueEqual(value(player, Attributes.ATTACK_DAMAGE), damage, "holding something puts the knuckles away");
        helper.assertValueEqual(value(player, Attributes.ATTACK_SPEED), speed, "and their weight with them");
        cleanUp(player);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mantisBladesGetBetterWithBetterMetal(GameTestHelper helper) {
        List<Supplier<? extends Item>> blades = List.of(ModItems.COPPER_MANTIS_BLADE, ModItems.IRON_MANTIS_BLADE, ModItems.TITANIUM_MANTIS_BLADE);
        double[] bonus = new double[blades.size()];
        for (int i = 0; i < blades.size(); i++) {
            ServerPlayer player = armed(helper);
            settle(player);
            double base = value(player, Attributes.ATTACK_DAMAGE);
            helper.assertValueEqual(install(player, blades.get(i)), InstallResult.SUCCESS, "install " + blades.get(i).get());
            settle(player);
            bonus[i] = value(player, Attributes.ATTACK_DAMAGE) - base;
            cleanUp(player);
        }
        helper.assertTrue(bonus[0] < bonus[1] && bonus[1] < bonus[2], "blade damage by tier: " + List.of(bonus[0], bonus[1], bonus[2]));
        helper.assertValueEqual(bonus[2], ArmUpgrades.bladeDamage(LimbTier.TITANIUM), "titanium blade damage");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void drillFistMinesAnything(GameTestHelper helper) {
        BlockState obsidian = Blocks.OBSIDIAN.defaultBlockState();
        BlockState stone = Blocks.STONE.defaultBlockState();
        ServerPlayer player = armed(helper);
        BlockPos pos = helper.absolutePos(BlockPos.ZERO);
        helper.assertFalse(player.hasCorrectToolForDrops(obsidian, helper.getLevel(), pos), "a bare cyberarm can't mine obsidian");
        install(player, ModItems.DRILL_FIST);
        settle(player);
        helper.assertTrue(player.hasCorrectToolForDrops(obsidian, helper.getLevel(), pos), "the drill mines obsidian");
        //? if >=26.3 {
        /*helper.assertTrue(player.getDestroySpeed(stone, pos) >= ArmUpgrades.DRILL_SPEED, "the drill digs like a diamond pickaxe");
        *///?} else {
        helper.assertTrue(player.getDigSpeed(stone, pos) >= ArmUpgrades.DRILL_SPEED, "the drill digs like a diamond pickaxe");
        //?}
        cleanUp(player);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void firestarterLightsBlocksAndCreatures(GameTestHelper helper) {
        helper.setBlock(BlockPos.ZERO, Blocks.STONE);
        ServerPlayer player = armed(helper);
        install(player, ModItems.FIRESTARTER);
        settle(player);
        int energy = CyberwareManager.data(player).storedEnergy();
        helper.assertTrue(ArmUpgrades.lightBlock(player, helper.absolutePos(BlockPos.ZERO), Direction.UP), "a fire was started");
        helper.assertBlockPresent(Blocks.FIRE, BlockPos.ZERO.above());
        helper.assertValueEqual(CyberwareManager.data(player).storedEnergy(), energy - ArmUpgrades.FIRESTARTER_ENERGY, "it costs a little energy");
        helper.setBlock(BlockPos.ZERO.above(), Blocks.AIR);

        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, BlockPos.ZERO.above());
        helper.assertTrue(ArmUpgrades.lightEntity(player, pig), "the pig caught");
        helper.assertTrue(pig.isOnFire(), "the pig burns");
        helper.assertFalse(ArmUpgrades.lightEntity(player, pig), "a burning pig can't catch again");
        pig.discard();
        cleanUp(player);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void knucklesHitHarderTheLongerTheFall(GameTestHelper helper) {
        helper.assertValueEqual(ArmUpgrades.smashDamage(1.0f), 0f, "a hop doesn't smash");
        helper.assertValueEqual(ArmUpgrades.smashDamage(3.0f), 12f, "three blocks");
        helper.assertValueEqual(ArmUpgrades.smashDamage(8.0f), 22f, "eight blocks");
        helper.assertValueEqual(ArmUpgrades.smashDamage(10.0f), 24f, "ten blocks");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ripperClawSalvagesMoreChrome(GameTestHelper helper) {
        ServerPlayer player = armed(helper);
        helper.assertValueEqual(ArmUpgrades.salvageBonus(player), 0.0, "no claw, no bonus");
        install(player, ModItems.RIPPER_CLAW);
        settle(player);
        helper.assertValueEqual(ArmUpgrades.salvageBonus(player), ArmUpgrades.RIPPER_CLAW_SALVAGE, "the claw salvages more");
        helper.assertValueEqual(ArmUpgrades.salvageBonus(null), 0.0, "no killer, no bonus");
        cleanUp(player);
        helper.succeed();
    }

    @GameTest(template = "shaft")
    public static void arcCannonStrikesWhatYouAimAt(GameTestHelper helper) {
        for (int y = 1; y < 10; y++) {
            for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
        }
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(1, 7, 1));
        cow.setNoGravity(true);
        //? if >=26.3 {
        /*cow.setPermanentlyInvulnerable(false);
        *///?} else {
        cow.setInvulnerable(false);
        //?}
        var feet = helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1, 1.5));

        ServerPlayer bare = armed(helper);
        helper.assertValueEqual(ArcCannon.fire(bare), ArcCannon.Shot.NOT_INSTALLED, "no cannon, no shot");

        ServerPlayer player = armed(helper);
        install(player, ModItems.ARC_CANNON);
        settle(player);
        CyberwareManager.data(player).setStoredEnergy(3000);
        player.moveTo(feet.x, feet.y, feet.z, 0f, 0f);
        helper.assertValueEqual(ArcCannon.fire(player), ArcCannon.Shot.NO_TARGET, "nothing straight ahead");

        player.moveTo(feet.x, feet.y, feet.z, 0f, -90f);
        helper.assertTrue(ArcCannon.target(player, RipperdocConfig.ARC_CANNON_RANGE.get()) == cow, "the cow overhead is the target");
        float health = cow.getHealth();
        helper.assertValueEqual(ArcCannon.fire(player), ArcCannon.Shot.FIRED, "fires at the cow");
        helper.assertTrue(!cow.isAlive() || cow.getHealth() < health, "the cow was struck");
        helper.assertValueEqual(CyberwareManager.data(player).storedEnergy(), 3000 - RipperdocConfig.ARC_CANNON_ENERGY.get(), "a shot costs its energy");
        helper.assertValueEqual(ArcCannon.fire(player), ArcCannon.Shot.COOLING_DOWN, "the cannon has to recharge");

        ServerPlayer drained = armed(helper);
        install(drained, ModItems.ARC_CANNON);
        settle(drained);
        CyberwareManager.data(drained).setStoredEnergy(100);
        drained.moveTo(feet.x, feet.y, feet.z, 0f, -90f);
        helper.assertValueEqual(ArcCannon.fire(drained), ArcCannon.Shot.NO_ENERGY, "not enough energy");

        if (cow.isAlive()) cow.discard();
        cleanUp(bare, player, drained);
        helper.succeed();
    }
}
