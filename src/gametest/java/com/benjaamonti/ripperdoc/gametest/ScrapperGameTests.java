package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.Essential;
import com.benjaamonti.ripperdoc.cyberware.Wear;
import com.benjaamonti.ripperdoc.machine.ScrapperBlock;
import com.benjaamonti.ripperdoc.machine.ScrapperBlockEntity;
import com.benjaamonti.ripperdoc.registry.ModBlocks;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
//? if >=26.3 {
/*import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
*///?}

@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ScrapperGameTests {
    private ScrapperGameTests() {}

    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private static ScrapperBlockEntity scrapper(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.SCRAPPER.get());
        //? if >=26.3 {
        /*return helper.getBlockEntity(POS, ScrapperBlockEntity.class);
        *///?} else {
        return helper.getBlockEntity(POS);
        //?}
    }

    /** Runs the machine long enough to finish one implant. */
    private static void work(ScrapperBlockEntity scrapper) {
        for (int i = 0; i < ScrapperBlockEntity.ticks(); i++) scrapper.serverTick();
    }

    private static int count(ScrapperBlockEntity scrapper, Item item) {
        int total = 0;
        for (int i = 0; i < ScrapperBlockEntity.OUTPUTS; i++) {
            ItemStack stack = scrapper.items().getStackInSlot(ScrapperBlockEntity.FIRST_OUTPUT + i);
            if (stack.is(item)) total += stack.getCount();
        }
        return total;
    }

    @GameTest(template = "empty")
    public static void scrapperBreaksImplantsByTier(GameTestHelper helper) {
        ScrapperBlockEntity scrapper = scrapper(helper);
        scrapper.items().setStackInSlot(ScrapperBlockEntity.INPUT, new ItemStack(ModItems.HUDJACK.get()));
        scrapper.serverTick();
        helper.assertTrue(helper.getBlockState(POS).getValue(ScrapperBlock.LIT), "lights up while it works");
        work(scrapper);
        helper.assertTrue(scrapper.items().getStackInSlot(ScrapperBlockEntity.INPUT).isEmpty(), "the implant is gone");
        helper.assertValueEqual(count(scrapper, ModItems.BROKEN_CHIP.get()), 2, "a small part: 2 broken chips");

        scrapper.items().setStackInSlot(ScrapperBlockEntity.INPUT, new ItemStack(ModItems.CYBEREYES.get()));
        work(scrapper);
        helper.assertValueEqual(count(scrapper, ModItems.BROKEN_CHIP.get()), 4, "serious work: 2 more chips");
        helper.assertValueEqual(count(scrapper, ModItems.BURNT_CIRCUIT.get()), 1, "and a burnt circuit");

        scrapper.items().setStackInSlot(ScrapperBlockEntity.INPUT, new ItemStack(ModItems.TITANIUM_MANTIS_BLADE.get()));
        work(scrapper);
        helper.assertValueEqual(count(scrapper, ModItems.DAMAGED_CORE.get()), 1, "titanium work gives a damaged core");

        scrapper.items().setStackInSlot(ScrapperBlockEntity.INPUT, new ItemStack(ModItems.IRIDIUM_SKULL.get()));
        work(scrapper);
        helper.assertValueEqual(count(scrapper, ModItems.DAMAGED_CORE.get()), 3, "iridium work gives two cores");
        scrapper.serverTick();
        helper.assertFalse(helper.getBlockState(POS).getValue(ScrapperBlock.LIT), "goes dark when it's done");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void scrapperGivesLessForABrokenPart(GameTestHelper helper) {
        ScrapperBlockEntity scrapper = scrapper(helper);
        ItemStack battery = new ItemStack(ModItems.INTERNAL_BATTERY.get());
        Wear.set(battery, Wear.MAX);
        scrapper.items().setStackInSlot(ScrapperBlockEntity.INPUT, battery);
        work(scrapper);
        helper.assertValueEqual(count(scrapper, ModItems.BROKEN_CHIP.get()), 2, "a broken common part: one chip less");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void scrapperTakesOnlyImplantsAndWaitsForRoom(GameTestHelper helper) {
        ScrapperBlockEntity scrapper = scrapper(helper);
        //? if >=26.3 {
        /*helper.assertTrue(helper.getLevel().getCapability(Capabilities.Item.BLOCK, helper.absolutePos(POS), Direction.UP) != null,
                "hoppers and pipes can reach it");
        // The capability wraps the same handler, so its rules are checked through it.
        IItemHandler pipe = scrapper.automation();
        *///?} else {
        IItemHandler pipe = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(POS), Direction.UP);
        helper.assertTrue(pipe != null, "hoppers and pipes can reach it");
        //?}
        helper.assertValueEqual(pipe.insertItem(ScrapperBlockEntity.INPUT, new ItemStack(Items.DIRT), false).getCount(), 1, "no dirt");
        helper.assertValueEqual(pipe.insertItem(ScrapperBlockEntity.INPUT,
                new ItemStack(ModItems.naturalPart(Essential.EYES)), false).getCount(), 1, "nothing to salvage in a natural part");
        helper.assertValueEqual(pipe.insertItem(ScrapperBlockEntity.FIRST_OUTPUT, new ItemStack(ModItems.HUDJACK.get()), false).getCount(),
                1, "nothing goes into the output");
        helper.assertTrue(pipe.insertItem(ScrapperBlockEntity.INPUT, new ItemStack(ModItems.HUDJACK.get(), 2), false).isEmpty(), "implants go in");
        helper.assertTrue(pipe.extractItem(ScrapperBlockEntity.INPUT, 1, false).isEmpty(), "the implant can't be pulled back out");

        work(scrapper);
        helper.assertValueEqual(pipe.extractItem(ScrapperBlockEntity.FIRST_OUTPUT, 64, false).getCount(), 2, "scrap comes out");

        // Every output full of something else: it waits rather than lose anything.
        for (int i = 0; i < ScrapperBlockEntity.OUTPUTS; i++) {
            scrapper.items().setStackInSlot(ScrapperBlockEntity.FIRST_OUTPUT + i, new ItemStack(ModItems.DAMAGED_CORE.get(), 64));
        }
        work(scrapper);
        helper.assertValueEqual(scrapper.items().getStackInSlot(ScrapperBlockEntity.INPUT).getCount(), 1, "waits for room");
        helper.assertFalse(scrapper.isWorking(), "and doesn't start");
        helper.succeed();
    }

    //? if >=26.3 {
    /*@GameTest(template = "empty")
    public static void pipesThatBackOutLeaveTheScrapperAsItWas(GameTestHelper helper) {
        ScrapperBlockEntity scrapper = scrapper(helper);
        ResourceHandler<ItemResource> pipe = helper.getLevel().getCapability(Capabilities.Item.BLOCK, helper.absolutePos(POS), Direction.UP);
        helper.assertTrue(pipe != null, "hoppers and pipes can reach it");
        ItemResource hudjack = ItemResource.of(ModItems.HUDJACK.get());
        try (Transaction transaction = Transaction.openRoot()) {
            helper.assertValueEqual(pipe.insert(ScrapperBlockEntity.INPUT, hudjack, 2, transaction), 2, "a pipe can offer implants");
            helper.assertValueEqual(pipe.insert(ScrapperBlockEntity.INPUT, ItemResource.of(Items.DIRT), 1, transaction), 0, "but not dirt");
        }
        helper.assertTrue(scrapper.items().getStackInSlot(ScrapperBlockEntity.INPUT).isEmpty(), "a pipe that backs out leaves nothing behind");
        try (Transaction transaction = Transaction.openRoot()) {
            pipe.insert(ScrapperBlockEntity.INPUT, hudjack, 2, transaction);
            transaction.commit();
        }
        helper.assertValueEqual(scrapper.items().getStackInSlot(ScrapperBlockEntity.INPUT).getCount(), 2, "a pipe that goes through leaves them in");
        helper.succeed();
    }
    *///?}
}
