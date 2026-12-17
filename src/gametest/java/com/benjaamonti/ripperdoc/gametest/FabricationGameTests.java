package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.fabrication.BlueprintItem;
import com.benjaamonti.ripperdoc.fabrication.Components;
import com.benjaamonti.ripperdoc.fabrication.EngineeringTableBlockEntity;
import com.benjaamonti.ripperdoc.fabrication.ScannerBlockEntity;
import com.benjaamonti.ripperdoc.fabrication.StorageBlockEntity;
import com.benjaamonti.ripperdoc.registry.ModBlocks;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FabricationGameTests {
    private static final BlockPos POS = new BlockPos(0, 1, 0);

    private FabricationGameTests() {}

    private static int partCount(EngineeringTableBlockEntity table) {
        int count = 0;
        for (int i = EngineeringTableBlockEntity.FIRST_PART; i < EngineeringTableBlockEntity.FIRST_PART + EngineeringTableBlockEntity.PARTS; i++) {
            ItemStack stack = table.items().getStackInSlot(i);
            if (!(stack.getItem() instanceof BlueprintItem)) count += stack.getCount();
        }
        return count;
    }

    @GameTest(template = "empty")
    public static void everyBuildableItemHasAnEngineeringRecipe(GameTestHelper helper) {
        for (var item : Components.blueprintable()) {
            helper.assertTrue(Components.recipe(helper.getLevel(), item) != null,
                    "no engineering recipe for " + BuiltInRegistries.ITEM.getKey(item));
        }
        List<ItemStack> monowire = Components.of(helper.getLevel(), ModItems.MONOWIRE.get());
        int total = monowire.stream().mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(monowire.size() == 4 && total == 6, "monowire recipe read from data, got " + monowire);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyEngineeringRecipeFitsTheTable(GameTestHelper helper) {
        // Each kind of component takes a part slot, and dismantling with paper needs one more for the blueprint.
        for (var item : Components.blueprintable()) {
            int kinds = Components.of(helper.getLevel(), item).size();
            helper.assertTrue(kinds < EngineeringTableBlockEntity.PARTS,
                    BuiltInRegistries.ITEM.getKey(item) + " needs " + kinds + " kinds of component, the table has room for "
                            + (EngineeringTableBlockEntity.PARTS - 1));
        }
        List<ItemStack> gun = Components.of(helper.getLevel(), ModItems.ARM_MACHINE_GUN.get());
        helper.assertTrue(gun.stream().anyMatch(part -> BuiltInRegistries.ITEM.getKey(part.getItem()).getPath().equals(Components.FULLERENE)),
                "the machine gun needs fullerene, got " + gun);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dismantlingGivesComponents(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.ENGINEERING_TABLE.get());
        //? if >=26.3 {
        /*EngineeringTableBlockEntity table = helper.getBlockEntity(POS, EngineeringTableBlockEntity.class);
        *///?} else {
        EngineeringTableBlockEntity table = helper.getBlockEntity(POS);
        //?}
        table.items().setStackInSlot(EngineeringTableBlockEntity.INPUT, new ItemStack(ModItems.CYBEREYES.get()));

        int full = Components.of(helper.getLevel(), ModItems.CYBEREYES.get()).stream().mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(table.dismantle(helper.getLevel().getRandom()), "dismantling should work");
        helper.assertTrue(table.items().getStackInSlot(EngineeringTableBlockEntity.INPUT).isEmpty(), "implant used up");
        int got = partCount(table);
        helper.assertTrue(got >= full - 2 && got < full, "lost one or two parts, got " + got + " of " + full);
        helper.assertFalse(table.dismantle(helper.getLevel().getRandom()), "nothing left to take apart");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dismantlingNeedsRoom(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.ENGINEERING_TABLE.get());
        //? if >=26.3 {
        /*EngineeringTableBlockEntity table = helper.getBlockEntity(POS, EngineeringTableBlockEntity.class);
        *///?} else {
        EngineeringTableBlockEntity table = helper.getBlockEntity(POS);
        //?}
        table.items().setStackInSlot(EngineeringTableBlockEntity.INPUT, new ItemStack(ModItems.CYBEREYES.get()));
        for (int i = 0; i < EngineeringTableBlockEntity.PARTS; i++) {
            table.items().setStackInSlot(EngineeringTableBlockEntity.FIRST_PART + i, new ItemStack(ModItems.BLUEPRINT.get()));
        }
        helper.assertFalse(table.dismantle(helper.getLevel().getRandom()), "no room for the parts");
        helper.assertFalse(table.items().getStackInSlot(EngineeringTableBlockEntity.INPUT).isEmpty(), "implant kept");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blueprintBuildsImplant(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.ENGINEERING_TABLE.get());
        //? if >=26.3 {
        /*EngineeringTableBlockEntity table = helper.getBlockEntity(POS, EngineeringTableBlockEntity.class);
        *///?} else {
        EngineeringTableBlockEntity table = helper.getBlockEntity(POS);
        //?}
        List<ItemStack> needs = Components.of(helper.getLevel(), ModItems.CYBEREYES.get());
        table.items().setStackInSlot(EngineeringTableBlockEntity.BLUEPRINT, BlueprintItem.of(ModItems.CYBEREYES.get()));
        helper.assertTrue(table.items().getStackInSlot(EngineeringTableBlockEntity.OUTPUT).isEmpty(), "no parts yet");

        for (int i = 0; i < needs.size(); i++) {
            ItemStack part = needs.get(i).copy();
            part.grow(1);
            table.items().setStackInSlot(EngineeringTableBlockEntity.FIRST_PART + i, part);
        }
        helper.assertTrue(table.items().getStackInSlot(EngineeringTableBlockEntity.OUTPUT).is(ModItems.CYBEREYES.get()), "cybereyes ready");

        table.items().extractItem(EngineeringTableBlockEntity.OUTPUT, 1, false);
        table.craft();
        for (int i = 0; i < needs.size(); i++) {
            helper.assertValueEqual(table.items().getStackInSlot(EngineeringTableBlockEntity.FIRST_PART + i).getCount(), 1, "one part left");
        }
        helper.assertTrue(table.items().getStackInSlot(EngineeringTableBlockEntity.OUTPUT).isEmpty(), "not enough for another");
        helper.assertFalse(table.items().getStackInSlot(EngineeringTableBlockEntity.BLUEPRINT).isEmpty(), "blueprint kept");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void scannerChanceGrowsWithCopies(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.SCANNER.get());
        //? if >=26.3 {
        /*ScannerBlockEntity scanner = helper.getBlockEntity(POS, ScannerBlockEntity.class);
        *///?} else {
        ScannerBlockEntity scanner = helper.getBlockEntity(POS);
        //?}
        helper.assertValueEqual(scanner.data().get(1), 0, "nothing to scan");
        scanner.items().setStackInSlot(ScannerBlockEntity.SCAN, new ItemStack(ModItems.CYBEREYES.get()));
        int one = scanner.data().get(1);
        scanner.items().setStackInSlot(ScannerBlockEntity.SCAN, new ItemStack(ModItems.CYBEREYES.get(), 64));
        int many = scanner.data().get(1);
        helper.assertTrue(one > 0 && many > one, "more copies raise the chance");
        helper.assertValueEqual(many, ScannerBlockEntity.MAX_CHANCE, "capped");
        helper.assertFalse(scanner.isItemValid(ScannerBlockEntity.SCAN, new ItemStack(Items.DIRT)), "only implants");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void componentBoxKeepsContents(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.COMPONENT_BOX.get());
        //? if >=26.3 {
        /*StorageBlockEntity box = helper.getBlockEntity(POS, StorageBlockEntity.class);
        *///?} else {
        StorageBlockEntity box = helper.getBlockEntity(POS);
        //?}
        ItemStack part = new ItemStack(BuiltInRegistries.ITEM.get(Ripperdoc.id(Components.ALL.get(0))), 5);
        helper.assertFalse(box.isItemValid(0, new ItemStack(Items.DIRT)), "only components");
        helper.assertTrue(box.isItemValid(0, part), "components fit");
        box.items().setStackInSlot(3, part);

        ItemContainerContents contents = box.collectComponents().get(DataComponents.CONTAINER);
        //? if >=26.3 {
        /*helper.assertTrue(contents != null && contents.nonEmptyItemCopyStream().anyMatch(s -> ItemStack.matches(s, part)), "contents go with the item");
        *///?} else {
        helper.assertTrue(contents != null && contents.nonEmptyStream().anyMatch(s -> ItemStack.matches(s, part)), "contents go with the item");
        //?}
        helper.succeed();
    }
}
