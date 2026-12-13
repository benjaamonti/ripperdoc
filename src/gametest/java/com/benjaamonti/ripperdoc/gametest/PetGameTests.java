package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.pet.PetCyberware;
import com.benjaamonti.ripperdoc.pet.PetImplant;
import com.benjaamonti.ripperdoc.pet.PetImplants;
import com.benjaamonti.ripperdoc.pet.PetImplants.Result;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PetGameTests {
    private PetGameTests() {}

    private static Wolf tamedWolf(GameTestHelper helper, Player owner) {
        Wolf wolf = helper.spawn(EntityType.WOLF, new BlockPos(0, 1, 0));
        wolf.tame(owner);
        wolf.setOrderedToSit(true);
        return wolf;
    }

    @GameTest(template = "empty")
    public static void petImplantsGoInByHandAndWork(GameTestHelper helper) {
        Player owner = helper.makeMockPlayer(GameType.SURVIVAL);
        Wolf wolf = tamedWolf(helper, owner);
        double armor = wolf.getAttributeValue(Attributes.ARMOR);
        double bite = wolf.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double speed = wolf.getAttributeValue(Attributes.MOVEMENT_SPEED);

        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PET_ARMOR_PLATING.get(), 2));
        //? if >=26.3 {
        /*owner.interactOn(wolf, InteractionHand.MAIN_HAND, wolf.position());
        *///?} else {
        owner.interactOn(wolf, InteractionHand.MAIN_HAND);
        //?}
        helper.assertTrue(PetImplants.get(wolf).has(PetImplant.ARMOR_PLATING), "using the plating on your wolf puts it in");
        helper.assertValueEqual(owner.getMainHandItem().getCount(), 1, "one plating used");
        helper.assertValueEqual(wolf.getAttributeValue(Attributes.ARMOR), armor + PetImplants.ARMOR_BONUS, "armor");
        //? if >=26.3 {
        /*owner.interactOn(wolf, InteractionHand.MAIN_HAND, wolf.position());
        *///?} else {
        owner.interactOn(wolf, InteractionHand.MAIN_HAND);
        //?}
        helper.assertValueEqual(owner.getMainHandItem().getCount(), 1, "a second plating doesn't go in");

        helper.assertValueEqual(PetImplants.install(owner, wolf, PetImplant.TITANIUM_JAW), Result.OK, "jaw");
        helper.assertValueEqual(PetImplants.install(owner, wolf, PetImplant.LEG_SERVOS), Result.OK, "servos");
        helper.assertValueEqual(wolf.getAttributeValue(Attributes.ATTACK_DAMAGE), bite + PetImplants.JAW_BONUS, "bite");
        helper.assertTrue(wolf.getAttributeValue(Attributes.MOVEMENT_SPEED) > speed * 1.25, "servos make it faster");

        Player stranger = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertValueEqual(PetImplants.install(stranger, wolf, PetImplant.NANITE_REGENERATOR), Result.NOT_YOURS,
                "only the owner can implant a pet");
        Wolf wild = helper.spawn(EntityType.WOLF, new BlockPos(1, 1, 1));
        helper.assertValueEqual(PetImplants.install(owner, wild, PetImplant.ARMOR_PLATING), Result.NOT_A_PET, "wild wolf");
        Parrot parrot = helper.spawn(EntityType.PARROT, new BlockPos(1, 1, 0));
        parrot.tame(owner);
        helper.assertValueEqual(PetImplants.install(owner, parrot, PetImplant.TITANIUM_JAW), Result.DOESNT_FIT,
                "a parrot doesn't bite");

        // Shears while sneaking take the last implant out and give it back.
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        owner.setShiftKeyDown(true);
        //? if >=26.3 {
        /*owner.interactOn(wolf, InteractionHand.MAIN_HAND, wolf.position());
        *///?} else {
        owner.interactOn(wolf, InteractionHand.MAIN_HAND);
        //?}
        helper.assertFalse(PetImplants.get(wolf).has(PetImplant.LEG_SERVOS), "servos came out");
        helper.assertTrue(owner.getInventory().countItem(ModItems.PET_LEG_SERVOS.get()) == 1, "servos given back");
        helper.assertValueEqual(wolf.getAttributeValue(Attributes.MOVEMENT_SPEED), speed, "speed back to normal");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void petImplantsAreSavedWithThePet(GameTestHelper helper) {
        Player owner = helper.makeMockPlayer(GameType.SURVIVAL);
        Wolf wolf = tamedWolf(helper, owner);
        PetImplants.install(owner, wolf, PetImplant.ARMOR_PLATING);
        PetImplants.install(owner, wolf, PetImplant.NANITE_REGENERATOR);
        //? if >=26.3 {
        /*net.minecraft.world.level.storage.TagValueOutput saved = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, helper.getLevel().registryAccess()); wolf.saveWithoutId(saved); CompoundTag tag = saved.buildResult();
        *///?} else {
        CompoundTag tag = wolf.saveWithoutId(new CompoundTag());
        //?}
        wolf.discard();

        //? if >=26.3 {
        /*Wolf loaded = EntityType.WOLF.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.LOAD);
        *///?} else {
        Wolf loaded = EntityType.WOLF.create(helper.getLevel());
        //?}
        //? if >=26.3 {
        /*loaded.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
        *///?} else {
        loaded.load(tag);
        //?}
        helper.assertValueEqual(loaded.getData(ModAttachments.PET_CYBERWARE),
                new PetCyberware(java.util.List.of(PetImplant.ARMOR_PLATING, PetImplant.NANITE_REGENERATOR)), "implants saved");
        helper.getLevel().addFreshEntity(loaded);
        helper.assertTrue(loaded.getAttributeValue(Attributes.ARMOR) >= PetImplants.ARMOR_BONUS, "plating works again after loading");
        loaded.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void naniteRegeneratorHealsAndImplantsDropOnDeath(GameTestHelper helper) {
        Player owner = helper.makeMockPlayer(GameType.SURVIVAL);
        Wolf wolf = tamedWolf(helper, owner);
        PetImplants.install(owner, wolf, PetImplant.NANITE_REGENERATOR);
        PetImplants.install(owner, wolf, PetImplant.TITANIUM_JAW);
        wolf.setHealth(4);
        helper.runAfterDelay(PetImplants.REGEN_INTERVAL * 2 + 2, () -> {
            helper.assertTrue(wolf.getHealth() >= 5, "the nanites healed it: " + wolf.getHealth());
            //? if >=26.3 {
            /*wolf.kill(helper.getLevel());
            *///?} else {
            wolf.kill();
            //?}
            helper.runAfterDelay(2, () -> {
                helper.assertItemEntityPresent(ModItems.PET_NANITE_REGENERATOR.get(), new BlockPos(0, 1, 0), 3);
                helper.assertItemEntityPresent(ModItems.PET_TITANIUM_JAW.get(), new BlockPos(0, 1, 0), 3);
                helper.succeed();
            });
        });
    }
}
