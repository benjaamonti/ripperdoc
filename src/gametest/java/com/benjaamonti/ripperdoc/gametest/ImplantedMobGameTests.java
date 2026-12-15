package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.entity.ChromedWarden;
import com.benjaamonti.ripperdoc.entity.CyberSkeleton;
import com.benjaamonti.ripperdoc.entity.EliteBrute;
import com.benjaamonti.ripperdoc.entity.EmpCreeper;
import com.benjaamonti.ripperdoc.entity.MobReplacements;
import com.benjaamonti.ripperdoc.implant.Emp;
import com.benjaamonti.ripperdoc.registry.ModDataComponents;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The implanted mobs: cyber skeleton, EMP creeper, elite piglin brute and chromed warden. */
@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ImplantedMobGameTests {
    private ImplantedMobGameTests() {}

    private static ServerPlayer survivor(GameTestHelper helper) {
        return TestPlayers.survivor(helper);
    }

    private static ServerPlayer chromed(GameTestHelper helper, Vec3 at) {
        return chromedAt(helper, helper.absoluteVec(at));
    }

    /**
     * A spot this far into the chunk that holds the test, in absolute coordinates. Tests are laid
     * out anywhere, so a block or two off the template can already be the next chunk, which may
     * still be loading: a player standing there is missed by anything that looks for entities.
     */
    private static Vec3 inTestChunk(GameTestHelper helper, double x, double y, double z) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        return new Vec3((origin.getX() & ~15) + x, origin.getY() + y, (origin.getZ() & ~15) + z);
    }

    private static ServerPlayer chromedAt(GameTestHelper helper, Vec3 pos) {
        ServerPlayer player = survivor(helper);
        player.teleportTo(pos.x, pos.y, pos.z);
        CyberwareManager.install(player, new ItemStack(ModItems.INTERNAL_BATTERY.get()));
        CyberwareManager.install(player, new ItemStack(ModItems.METABOLIC_GENERATOR.get()));
        CyberwareManager.install(player, new ItemStack(ModItems.WIRED_REFLEXES.get()));
        CyberwareManager.data(player).setStoredEnergy(1000);
        CyberwareManager.refresh(player);
        player.removeAllEffects();
        return player;
    }

    private static ItemStack installed(ServerPlayer player, Supplier<? extends Item> item) {
        for (var entry : CyberwareManager.data(player).entries()) {
            if (entry.stack().is(item.get())) return entry.stack();
        }
        throw new IllegalStateException("not installed: " + item.get());
    }

    private static int jammed(ServerPlayer player, Supplier<? extends Item> item) {
        return installed(player, item).getOrDefault(ModDataComponents.JAMMED.get(), 0);
    }

    private static void cleanUp(ServerPlayer... players) {
        for (ServerPlayer player : players) player.level().getServer().getPlayerList().remove(player);
    }

    @GameTest(template = "empty")
    public static void cyberSkeletonLeadsItsTarget(GameTestHelper helper) {
        CyberSkeleton skeleton = helper.spawn(ModEntities.CYBER_SKELETON.get(), new BlockPos(1, 2, 1));
        skeleton.equip();
        helper.assertValueEqual(skeleton.implants().size(), 5, "optics");
        helper.assertTrue(CyberSkeleton.HARD_INTERVAL < 20 && CyberSkeleton.INTERVAL < 40, "reloads faster than a skeleton");

        Zombie target = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 2, 5));
        target.setNoAi(true);
        Vec3 from = skeleton.getEyePosition();
        Vec3 still = CyberSkeleton.aim(skeleton, target, from);
        target.setDeltaMovement(0.3, 0, 0);
        Vec3 moving = CyberSkeleton.aim(skeleton, target, from);
        helper.assertTrue(Math.abs(still.x) < 1.0e-6, "straight at a target standing still");
        helper.assertTrue(moving.x > 0.5, "ahead of a target moving sideways, got " + moving.x);
        helper.succeed();
    }

    // In a batch of its own: the pulse reaches across the whole chunk, where the tests next door
    // stand their own players, and would shut down their implants halfway through.
    @GameTest(template = "empty", batch = "emp_pulse")
    public static void empShutsDownImplantsAndThreadingHalvesIt(GameTestHelper helper) {
        ServerPlayer bare = chromedAt(helper, inTestChunk(helper, 7.5, 2, 8.5));
        ServerPlayer threaded = chromedAt(helper, inTestChunk(helper, 9.5, 2, 8.5));
        CyberwareManager.install(threaded, new ItemStack(ModItems.EMP_THREADING.get()));
        CyberwareManager.refresh(threaded);
        threaded.removeAllEffects();
        // Same chunk, but more than seven blocks from the pulse.
        ServerPlayer outside = chromedAt(helper, inTestChunk(helper, 0.5, 2, 0.5));
        float bareHealth = bare.getHealth();
        float threadedHealth = threaded.getHealth();

        Emp.pulse(helper.getLevel(), inTestChunk(helper, 8.5, 2, 9.5), 7.0, null);

        helper.assertValueEqual(jammed(bare, ModItems.WIRED_REFLEXES), Emp.SHUTDOWN_SECONDS, "bare shutdown");
        helper.assertValueEqual(jammed(threaded, ModItems.WIRED_REFLEXES), Emp.SHUTDOWN_SECONDS / 2, "threaded shutdown");
        helper.assertValueEqual(jammed(threaded, ModItems.EMP_THREADING), 0, "the threading keeps working");
        helper.assertValueEqual(jammed(outside, ModItems.WIRED_REFLEXES), 0, "out of reach");
        helper.assertValueEqual(CyberwareManager.data(bare).storedEnergy(), 500, "bare drain");
        helper.assertValueEqual(CyberwareManager.data(threaded).storedEnergy(), 750, "threaded drain");
        helper.assertTrue(Math.abs(bareHealth - bare.getHealth() - Emp.DAMAGE) < 0.01f, "bare shock");
        helper.assertTrue(Math.abs(threadedHealth - threaded.getHealth() - Emp.DAMAGE / 2) < 0.01f, "threaded shock");
        cleanUp(bare, threaded, outside);
        helper.succeed();
    }

    // In a batch of its own, so finishing the test next door can't clear away the creeper,
    // which stands outside the one-block template.
    @GameTest(template = "empty", timeoutTicks = 100, batch = "emp_blast")
    public static void empCreeperBlastIsAPulse(GameTestHelper helper) {
        ServerPlayer player = chromed(helper, new Vec3(1.5, 2, 1.5));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 4));
        // The creeper can stand in the next chunk over, which only the test's own chunk keeps loaded
        // enough to tick, so hold it loaded for the length of the test.
        BlockPos creeperPos = helper.absolutePos(new BlockPos(1, 2, 6));
        int chunkX = creeperPos.getX() >> 4, chunkZ = creeperPos.getZ() >> 4;
        //? if >=26.3 {
        /*boolean wasForced = helper.getLevel().getForceLoadedChunks().contains(net.minecraft.world.level.ChunkPos.pack(chunkX, chunkZ));
        *///?} else {
        boolean wasForced = helper.getLevel().getForcedChunks().contains(net.minecraft.world.level.ChunkPos.asLong(chunkX, chunkZ));
        //?}
        if (!wasForced) helper.getLevel().setChunkForced(chunkX, chunkZ, true);
        EmpCreeper creeper = helper.spawn(ModEntities.EMP_CREEPER.get(), new BlockPos(1, 2, 6));
        creeper.equip();
        helper.assertTrue(creeper.getAttributeValue(Attributes.ARMOR) >= EmpCreeper.ARMOR, "armored");
        creeper.ignite();
        helper.succeedWhen(() -> helper.assertTrue(jammed(player, ModItems.WIRED_REFLEXES) > 0, "implants shut down by the blast"));
        helper.onEachTick(() -> {
            if (jammed(player, ModItems.WIRED_REFLEXES) > 0) {
                cleanUp(player);
                if (!wasForced) helper.getLevel().setChunkForced(chunkX, chunkZ, false);
            }
        });
    }

    @GameTest(template = "empty")
    public static void eliteBruteHitsHarder(GameTestHelper helper) {
        EliteBrute knuckles = helper.spawn(ModEntities.ELITE_PIGLIN_BRUTE.get(), new BlockPos(1, 2, 1));
        knuckles.equip(false);
        EliteBrute blades = helper.spawn(ModEntities.ELITE_PIGLIN_BRUTE.get(), new BlockPos(3, 2, 1));
        blades.equip(true);
        PiglinBrute plain = helper.spawn(EntityType.PIGLIN_BRUTE, new BlockPos(5, 2, 1));
        for (var mob : new net.minecraft.world.entity.Mob[]{knuckles, blades, plain}) mob.setNoAi(true);

        helper.assertFalse(knuckles.hasBlades(), "knuckles");
        helper.assertTrue(blades.hasBlades(), "blades");
        helper.assertTrue(knuckles.implants().get(0).is(ModItems.HEAVY_KNUCKLES.get()), "knuckles carried");
        helper.assertTrue(blades.implants().get(0).is(ModItems.IRON_MANTIS_BLADE.get()), "blades carried");
        double base = plain.getAttributeValue(Attributes.ATTACK_DAMAGE);
        helper.assertTrue(knuckles.getAttributeValue(Attributes.ATTACK_DAMAGE) >= base + EliteBrute.KNUCKLE_DAMAGE, "knuckle damage");
        helper.assertTrue(knuckles.getAttributeValue(Attributes.ATTACK_KNOCKBACK) >= EliteBrute.KNUCKLE_KNOCKBACK, "knuckle knockback");
        helper.assertTrue(blades.getAttributeValue(Attributes.ATTACK_DAMAGE) >= base + EliteBrute.BLADE_DAMAGE, "blade damage");
        helper.assertTrue(knuckles.getMaxHealth() >= plain.getMaxHealth() + EliteBrute.HEALTH_BONUS, "tougher");
        helper.assertTrue(knuckles.getHealth() == knuckles.getMaxHealth(), "starts at full health");

        Zombie victim = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 2));
        victim.setNoAi(true);
        //? if >=26.3 {
        /*blades.doHurtTarget(helper.getLevel(), victim);
        *///?} else {
        blades.doHurtTarget(victim);
        //?}
        helper.assertTrue(victim.hasEffect(MobEffects.WITHER), "the blades leave it bleeding");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chromedWardenSensesWhatItCantHear(GameTestHelper helper) {
        ChromedWarden warden = helper.spawn(ModEntities.CHROMED_WARDEN.get(), new BlockPos(1, 2, 1));
        warden.equip();
        ServerPlayer hidden = chromed(helper, new Vec3(1.5, 2, 9.5));
        hidden.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 200, 0));
        hidden.setShiftKeyDown(true);
        ServerPlayer far = chromed(helper, new Vec3(1.5, 2, 1.5).add(0, 0, ChromedWarden.SENSOR_RANGE + 6));

        for (int i = 0; i < 4; i++) warden.sense();

        helper.assertValueEqual(warden.getAngerManagement().getActiveAnger(hidden), ChromedWarden.SENSOR_ANGER * 4, "hidden player sensed");
        helper.assertValueEqual(warden.getAngerManagement().getActiveAnger(far), 0, "out of range");
        helper.assertTrue(warden.sensed().contains(hidden) && !warden.sensed().contains(far), "sensor range");
        helper.assertTrue(warden.getMaxHealth() >= 500 + ChromedWarden.HEALTH_BONUS, "boss health");
        helper.assertTrue(warden.implants().get(0).is(ModItems.SONAR_IMPLANT.get()), "carries the sonar");
        helper.assertFalse(warden.canTargetEntity(helper.spawn(EntityType.WARDEN, new BlockPos(5, 2, 1))), "leaves wardens alone");
        cleanUp(hidden, far);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chromedWardenAlwaysDropsItsSonar(GameTestHelper helper) {
        ChromedWarden warden = helper.spawn(ModEntities.CHROMED_WARDEN.get(), new BlockPos(2, 2, 2));
        warden.equip();
        //? if >=26.3 {
        /*warden.kill(helper.getLevel());
        *///?} else {
        warden.kill();
        //?}
        helper.succeedWhen(() -> helper.assertItemEntityPresent(ModItems.SONAR_IMPLANT.get(), new BlockPos(2, 2, 2), 3.0));
    }

    @GameTest(template = "empty")
    public static void replacementsTakeTheirPlace(GameTestHelper helper) {
        //? if >=26.3 {
        /*PiglinBrute brute = EntityType.PIGLIN_BRUTE.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.LOAD);
        *///?} else {
        PiglinBrute brute = EntityType.PIGLIN_BRUTE.create(helper.getLevel());
        //?}
        Vec3 spot = helper.absoluteVec(new Vec3(1.5, 2, 1.5));
        brute.moveTo(spot.x, spot.y, spot.z, 90, 0);
        brute.setPersistenceRequired();
        EliteBrute elite = MobReplacements.replaceBrute(helper.getLevel(), brute, MobSpawnType.STRUCTURE);
        helper.assertTrue(elite != null && elite.isAlive(), "elite added");
        helper.assertTrue(elite.position().distanceTo(spot) < 1.0e-6, "same spot");
        helper.assertTrue(elite.isPersistenceRequired(), "stays like the brute would");
        helper.assertFalse(elite.implants().isEmpty(), "chromed");

        //? if >=26.3 {
        /*Warden plain = EntityType.WARDEN.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.LOAD);
        *///?} else {
        Warden plain = EntityType.WARDEN.create(helper.getLevel());
        //?}
        Vec3 wardenSpot = helper.absoluteVec(new Vec3(4.5, 2, 4.5));
        plain.moveTo(wardenSpot.x, wardenSpot.y, wardenSpot.z, 0, 0);
        ChromedWarden chromed = MobReplacements.replaceWarden(helper.getLevel(), plain);
        helper.assertTrue(chromed != null && chromed.isAlive(), "chromed warden added");
        helper.assertValueEqual(chromed.getPose(), Pose.EMERGING, "rises out of the ground");
        helper.assertFalse(chromed.implants().isEmpty(), "chromed");
        helper.succeed();
    }
}
