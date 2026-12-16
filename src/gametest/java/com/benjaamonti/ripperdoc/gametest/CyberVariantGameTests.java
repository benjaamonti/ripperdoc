package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.entity.BiohackerWitch;
import com.benjaamonti.ripperdoc.entity.ChromedHoglin;
import com.benjaamonti.ripperdoc.entity.ChromedMobs;
import com.benjaamonti.ripperdoc.entity.ChromedZoglin;
import com.benjaamonti.ripperdoc.entity.CyberHusk;
import com.benjaamonti.ripperdoc.entity.CyberZombie;
import com.benjaamonti.ripperdoc.entity.CyberVariants;
import com.benjaamonti.ripperdoc.entity.DroneVex;
import com.benjaamonti.ripperdoc.entity.IridiumGolem;
import com.benjaamonti.ripperdoc.entity.MantisVindicator;
import com.benjaamonti.ripperdoc.entity.NetrunnerEvoker;
import com.benjaamonti.ripperdoc.netrun.Chromed;
import com.benjaamonti.ripperdoc.netrun.Ice;
import com.benjaamonti.ripperdoc.netrun.Netrunning;
import com.benjaamonti.ripperdoc.netrun.Quickhack;
import com.benjaamonti.ripperdoc.registry.ModDamageTypes;
import com.benjaamonti.ripperdoc.registry.ModEffects;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.Zoglin;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The chromed variants of vanilla mobs, and the extra implant drops every implanted mob has. */
@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CyberVariantGameTests {
    private CyberVariantGameTests() {}

    @SafeVarargs
    private static ServerPlayer implanted(GameTestHelper helper, Vec3 at, Supplier<? extends Item>... implants) {
        ServerPlayer player = TestPlayers.survivor(helper);
        Vec3 pos = helper.absoluteVec(at);
        player.teleportTo(pos.x, pos.y, pos.z);
        CyberwareManager.install(player, new ItemStack(ModItems.INTERNAL_BATTERY.get()));
        for (Supplier<? extends Item> implant : implants) CyberwareManager.install(player, new ItemStack(implant.get()), true);
        CyberwareManager.data(player).setStoredEnergy(1000);
        CyberwareManager.refresh(player);
        player.removeAllEffects();
        return player;
    }

    private static void cleanUp(ServerPlayer... players) {
        for (ServerPlayer player : players) player.level().getServer().getPlayerList().remove(player);
    }

    private static List<ItemEntity> itemsAround(GameTestHelper helper, Mob mob) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(mob.blockPosition()).inflate(3));
    }

    private static void killItems(GameTestHelper helper, Mob mob) {
        itemsAround(helper, mob).forEach(ItemEntity::discard);
    }

    @GameTest(template = "empty")
    public static void implantedMobsCanDropSeveralImplants(GameTestHelper helper) {
        double main = RipperdocConfig.CYBERZOMBIE_DROP_CHANCE.get();
        double extra = RipperdocConfig.EXTRA_IMPLANT_DROP_CHANCE.get();
        try {
            CyberHusk husk = helper.spawn(ModEntities.CYBER_HUSK.get(), new BlockPos(1, 2, 1));
            husk.setNoAi(true);
            husk.equip();
            helper.assertValueEqual(husk.implants().size(), 3, "carries three implants");
            var source = helper.getLevel().damageSources().generic();
            RandomSource random = RandomSource.create(1);

            RipperdocConfig.CYBERZOMBIE_DROP_CHANCE.set(100.0);
            RipperdocConfig.EXTRA_IMPLANT_DROP_CHANCE.set(0.0);
            killItems(helper, husk);
            ChromedMobs.dropScavenged(husk, husk.implants(), source, random);
            helper.assertValueEqual(itemsAround(helper, husk).size(), 1, "only the main drop");

            RipperdocConfig.EXTRA_IMPLANT_DROP_CHANCE.set(100.0);
            killItems(helper, husk);
            ChromedMobs.dropScavenged(husk, husk.implants(), source, random);
            helper.assertValueEqual(itemsAround(helper, husk).size(), 3, "the main drop and every other one");

            RipperdocConfig.CYBERZOMBIE_DROP_CHANCE.set(0.0);
            killItems(helper, husk);
            ChromedMobs.dropScavenged(husk, husk.implants(), source, random);
            helper.assertValueEqual(itemsAround(helper, husk).size(), 3, "the extras roll on their own");
            for (ItemEntity item : itemsAround(helper, husk)) {
                helper.assertTrue(item.getItem().has(com.benjaamonti.ripperdoc.registry.ModDataComponents.SCAVENGED.get()),
                        "comes scavenged");
            }

            RipperdocConfig.EXTRA_IMPLANT_DROP_CHANCE.set(0.0);
            killItems(helper, husk);
            ChromedMobs.dropScavenged(husk, husk.implants(), source, random);
            helper.assertValueEqual(itemsAround(helper, husk).size(), 0, "nothing at zero");
            killItems(helper, husk);
            helper.assertTrue(Math.abs(ChromedMobs.extraDropChance(husk, source) - 0.0) < 1.0e-9, "no looting, no bonus");
        } finally {
            RipperdocConfig.CYBERZOMBIE_DROP_CHANCE.set(main);
            RipperdocConfig.EXTRA_IMPLANT_DROP_CHANCE.set(extra);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void variantsSpawnBesideTheVanillaMob(GameTestHelper helper) {
        helper.assertValueEqual(CyberVariants.variants().size(), 11, "vanilla mobs with a variant");
        Husk husk = helper.spawn(EntityType.HUSK, new BlockPos(1, 2, 1));
        husk.setNoAi(true);
        helper.assertTrue(CyberVariants.bringsVariant(husk, MobSpawnType.NATURAL), "natural spawns");
        helper.assertTrue(CyberVariants.bringsVariant(husk, MobSpawnType.STRUCTURE), "structures");
        helper.assertFalse(CyberVariants.bringsVariant(husk, MobSpawnType.SPAWNER), "not spawners");
        helper.assertFalse(CyberVariants.bringsVariant(husk, MobSpawnType.COMMAND), "not commands");
        helper.assertFalse(CyberVariants.bringsVariant(husk, MobSpawnType.EVENT), "not events outside a raid");
        IronGolem golem = helper.spawn(EntityType.IRON_GOLEM, new BlockPos(4, 2, 4));
        golem.setNoAi(true);
        helper.assertTrue(CyberVariants.bringsVariant(golem, MobSpawnType.MOB_SUMMONED), "a golem the villagers call up");
        helper.assertFalse(CyberVariants.bringsVariant(husk, MobSpawnType.MOB_SUMMONED), "no other summons");

        Mob variant = CyberVariants.spawnBeside(helper.getLevel(), husk, ModEntities.CYBER_HUSK.get(), MobSpawnType.NATURAL);
        helper.assertTrue(variant instanceof CyberHusk && variant.isAlive(), "a cyber husk spawned");
        helper.assertTrue(husk.isAlive() && !husk.isRemoved(), "the husk is still there");
        helper.assertTrue(variant.position().distanceTo(husk.position()) < 1.0e-6, "right beside it");
        helper.assertFalse(((Chromed) variant).implants().isEmpty(), "chromed");

        for (var entry : CyberVariants.variants().values()) {
            Mob mob = CyberVariants.spawnBeside(helper.getLevel(), husk, entry.type().get(), MobSpawnType.NATURAL);
            helper.assertTrue(mob instanceof Chromed chromed && !chromed.implants().isEmpty(), "chromed: " + entry.type().get());
            mob.setNoAi(true);
            mob.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chromedHoglinRotsIntoAChromedZoglin(GameTestHelper helper) {
        ChromedHoglin hoglin = helper.spawn(ModEntities.CHROMED_HOGLIN.get(), new BlockPos(1, 2, 1));
        hoglin.setNoAi(true);
        Zoglin zoglin = helper.spawn(EntityType.ZOGLIN, new BlockPos(1, 2, 1));
        zoglin.setNoAi(true);
        NeoForge.EVENT_BUS.post(new LivingConversionEvent.Post(hoglin, zoglin));
        helper.assertTrue(zoglin.isRemoved(), "the plain zoglin is gone");
        var chromed = helper.getLevel().getEntitiesOfClass(ChromedZoglin.class, new AABB(hoglin.blockPosition()).inflate(2));
        helper.assertValueEqual(chromed.size(), 1, "a chromed zoglin instead");
        ChromedZoglin rotted = chromed.get(0);
        rotted.setNoAi(true);
        rotted.setHealth(rotted.getMaxHealth() * 0.3f);
        rotted.tick();
        helper.assertTrue(rotted.hasEffect(MobEffects.MOVEMENT_SPEED) || rotted.isBerserk(), "goes berserk when hurt");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void iridiumGolemIsABigSlowGuard(GameTestHelper helper) {
        IridiumGolem golem = helper.spawn(ModEntities.IRIDIUM_GOLEM.get(), new BlockPos(1, 2, 1));
        golem.equip();
        IronGolem plain = helper.spawn(EntityType.IRON_GOLEM, new BlockPos(5, 2, 1));
        golem.setNoAi(true);
        plain.setNoAi(true);
        helper.assertTrue(golem.getAttributeValue(Attributes.SCALE) >= 1.0 + IridiumGolem.SCALE_BONUS - 1.0e-6, "bigger");
        helper.assertTrue(golem.getMaxHealth() >= plain.getMaxHealth() + 100, "tougher");
        helper.assertTrue(golem.getAttributeValue(Attributes.MOVEMENT_SPEED) < plain.getAttributeValue(Attributes.MOVEMENT_SPEED), "slower");
        helper.assertFalse(golem.isGuard(), "a village golem isn't a guard");
        golem.setGuard();
        helper.assertTrue(golem.isGuard() && golem.isPersistenceRequired(), "a bunker guard stays");
        //? if >=26.3 {
        /*golem.kill(helper.getLevel());
        *///?} else {
        golem.kill();
        //?}
        helper.succeedWhen(() -> helper.assertItemEntityPresent(ModItems.IRIDIUM_SCRAP.get(), new BlockPos(1, 2, 1), 3.0));
    }

    /** A cyberzombie standing still with cybereyes. Test players don't tick their effects, mobs do. */
    /**
     * Holds the chunks around the test loaded enough to tick. The template is one block, so a mob a few
     * blocks away can stand in the next chunk over, where nothing would move. Run what this returns once
     * the test is done.
     */
    private static Runnable holdLoaded(GameTestHelper helper, int reach) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        List<int[]> held = new java.util.ArrayList<>();
        for (int x = (origin.getX() - reach) >> 4; x <= (origin.getX() + reach) >> 4; x++) {
            for (int z = (origin.getZ() - reach) >> 4; z <= (origin.getZ() + reach) >> 4; z++) {
                //? if >=26.3 {
                /*boolean forced = helper.getLevel().getForceLoadedChunks().contains(net.minecraft.world.level.ChunkPos.pack(x, z));
                *///?} else {
                boolean forced = helper.getLevel().getForcedChunks().contains(net.minecraft.world.level.ChunkPos.asLong(x, z));
                //?}
                if (forced) continue;
                helper.getLevel().setChunkForced(x, z, true);
                held.add(new int[] {x, z});
            }
        }
        return () -> held.forEach(chunk -> helper.getLevel().setChunkForced(chunk[0], chunk[1], false));
    }

    private static CyberZombie implantedZombie(GameTestHelper helper, BlockPos pos) {
        CyberZombie zombie = helper.spawn(ModEntities.CYBERZOMBIE.get(), pos);
        zombie.setNoAi(true);
        zombie.implants().clear();
        zombie.implants().add(new ItemStack(ModItems.CYBEREYES.get()));
        zombie.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0));
        return zombie;
    }

    @GameTest(template = "empty")
    public static void rejectionHurtsOnlyImplantedBodies(GameTestHelper helper) {
        Runnable release = holdLoaded(helper, 8);
        CyberZombie chromed = implantedZombie(helper, new BlockPos(1, 2, 1));
        CyberZombie covered = implantedZombie(helper, new BlockPos(3, 2, 1));
        covered.addEffect(new MobEffectInstance(ModEffects.NEUROPOZYNE, 400, 0));
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(5, 2, 1));
        pig.setNoAi(true);
        CyberZombie marker = implantedZombie(helper, new BlockPos(1, 2, 3));
        for (var entity : List.of(chromed, covered, pig)) entity.addEffect(new MobEffectInstance(ModEffects.REJECTION, 300, 1));
        // Level I is only what cyberpsychosis shows; it does nothing by itself.
        marker.addEffect(new MobEffectInstance(ModEffects.REJECTION, 300, 0));
        // Only rejection counts here: an arrow from a test next door must not fail this one.
        helper.runAfterDelay(45, () -> {
            helper.assertTrue(REJECTED.getOrDefault(chromed.getUUID(), 0f) > 0, "implants rejected");
            helper.assertValueEqual(REJECTED.getOrDefault(covered.getUUID(), 0f), 0f, "neuropozyne holds it back");
            helper.assertValueEqual(REJECTED.getOrDefault(pig.getUUID(), 0f), 0f, "nothing to reject");
            helper.assertValueEqual(REJECTED.getOrDefault(marker.getUUID(), 0f), 0f, "level I does no harm");
            release.run();
            helper.succeed();
        });
    }

    /** Rejection damage each mob has taken, by its UUID. */
    private static final Map<UUID, Float> REJECTED = new ConcurrentHashMap<>();

    static {
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post event) -> {
            if (event.getSource().is(ModDamageTypes.REJECTION)) {
                REJECTED.merge(event.getEntity().getUUID(), event.getOriginalDamage(), Float::sum);
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void biohackerWitchThrowsRejection(GameTestHelper helper) {
        Runnable release = holdLoaded(helper, 8);
        BiohackerWitch witch = helper.spawn(ModEntities.BIOHACKER_WITCH.get(), new BlockPos(1, 2, 1));
        witch.setNoAi(true);
        CyberZombie target = implantedZombie(helper, new BlockPos(1, 2, 4));
        // A witch lobs her potions high, and up close they can sail over the head and break far behind. A glass
        // roof just over the two of them catches every throw right above the zombie, whatever the spread.
        for (int x = 0; x <= 2; x++) {
            for (int z = 0; z <= 5; z++) helper.setBlock(new BlockPos(x, 4, z), net.minecraft.world.level.block.Blocks.GLASS);
        }
        witch.lookAt(target, 360, 360);
        witch.throwRejection(target);
        // A witch's throw has a spread, like any witch's: throw again now and then, as she would.
        int[] ticks = {0};
        helper.onEachTick(() -> {
            if (++ticks[0] % 20 == 0 && !target.hasEffect(ModEffects.REJECTION)) witch.throwRejection(target);
        });
        helper.succeedWhen(() -> {
            MobEffectInstance effect = target.getEffect(ModEffects.REJECTION);
            helper.assertTrue(effect != null && effect.getAmplifier() >= 1, "splashed with rejection");
            release.run();
        });
    }

    @GameTest(template = "empty")
    public static void netrunnerEvokerHacksAndIceStopsIt(GameTestHelper helper) {
        NetrunnerEvoker evoker = helper.spawn(ModEntities.NETRUNNER_EVOKER.get(), new BlockPos(1, 2, 1));
        evoker.setNoAi(true);
        evoker.equip();
        ServerPlayer bare = implanted(helper, new Vec3(1.5, 2, 4.5), ModItems.CYBEREYES);
        evoker.startUpload(bare, Quickhack.REBOOT_OPTICS);
        helper.assertValueEqual(evoker.uploadLeft(), Quickhack.REBOOT_OPTICS.uploadTicks() * NetrunnerEvoker.UPLOAD_FACTOR,
                "slower than a player's upload");
        Netrunning.mobHack(evoker, bare, Quickhack.REBOOT_OPTICS, 0.99f);
        helper.assertTrue(bare.hasEffect(MobEffects.BLINDNESS), "reboot optics blinds");

        ServerPlayer iced = implanted(helper, new Vec3(3.5, 2, 4.5), ModItems.CYBEREYES, ModItems.BLACK_ICE);
        helper.assertValueEqual(Ice.tier(iced), Ice.BLACK, "black ICE");
        evoker.startUpload(iced, Quickhack.REBOOT_OPTICS);
        helper.assertValueEqual(evoker.uploadLeft(),
                Ice.uploadTicks(Quickhack.REBOOT_OPTICS.uploadTicks() * NetrunnerEvoker.UPLOAD_FACTOR, Ice.BLACK), "ICE slows it");
        float health = evoker.getHealth();
        Netrunning.mobHack(evoker, iced, Quickhack.REBOOT_OPTICS, 0.0f);
        helper.assertFalse(iced.hasEffect(MobEffects.BLINDNESS), "blocked");
        helper.assertTrue(evoker.getHealth() <= health - Ice.FEEDBACK_DAMAGE + 0.01f, "black ICE hits back");
        cleanUp(bare, iced);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void netrunnerVexesAreDrones(GameTestHelper helper) {
        NetrunnerEvoker evoker = helper.spawn(ModEntities.NETRUNNER_EVOKER.get(), new BlockPos(1, 2, 1));
        evoker.setNoAi(true);
        //? if >=26.3 {
        /*Vex vex = EntityType.VEX.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
        *///?} else {
        Vex vex = EntityType.VEX.create(helper.getLevel());
        //?}
        Vec3 spot = helper.absoluteVec(new Vec3(2.5, 3, 2.5));
        vex.moveTo(spot.x, spot.y, spot.z, 0, 0);
        vex.setOwner(evoker);
        helper.getLevel().addFreshEntity(vex);
        helper.assertTrue(helper.getLevel().getEntity(vex.getId()) == null, "the plain vex never comes in");
        var drones = helper.getLevel().getEntitiesOfClass(DroneVex.class, new AABB(BlockPos.containing(spot)).inflate(2));
        helper.assertValueEqual(drones.size(), 1, "a drone instead");
        helper.assertTrue(drones.get(0).getOwner() == evoker, "same owner");

        ServerPlayer player = implanted(helper, new Vec3(1.5, 2, 4.5));
        CyberwareManager.data(player).setStoredEnergy(1000);
        DroneVex.drain(player);
        helper.assertValueEqual(CyberwareManager.data(player).storedEnergy(), (int) (1000 * DroneVex.DRAIN_KEEP), "drains energy");
        cleanUp(player);
        drones.forEach(Mob::discard);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mantisVindicatorCarriesNoAxe(GameTestHelper helper) {
        MantisVindicator vindicator = helper.spawn(ModEntities.MANTIS_VINDICATOR.get(), new BlockPos(1, 2, 1));
        vindicator.setNoAi(true);
        vindicator.equip();
        net.minecraft.world.entity.monster.Vindicator plain = helper.spawn(EntityType.VINDICATOR, new BlockPos(4, 2, 1));
        plain.setNoAi(true);
        helper.assertTrue(vindicator.getMainHandItem().isEmpty(), "blades, no axe");
        helper.assertTrue(vindicator.implants().get(0).is(ModItems.IRON_MANTIS_BLADE.get()), "carries the blades");
        helper.assertTrue(vindicator.getAttributeValue(Attributes.ATTACK_DAMAGE) > plain.getAttributeValue(Attributes.ATTACK_DAMAGE),
                "hits harder than an unarmed vindicator");
        helper.succeed();
    }
}
