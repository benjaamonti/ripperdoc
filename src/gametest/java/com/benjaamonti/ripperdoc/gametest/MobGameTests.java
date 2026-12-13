package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.entity.CyberZombie;
import com.benjaamonti.ripperdoc.entity.ZombieWare;
import com.benjaamonti.ripperdoc.fabrication.Components;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MobGameTests {
    private MobGameTests() {}

    @GameTest(template = "empty")
    public static void cyberzombieGetsImplants(GameTestHelper helper) {
        CyberZombie zombie = helper.spawn(ModEntities.CYBERZOMBIE.get(), new BlockPos(0, 1, 0));
        zombie.makeBrute();
        zombie.equip(helper.getLevel().getRandom());
        List<ItemStack> implants = zombie.implants();
        helper.assertTrue(implants.size() >= 3 + ZombieWare.BRUTE_EXTRA - 1, "a brute carries several implants, got " + implants.size());
        for (ItemStack stack : implants) {
            ImplantItem implant = (ImplantItem) stack.getItem();
            for (List<ResourceLocation> group : implant.requires()) {
                helper.assertTrue(group.stream().anyMatch(id -> implants.stream().anyMatch(s -> s.is(BuiltInRegistries.ITEM.get(id)))),
                        BuiltInRegistries.ITEM.getKey(implant) + " is missing what it needs");
            }
        }
        helper.assertTrue(zombie.getAttributeValue(Attributes.MAX_HEALTH) >= 26.0, "brutes are tougher");
        helper.assertTrue(zombie.getAttributeValue(Attributes.SCALE) > 1.1, "brutes are bigger");
        helper.assertFalse(zombie.isBaby(), "brutes are grown");

        // Picked once: equipping again changes nothing, and saving keeps it all.
        int count = implants.size();
        zombie.equip(helper.getLevel().getRandom());
        helper.assertValueEqual(zombie.implants().size(), count, "implants picked once");
        //? if >=26.3 {
        /*net.minecraft.world.level.storage.TagValueOutput saved = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        *///?} else {
        CompoundTag tag = new CompoundTag();
        //?}
        //? if >=26.3 {
        /*zombie.saveWithoutId(saved); CompoundTag tag = saved.buildResult();
        *///?} else {
        zombie.addAdditionalSaveData(tag);
        //?}
        //? if >=26.3 {
        /*CyberZombie copy = ModEntities.CYBERZOMBIE.get().create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.LOAD);
        *///?} else {
        CyberZombie copy = ModEntities.CYBERZOMBIE.get().create(helper.getLevel());
        //?}
        //? if >=26.3 {
        /*copy.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
        *///?} else {
        copy.readAdditionalSaveData(tag);
        //?}
        helper.assertTrue(copy.isBrute(), "brute saved");
        helper.assertValueEqual(copy.implants().size(), count, "implants saved");
        zombie.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void gearCanBeTakenApart(GameTestHelper helper) {
        List<ItemStack> katana = Components.of(helper.getLevel(), ModItems.KATANA.get());
        helper.assertTrue(katana.stream().anyMatch(s -> s.is(Items.IRON_INGOT) && s.getCount() == 2), "katana gives iron");
        helper.assertTrue(Components.canDismantle(helper.getLevel(), new ItemStack(ModItems.TRENCH_COAT.get())), "trench coat can be taken apart");
        helper.assertFalse(Components.canDismantle(helper.getLevel(), new ItemStack(Items.IRON_SWORD)), "vanilla swords can't");
        helper.succeed();
    }
}
