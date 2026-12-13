package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.Essential;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.cyberware.Wear;
import com.benjaamonti.ripperdoc.npc.RipperdocNpc;
import com.benjaamonti.ripperdoc.npc.RipperdocPrices;
import com.benjaamonti.ripperdoc.npc.RipperdocPrices.Tier;
import com.benjaamonti.ripperdoc.npc.RipperdocService;
import com.benjaamonti.ripperdoc.npc.RipperdocService.Result;
import com.benjaamonti.ripperdoc.npc.RipperdocTrades;
import com.benjaamonti.ripperdoc.npc.RipperdocVisits;
import com.benjaamonti.ripperdoc.registry.ModDataComponents;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RipperdocGameTests {
    private RipperdocGameTests() {}

    private static void withPatient(GameTestHelper helper, BiConsumer<ServerPlayer, RipperdocNpc> test) {
        ServerPlayer player = TestPlayers.survivor(helper);
        try {
            RipperdocNpc npc = helper.spawn(ModEntities.RIPPERDOC.get(), new BlockPos(0, 1, 0));
            Vec3 at = helper.absoluteVec(new Vec3(1.5, 1, 0.5));
            player.moveTo(at.x, at.y, at.z, 0, 0);
            player.getInventory().clearContent();
            test.accept(player, npc);
            npc.discard();
            helper.succeed();
        } finally {
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
    }

    private static void give(ServerPlayer player, List<ItemStack> price, int extra) {
        for (ItemStack cost : price) player.getInventory().add(cost.copyWithCount(cost.getCount() + extra));
    }

    @GameTest(template = "empty")
    public static void ripperdocInstallsForMetalAndMobDrops(GameTestHelper helper) {
        withPatient(helper, (player, npc) -> {
            ItemStack eyes = new ItemStack(ModItems.CYBEREYES.get());
            List<ItemStack> price = RipperdocService.price(eyes);
            helper.assertValueEqual(price.size(), 2, "a metal and a mob drop");
            helper.assertTrue(price.stream().noneMatch(cost -> cost.is(Items.EMERALD)), "no emeralds");
            player.setItemInHand(InteractionHand.MAIN_HAND, eyes);
            give(player, price, 5);
            player.getInventory().add(new ItemStack(Items.EMERALD, 64));

            RipperdocService.Estimate estimate = RipperdocService.estimate(player, npc, eyes);
            helper.assertValueEqual(estimate.result(), Result.OK, "quote");
            helper.assertTrue(estimate.humanityAfter() < estimate.humanityNow(), "the quote shows the humanity it costs");
            helper.assertTrue(estimate.returned().stream().anyMatch(s -> s.is(ModItems.naturalPart(
                    Essential.EYES))), "the quote says the human eyes come out");

            helper.assertValueEqual(RipperdocService.install(player, npc, InteractionHand.MAIN_HAND), Result.OK, "install");
            helper.assertTrue(CyberwareManager.data(player).countInstalled(ModItems.CYBEREYES.get()) == 1, "cybereyes in");
            helper.assertValueEqual(player.getInventory().countItem(ModItems.CYBEREYES.get()), 0, "the implant was used");
            for (ItemStack cost : price) {
                helper.assertValueEqual(player.getInventory().countItem(cost.getItem()), 5, "paid " + cost.getItem());
            }
            helper.assertValueEqual(player.getInventory().countItem(Items.EMERALD), 64, "emeralds left alone");
            helper.assertValueEqual(player.getInventory().countItem(ModItems.naturalPart(
                    Essential.EYES)), 1, "got the old eyes back");
            helper.assertTrue(player.hasEffect(MobEffects.CONFUSION), "dizzy after a street install");
            helper.assertValueEqual(npc.sales(), 1, "counted as a sale");
        });
    }

    @GameTest(template = "empty")
    public static void ripperdocRefusesWhatTheyShould(GameTestHelper helper) {
        withPatient(helper, (player, npc) -> {
            ItemStack battery = new ItemStack(ModItems.INTERNAL_BATTERY.get());
            List<ItemStack> price = RipperdocService.price(battery);
            player.setItemInHand(InteractionHand.MAIN_HAND, battery);
            player.getInventory().add(new ItemStack(Items.EMERALD, 64));
            player.getInventory().add(price.get(0).copy());
            helper.assertValueEqual(RipperdocService.install(player, npc, InteractionHand.MAIN_HAND), Result.CANT_AFFORD,
                    "emeralds and half the price aren't enough");
            helper.assertValueEqual(player.getInventory().countItem(price.get(0).getItem()), price.get(0).getCount(), "nothing taken");
            helper.assertValueEqual(CyberwareManager.data(player).countInstalled(ModItems.INTERNAL_BATTERY.get()), 0, "not installed");

            player.getInventory().add(price.get(1).copy());
            Wear.set(battery, Wear.MAX);
            helper.assertValueEqual(RipperdocService.install(player, npc, InteractionHand.MAIN_HAND), Result.BROKEN, "broken part");
            Wear.set(battery, 0);

            player.moveTo(npc.getX() + 20, npc.getY(), npc.getZ());
            helper.assertValueEqual(RipperdocService.install(player, npc, InteractionHand.MAIN_HAND), Result.GONE, "too far");
            helper.assertValueEqual(player.getInventory().countItem(price.get(1).getItem()), price.get(1).getCount(), "still nothing taken");
        });
    }

    @GameTest(template = "empty")
    public static void ripperdocPricesGoUpWithThePart(GameTestHelper helper) {
        helper.assertValueEqual(RipperdocPrices.tier(ModItems.HUDJACK.get()), Tier.BASIC, "hudjack");
        helper.assertValueEqual(RipperdocPrices.tier(ModItems.INTERNAL_BATTERY.get()), Tier.COMMON, "internal battery");
        helper.assertValueEqual(RipperdocPrices.tier(ModItems.CYBEREYES.get()), Tier.ADVANCED, "cybereyes");
        helper.assertValueEqual(RipperdocPrices.tier(ModItems.ENDER_JAMMER.get()), Tier.PRO, "ender jammer");
        helper.assertValueEqual(RipperdocPrices.tier(ModItems.TITANIUM_MANTIS_BLADE.get()), Tier.ELITE, "titanium work");
        helper.assertValueEqual(RipperdocPrices.tier(ModItems.TITANIUM_CYBERARM_LEFT.get()), Tier.ELITE, "titanium arm");
        helper.assertValueEqual(RipperdocPrices.tier(ModItems.IRIDIUM_CYBERLEG_RIGHT.get()), Tier.IRIDIUM, "iridium leg");
        helper.assertValueEqual(RipperdocPrices.tier(ModItems.IRIDIUM_SKULL.get()), Tier.IRIDIUM, "iridium skull");

        Tier previous = null;
        for (Tier tier : Tier.values()) {
            helper.assertTrue(tier.fee().stream().noneMatch(cost -> cost.is(Items.EMERALD)), "no emeralds in " + tier);
            if (previous != null) {
                helper.assertFalse(tier.fee().get(0).is(previous.fee().get(0).getItem()), "a harder metal than " + previous);
            }
            for (int i = 0; i < 2; i++) {
                helper.assertTrue(tier.salePrice().get(i).getCount() > tier.fee().get(i).getCount()
                        || tier.fee().get(i).getCount() == 1 && tier.salePrice().get(i).getCount() == 2, "buying costs more");
            }
            previous = tier;
        }

        ItemStack scavenged = new ItemStack(ModItems.CYBEREYES.get());
        scavenged.set(ModDataComponents.SCAVENGED.get(), true);
        helper.assertValueEqual(RipperdocService.price(scavenged).get(0).getCount(),
                RipperdocService.price(new ItemStack(ModItems.CYBEREYES.get())).get(0).getCount(), "a scavenged part costs the same");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ripperdocHasWaresAndRemembersThem(GameTestHelper helper) {
        RipperdocNpc npc = helper.spawn(ModEntities.RIPPERDOC.get(), new BlockPos(0, 1, 0));
        boolean neuropozyne = false;
        boolean implant = false;
        for (MerchantOffer offer : npc.getOffers()) {
            if (offer.getResult().is(ModItems.NEUROPOZYNE.get())) neuropozyne = true;
            if (offer.getResult().getItem() instanceof ImplantItem) implant = true;
        }
        helper.assertTrue(neuropozyne, "sells neuropozyne");
        helper.assertTrue(implant, "sells a new implant");
        helper.assertFalse(RipperdocTrades.usesEmeralds(npc.getOffers()), "no emeralds in any trade");

        npc.setDespawnDelay(123);
        //? if >=26.3 {
        /*net.minecraft.world.level.storage.TagValueOutput saved = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, helper.getLevel().registryAccess()); npc.saveWithoutId(saved); CompoundTag tag = saved.buildResult();
        *///?} else {
        CompoundTag tag = npc.saveWithoutId(new CompoundTag());
        //?}
        //? if >=26.3 {
        /*RipperdocNpc loaded = ModEntities.RIPPERDOC.get().create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.LOAD);
        *///?} else {
        RipperdocNpc loaded = ModEntities.RIPPERDOC.get().create(helper.getLevel());
        //?}
        //? if >=26.3 {
        /*loaded.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
        *///?} else {
        loaded.load(tag);
        //?}
        helper.assertValueEqual(loaded.despawnDelay(), 123, "despawn delay saved");
        helper.assertValueEqual(loaded.getOffers().size(), npc.getOffers().size(), "the same wares after loading");
        npc.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ripperdocVisitsOnOpenGround(GameTestHelper helper) {
        BlockPos near = helper.absolutePos(new BlockPos(0, 1, 0));
        RipperdocNpc npc = RipperdocVisits.visit(helper.getLevel(), near, helper.getLevel().getRandom());
        helper.assertTrue(npc != null, "found somewhere to stand");
        helper.assertValueEqual(npc.despawnDelay(), RipperdocVisits.STAY, "a visit lasts two days");
        helper.assertFalse(npc.isResident(), "a visitor isn't resident");
        npc.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void residentRipperdocStaysHomeAndRestocks(GameTestHelper helper) {
        RipperdocNpc npc = helper.spawn(ModEntities.RIPPERDOC.get(), new BlockPos(0, 1, 0));
        BlockPos home = helper.absolutePos(new BlockPos(0, 1, 0));
        npc.settle(home);
        helper.assertTrue(npc.isResident(), "settled");
        helper.assertTrue(npc.isPersistenceRequired(), "a resident never despawns");
        //? if >=26.3 {
        /*helper.assertValueEqual(npc.getHomePosition(), home, "stays near home");
        *///?} else {
        helper.assertValueEqual(npc.getRestrictCenter(), home, "stays near home");
        //?}

        MerchantOffer first = npc.getOffers().get(0);
        while (!first.isOutOfStock()) first.increaseUses();
        npc.restock();
        helper.assertFalse(first.isOutOfStock(), "restocked");

        //? if >=26.3 {
        /*net.minecraft.world.level.storage.TagValueOutput saved = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, helper.getLevel().registryAccess()); npc.saveWithoutId(saved); CompoundTag tag = saved.buildResult();
        *///?} else {
        CompoundTag tag = npc.saveWithoutId(new CompoundTag());
        //?}
        //? if >=26.3 {
        /*RipperdocNpc loaded = ModEntities.RIPPERDOC.get().create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.LOAD);
        *///?} else {
        RipperdocNpc loaded = ModEntities.RIPPERDOC.get().create(helper.getLevel());
        //?}
        //? if >=26.3 {
        /*loaded.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
        *///?} else {
        loaded.load(tag);
        //?}
        helper.assertTrue(loaded.isResident(), "still resident after loading");
        helper.assertValueEqual(loaded.home(), home, "home saved");
        //? if >=26.3 {
        /*helper.assertValueEqual(loaded.getHomePosition(), home, "still kept near home after loading");
        *///?} else {
        helper.assertValueEqual(loaded.getRestrictCenter(), home, "still kept near home after loading");
        //?}
        npc.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ripperdocSavedWithEmeraldTradesGetsNewOnes(GameTestHelper helper) {
        RipperdocNpc npc = helper.spawn(ModEntities.RIPPERDOC.get(), new BlockPos(0, 1, 0));
        npc.getOffers().add(new MerchantOffer(new ItemCost(Items.EMERALD, 4), new ItemStack(ModItems.NEUROPOZYNE.get()), 6, 5, 0.05f));
        //? if >=26.3 {
        /*net.minecraft.world.level.storage.TagValueOutput saved = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, helper.getLevel().registryAccess()); npc.saveWithoutId(saved); CompoundTag tag = saved.buildResult();
        *///?} else {
        CompoundTag tag = npc.saveWithoutId(new CompoundTag());
        //?}
        //? if >=26.3 {
        /*RipperdocNpc loaded = ModEntities.RIPPERDOC.get().create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.LOAD);
        *///?} else {
        RipperdocNpc loaded = ModEntities.RIPPERDOC.get().create(helper.getLevel());
        //?}
        //? if >=26.3 {
        /*loaded.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
        *///?} else {
        loaded.load(tag);
        //?}
        helper.assertFalse(loaded.getOffers().isEmpty(), "has wares");
        helper.assertFalse(RipperdocTrades.usesEmeralds(loaded.getOffers()), "the old emerald trades were replaced");
        npc.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void clinicIsInTheWorldgen(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        var id = Ripperdoc.id("clinic");
        //? if >=26.3 {
        /*helper.assertTrue(access.lookupOrThrow(Registries.STRUCTURE).containsKey(id), "clinic structure");
        *///?} else {
        helper.assertTrue(access.registryOrThrow(Registries.STRUCTURE).containsKey(id), "clinic structure");
        //?}
        //? if >=26.3 {
        /*helper.assertTrue(access.lookupOrThrow(Registries.STRUCTURE_SET).containsKey(id), "clinic structure set");
        *///?} else {
        helper.assertTrue(access.registryOrThrow(Registries.STRUCTURE_SET).containsKey(id), "clinic structure set");
        //?}
        //? if >=26.3 {
        /*var biomes = access.lookupOrThrow(Registries.BIOME)
        *///?} else {
        var biomes = access.registryOrThrow(Registries.BIOME)
        //?}
                //? if >=26.3 {
                /*.get(TagKey.create(Registries.BIOME, Ripperdoc.id("has_structure/clinic")));
                *///?} else {
                .getTag(TagKey.create(Registries.BIOME, Ripperdoc.id("has_structure/clinic")));
                //?}
        helper.assertTrue(biomes.isPresent() && biomes.get().size() > 0, "clinic biomes");
        helper.succeed();
    }
}
