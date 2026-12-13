package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.entity.Cyberpsycho;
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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.phys.AABB;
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

    private static boolean allScrap(List<ItemStack> price) {
        return !price.isEmpty() && price.stream().allMatch(RipperdocPrices::isScrap);
    }

    @GameTest(template = "empty")
    public static void ripperdocInstallsSmallPartsForScrap(GameTestHelper helper) {
        withPatient(helper, (player, npc) -> {
            ItemStack battery = new ItemStack(ModItems.INTERNAL_BATTERY.get());
            List<ItemStack> price = RipperdocService.price(battery);
            helper.assertTrue(allScrap(price), "the fee is scrap");
            helper.assertTrue(price.size() == 1 && price.get(0).is(ModItems.BROKEN_CHIP.get()) && price.get(0).getCount() == 4,
                    "a common part costs 4 broken chips");
            player.setItemInHand(InteractionHand.MAIN_HAND, battery);
            give(player, price, 5);
            player.getInventory().add(new ItemStack(Items.EMERALD, 64));
            player.getInventory().add(new ItemStack(Items.IRON_INGOT, 64));

            RipperdocService.Estimate estimate = RipperdocService.estimate(player, npc, battery);
            helper.assertValueEqual(estimate.result(), Result.OK, "quote");
            // 5 humanity in a chamber, half again on the street, rounded up.
            helper.assertValueEqual(estimate.streetExtra(), 3, "street work costs more humanity");
            helper.assertValueEqual(estimate.humanityNow() - estimate.humanityAfter(), 8, "humanity the quote shows");

            helper.assertValueEqual(RipperdocService.install(player, npc, InteractionHand.MAIN_HAND), Result.OK, "install");
            var installed = CyberwareManager.data(player).entries().stream()
                    .filter(entry -> entry.stack().is(ModItems.INTERNAL_BATTERY.get())).toList();
            helper.assertValueEqual(installed.size(), 1, "battery in");
            helper.assertTrue(ImplantItem.isStreetInstalled(installed.get(0).stack()), "marked as street work");
            helper.assertValueEqual(player.getInventory().countItem(ModItems.INTERNAL_BATTERY.get()), 0, "the implant was used");
            helper.assertValueEqual(player.getInventory().countItem(ModItems.BROKEN_CHIP.get()), 5, "paid in chips");
            helper.assertValueEqual(player.getInventory().countItem(Items.EMERALD), 64, "emeralds left alone");
            helper.assertValueEqual(player.getInventory().countItem(Items.IRON_INGOT), 64, "metal left alone");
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
            player.getInventory().add(new ItemStack(Items.DIAMOND, 64));
            player.getInventory().add(price.get(0).copyWithCount(price.get(0).getCount() - 1));
            helper.assertValueEqual(RipperdocService.install(player, npc, InteractionHand.MAIN_HAND), Result.CANT_AFFORD,
                    "emeralds, diamonds and one chip short aren't enough");
            helper.assertValueEqual(player.getInventory().countItem(price.get(0).getItem()), price.get(0).getCount() - 1, "nothing taken");
            helper.assertValueEqual(CyberwareManager.data(player).countInstalled(ModItems.INTERNAL_BATTERY.get()), 0, "not installed");

            player.getInventory().add(price.get(0).copyWithCount(1));
            Wear.set(battery, Wear.MAX);
            helper.assertValueEqual(RipperdocService.install(player, npc, InteractionHand.MAIN_HAND), Result.BROKEN, "broken part");
            Wear.set(battery, 0);

            for (var big : List.of(ModItems.CYBEREYES, ModItems.CYBERARM_RIGHT, ModItems.TITANIUM_MANTIS_BLADE, ModItems.IRIDIUM_SKULL)) {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(big.get()));
                helper.assertValueEqual(RipperdocService.install(player, npc, InteractionHand.MAIN_HAND), Result.TOO_BIG,
                        big.getId() + " needs a chamber");
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, battery);

            player.moveTo(npc.getX() + 20, npc.getY(), npc.getZ());
            helper.assertValueEqual(RipperdocService.install(player, npc, InteractionHand.MAIN_HAND), Result.GONE, "too far");
            helper.assertValueEqual(player.getInventory().countItem(price.get(0).getItem()), price.get(0).getCount(), "still nothing taken");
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

        helper.assertTrue(RipperdocPrices.streetInstallable(ModItems.HUDJACK.get()), "a small part goes in on the street");
        helper.assertTrue(RipperdocPrices.streetInstallable(ModItems.INTERNAL_BATTERY.get()), "so does a common one");
        helper.assertFalse(RipperdocPrices.streetInstallable(ModItems.CYBEREYES.get()), "cybereyes need a chamber");
        helper.assertFalse(RipperdocPrices.streetInstallable(ModItems.COPPER_CYBERARM_RIGHT.get()), "so does any cyberlimb");

        int previousRarest = -1;
        for (Tier tier : Tier.values()) {
            helper.assertTrue(allScrap(tier.fee()), tier + " fee is scrap");
            helper.assertTrue(allScrap(tier.salePrice()), tier + " sale price is scrap");
            helper.assertTrue(tier.fee().size() <= 2 && tier.salePrice().size() <= 2, "fits in a trade");
            for (int i = 0; i < tier.fee().size(); i++) {
                helper.assertTrue(tier.salePrice().get(i).getCount() > tier.fee().get(i).getCount(), tier + ": buying costs more");
            }
            int pieces = tier.scrap().stream().mapToInt(ItemStack::getCount).sum();
            helper.assertTrue(pieces >= 2 && pieces <= 3, tier + " breaks into 2 or 3 pieces, not " + pieces);
            int rarest = rarest(tier.fee());
            helper.assertTrue(rarest >= previousRarest, tier + " costs scrap at least as rare as the tier below");
            previousRarest = rarest;
            boolean core = tier.scrap().stream().anyMatch(s -> s.is(ModItems.DAMAGED_CORE.get()));
            helper.assertValueEqual(core, tier == Tier.ELITE || tier == Tier.IRIDIUM, tier + " gives a core only from top work");
        }

        ItemStack scavenged = new ItemStack(ModItems.CYBEREYES.get());
        scavenged.set(ModDataComponents.SCAVENGED.get(), true);
        helper.assertValueEqual(RipperdocService.price(scavenged).get(0).getCount(),
                RipperdocService.price(new ItemStack(ModItems.CYBEREYES.get())).get(0).getCount(), "a scavenged part costs the same");
        helper.succeed();
    }

    /** 0 for broken chips, 1 for burnt circuits, 2 for damaged cores. */
    private static int rarest(List<ItemStack> price) {
        int rarest = 0;
        for (ItemStack cost : price) {
            if (cost.is(ModItems.BURNT_CIRCUIT.get())) rarest = Math.max(rarest, 1);
            if (cost.is(ModItems.DAMAGED_CORE.get())) rarest = Math.max(rarest, 2);
        }
        return rarest;
    }

    @GameTest(template = "empty")
    public static void streetWorkCostsMoreHumanityButNotInAChamber(GameTestHelper helper) {
        ImplantItem battery = ModItems.INTERNAL_BATTERY.get();
        ItemStack plain = new ItemStack(battery);
        ItemStack street = ImplantItem.streetInstalled(plain);
        helper.assertValueEqual(battery.humanityCost(plain), 5, "chamber cost");
        helper.assertValueEqual(battery.humanityCost(street), 8, "street cost: half again, rounded up");
        ItemStack hudjack = ImplantItem.streetInstalled(new ItemStack(ModItems.HUDJACK.get()));
        int base = ModItems.HUDJACK.get().humanityCost(new ItemStack(ModItems.HUDJACK.get()));
        helper.assertTrue(ModItems.HUDJACK.get().humanityCost(hudjack) >= base + 1, "always at least one more");

        ServerPlayer player = TestPlayers.survivor(helper);
        try {
            var data = CyberwareManager.ensureInitialized(player);
            var outcome = com.benjaamonti.ripperdoc.surgery.SurgeryPlan.simulate(data, List.of(), List.of(street), data.maxHumanity());
            var put = outcome.body().entries().stream().filter(entry -> entry.stack().is(battery)).findFirst().orElseThrow();
            helper.assertFalse(ImplantItem.isStreetInstalled(put.stack()), "a Surgery Chamber puts it in properly again");
            helper.assertValueEqual(data.humanity() - outcome.humanity(), 5, "and it costs the chamber price");
        } finally {
            player.level().getServer().getPlayerList().remove(player);
        }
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
        helper.assertFalse(RipperdocTrades.outdated(npc.getOffers()), "every trade takes scrap");
        for (MerchantOffer offer : npc.getOffers()) {
            helper.assertTrue(RipperdocPrices.isScrap(offer.getBaseCostA()), "paid in scrap: " + offer.getBaseCostA());
            helper.assertTrue(offer.getCostB().isEmpty() || RipperdocPrices.isScrap(offer.getCostB()), "paid in scrap: " + offer.getCostB());
        }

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
    public static void ripperdocSavedWithOldTradesGetsNewOnes(GameTestHelper helper) {
        for (Item old : List.of(Items.EMERALD, Items.IRON_INGOT)) {
            RipperdocNpc npc = helper.spawn(ModEntities.RIPPERDOC.get(), new BlockPos(0, 1, 0));
            npc.getOffers().add(new MerchantOffer(new ItemCost(old, 4), new ItemStack(ModItems.NEUROPOZYNE.get()), 6, 5, 0.05f));
            helper.assertTrue(RipperdocTrades.outdated(npc.getOffers()), "a trade for " + old + " is outdated");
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
            helper.assertFalse(RipperdocTrades.outdated(loaded.getOffers()), "the old " + old + " trades were replaced");
            npc.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cyberpsychoDropsMetalAndScrap(GameTestHelper helper) {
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
            var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, box);
            helper.assertValueEqual(count(drops, ModItems.IRIDIUM_INGOT.get()), 1, "one iridium ingot");
            int titanium = count(drops, ModItems.TITANIUM_INGOT.get());
            helper.assertTrue(titanium >= 2 && titanium <= 4, "some titanium, not " + titanium);
            int chips = count(drops, ModItems.BROKEN_CHIP.get());
            helper.assertTrue(chips >= 3 && chips <= 5, "a handful of chips, not " + chips);
            int circuits = count(drops, ModItems.BURNT_CIRCUIT.get());
            helper.assertTrue(circuits >= 1 && circuits <= 2, "a circuit or two, not " + circuits);
            helper.assertValueEqual(count(drops, ModItems.DAMAGED_CORE.get()), 1, "one damaged core");
            helper.assertValueEqual(count(drops, ModItems.NEURAL_CORE.get()), 1, "its neural core");
            helper.assertValueEqual(count(drops, Items.EMERALD), 0, "no emeralds");
        });
    }

    private static int count(List<ItemEntity> drops, Item item) {
        return drops.stream().filter(drop -> drop.getItem().is(item)).mapToInt(drop -> drop.getItem().getCount()).sum();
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
