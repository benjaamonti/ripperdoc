package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager.InstallResult;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.entity.Cyberpsycho;
import com.benjaamonti.ripperdoc.fabrication.Components;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.npc.RipperdocNpc;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CyberpsychoGameTests {
    private CyberpsychoGameTests() {}

    @GameTest(template = "empty")
    public static void militaryGradeCostsLess(GameTestHelper helper) {
        ImplantItem generator = ModItems.METABOLIC_GENERATOR.get();
        ItemStack plain = new ItemStack(generator);
        ItemStack military = ImplantItem.militaryGrade(new ItemStack(generator));
        helper.assertFalse(ImplantItem.isMilitaryGrade(plain), "a plain implant isn't military-grade");
        helper.assertTrue(ImplantItem.isMilitaryGrade(military), "the copy is military-grade");
        helper.assertValueEqual(generator.humanityCost(plain), 5, "plain cost");
        helper.assertValueEqual(generator.humanityCost(military), 4, "military-grade cost");
        helper.assertFalse(military.getHoverName().getString().equals(plain.getHoverName().getString()),
                "the name says it's military-grade");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cyberpsychoDropsMilitaryChrome(GameTestHelper helper) {
        helper.assertFalse(Components.blueprintable().contains(ModItems.PSYCHO_DRIVE.get()),
                "the psycho drive can't be built from a blueprint");
        RandomSource random = RandomSource.create(42);
        for (int round = 0; round < 20; round++) {
            List<ItemStack> drops = Cyberpsycho.militaryDrops(random);
            helper.assertValueEqual(drops.size(), Cyberpsycho.MILITARY_DROPS, "number of drops");
            Set<Item> seen = new HashSet<>();
            for (ItemStack stack : drops) {
                helper.assertTrue(stack.getItem() instanceof ImplantItem, "drops are implants");
                helper.assertTrue(ImplantItem.isMilitaryGrade(stack), "drops are military-grade");
                helper.assertTrue(seen.add(stack.getItem()), "drops are distinct");
            }
        }

        BlockPos at = new BlockPos(2, 2, 2);
        Cyberpsycho psycho = helper.spawn(ModEntities.CYBERPSYCHO.get(), at);
        psycho.equip();
        helper.assertValueEqual((double) psycho.getMaxHealth(), Cyberpsycho.MAX_HEALTH, "max health");
        helper.assertTrue(psycho.getArmorValue() > 0, "its subdermal armor counts");
        //? if >=26.3 {
        /*psycho.kill(helper.getLevel());
        *///?} else {
        psycho.kill();
        //?}
        helper.succeedWhen(() -> {
            AABB box = new AABB(helper.absolutePos(at)).inflate(3);
            long military = helper.getLevel().getEntitiesOfClass(ItemEntity.class, box).stream()
                    .filter(item -> ImplantItem.isMilitaryGrade(item.getItem()))
                    .count();
            helper.assertTrue(military >= Cyberpsycho.MILITARY_DROPS, "it dropped its military-grade chrome");
        });
    }

    @GameTest(template = "empty")
    public static void cyberpsychoFrenziesBelowHalf(GameTestHelper helper) {
        Cyberpsycho psycho = helper.spawn(ModEntities.CYBERPSYCHO.get(), new BlockPos(2, 2, 2));
        psycho.equip();
        double speed = psycho.getAttributeValue(Attributes.MOVEMENT_SPEED);
        helper.assertFalse(psycho.isFrenzied(), "calm at full health");
        psycho.setHealth(psycho.getMaxHealth() / 2 - 1);
        helper.succeedWhen(() -> {
            helper.assertTrue(psycho.isFrenzied(), "frenzied below half health");
            helper.assertTrue(psycho.getAttributeValue(Attributes.MOVEMENT_SPEED) > speed,
                    "faster in a frenzy");
            psycho.discard();
        });
    }

    @GameTest(template = "empty")
    public static void psychoDriveRewardsKills(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.survivor(helper);
        try {
            helper.assertValueEqual(CyberwareManager.install(player, new ItemStack(ModItems.METABOLIC_GENERATOR.get())),
                    InstallResult.SUCCESS, "generator install");
            helper.assertValueEqual(CyberwareManager.install(player, new ItemStack(ModItems.PSYCHO_DRIVE.get())),
                    InstallResult.SUCCESS, "psycho drive install");
            helper.assertValueEqual(Implants.active(player, ModItems.PSYCHO_DRIVE), 1, "the drive is powered");
            player.setHealth(10);

            Pig pig = helper.spawn(EntityType.PIG, new BlockPos(1, 2, 1));
            pig.hurt(player.damageSources().playerAttack(player), 1000);

            helper.assertFalse(pig.isAlive(), "the pig died");
            helper.assertValueEqual(player.getHealth(), 14.0f, "the kill healed");
            helper.assertTrue(player.hasEffect(MobEffects.DAMAGE_BOOST), "the kill made them stronger");
            helper.assertTrue(player.hasEffect(MobEffects.MOVEMENT_SPEED), "the kill made them faster");
            helper.succeed();
        } finally {
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
    }

    // In a batch of its own, so no test next door spawns cyberpsychos while it runs. Batches reuse the same
    // ground, so cyberpsychos left over from earlier batches are cleared first: one within 64 blocks would
    // count as the one that was coming. The cyberpsycho arrives 10 to 20 blocks off, outside the test's
    // own chunks, so the chunks around are kept loaded for the length of the test.
    //? if >=26.3 {
    /*// Ticket types are registry entries now; the portal one keeps chunks loaded and ticking for 300 ticks, long enough.
    private static final TicketType ARRIVAL_AREA = TicketType.PORTAL;
    *///?} else {
    private static final TicketType<ChunkPos> ARRIVAL_AREA =
            TicketType.create("ripperdoc_cyberpsycho_arrival", Comparator.comparingLong(ChunkPos::toLong), 600);
    //?}

    @GameTest(template = "empty", timeoutTicks = 500, batch = "cyberpsycho_arrival")
    public static void busyClinicBringsACyberpsycho(GameTestHelper helper) {
        RipperdocNpc wanderer = helper.spawn(ModEntities.RIPPERDOC.get(), new BlockPos(0, 1, 0));
        for (int i = 0; i < 20; i++) wanderer.recordSale();
        helper.assertValueEqual(wanderer.psychoIn(), 0, "a wandering ripperdoc brings no cyberpsycho");
        wanderer.discard();

        RipperdocNpc doc = helper.spawn(ModEntities.RIPPERDOC.get(), new BlockPos(1, 1, 1));
        doc.settle(helper.absolutePos(new BlockPos(1, 1, 1)));
        for (int i = 0; i < 7; i++) doc.recordSale();
        helper.assertValueEqual(doc.psychoIn(), 0, "seven sales are not enough");
        doc.recordSale();
        helper.assertValueEqual(doc.psychoIn(), RipperdocNpc.PSYCHO_DELAY, "the eighth sale sends for one");

        Vec3 center = Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 1, 1)));
        //? if >=26.3 {
        /*ChunkPos chunk = ChunkPos.containing(BlockPos.containing(center));
        *///?} else {
        ChunkPos chunk = new ChunkPos(BlockPos.containing(center));
        //?}
        //? if >=26.3 {
        /*helper.getLevel().getChunkSource().addTicketWithRadius(ARRIVAL_AREA, chunk, 4);
        *///?} else {
        helper.getLevel().getChunkSource().addRegionTicket(ARRIVAL_AREA, chunk, 4, chunk);
        //?}
        // Cyberpsychos left by other tests can sit in chunks the ticket only now loads,
        // so clear the area once their entities are in and only then send for one.
        boolean[] sent = {false};
        helper.runAfterDelay(40, () -> {
            helper.getLevel().getEntitiesOfClass(Cyberpsycho.class, new AABB(center, center).inflate(80)).forEach(Cyberpsycho::discard);
            doc.setPsychoIn(20);
            sent[0] = true;
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(sent[0], "the area is cleared before one is sent for");
            List<Cyberpsycho> found = helper.getLevel().getEntitiesOfClass(Cyberpsycho.class, new AABB(center, center).inflate(32));
            helper.assertValueEqual(found.size(), 1, "one cyberpsycho came");
            double distance = found.get(0).position().distanceTo(center);
            helper.assertTrue(distance >= 8 && distance <= 22, "it came from out of sight, " + (int) distance + " blocks off");
            found.forEach(Cyberpsycho::discard);
            doc.discard();
        });
    }
}
