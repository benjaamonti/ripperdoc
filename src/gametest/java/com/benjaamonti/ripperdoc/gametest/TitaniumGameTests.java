package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.registry.ModBlocks;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TitaniumGameTests {
    private static final BlockPos POS = new BlockPos(0, 1, 0);

    private TitaniumGameTests() {}

    private static List<ItemStack> drops(GameTestHelper helper, BlockState state, ItemStack tool) {
        ServerLevel level = helper.getLevel();
        return Block.getDrops(state, level, helper.absolutePos(POS), null, null, tool);
    }

    @GameTest(template = "empty")
    public static void titaniumOreDropsRawTitanium(GameTestHelper helper) {
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        ItemStack silk = new ItemStack(Items.IRON_PICKAXE);
        silk.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.SILK_TOUCH), 1);
        for (Block ore : List.of(ModBlocks.TITANIUM_ORE.get(), ModBlocks.DEEPSLATE_TITANIUM_ORE.get())) {
            BlockState state = ore.defaultBlockState();
            helper.assertTrue(state.requiresCorrectToolForDrops(), "titanium ore needs the right tool");
            helper.assertTrue(pickaxe.isCorrectToolForDrops(state), "an iron pickaxe mines titanium ore");
            helper.assertFalse(new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(state),
                    "a stone pickaxe doesn't mine titanium ore");

            List<ItemStack> plain = drops(helper, state, pickaxe);
            helper.assertTrue(plain.size() == 1 && plain.get(0).is(ModItems.RAW_TITANIUM.get()),
                    "an ore drops raw titanium, got " + plain);
            List<ItemStack> kept = drops(helper, state, silk);
            helper.assertTrue(kept.size() == 1 && kept.get(0).is(ore.asItem()),
                    "silk touch keeps the ore, got " + kept);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void titaniumSmeltsIntoIngots(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (ItemStack input : List.of(new ItemStack(ModItems.RAW_TITANIUM.get()),
                new ItemStack(ModBlocks.TITANIUM_ORE_ITEM.get()), new ItemStack(ModBlocks.DEEPSLATE_TITANIUM_ORE_ITEM.get()))) {
            for (var type : List.of(RecipeType.SMELTING, RecipeType.BLASTING)) {
                //? if >=26.3 {
                /*var recipe = level.recipeAccess().getRecipeFor(type, new SingleRecipeInput(input), level);
                *///?} else {
                var recipe = level.getRecipeManager().getRecipeFor(type, new SingleRecipeInput(input), level);
                //?}
                helper.assertTrue(recipe.isPresent(), "no " + type + " recipe for " + input);
                //? if >=26.3 {
                /*ItemStack result = recipe.get().value().assemble(new SingleRecipeInput(input));
                *///?} else {
                ItemStack result = recipe.get().value().getResultItem(level.registryAccess());
                //?}
                helper.assertTrue(result.is(ModItems.TITANIUM_INGOT.get()), input + " smelts into " + result);
            }
        }
        for (String id : List.of("titanium_block", "raw_titanium_block", "titanium_ingot_from_titanium_block", "raw_titanium")) {
            //? if >=26.3 {
            /*helper.assertTrue(level.recipeAccess().byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, Ripperdoc.id(id))).isPresent(), "missing recipe " + id);
            *///?} else {
            helper.assertTrue(level.getRecipeManager().byKey(Ripperdoc.id(id)).isPresent(), "missing recipe " + id);
            //?}
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void titaniumHasCommonTags(GameTestHelper helper) {
        helper.assertTrue(new ItemStack(ModItems.TITANIUM_INGOT.get()).is(ItemTags.create(ResourceLocation.parse("c:ingots/titanium"))),
                "titanium ingot in c:ingots/titanium");
        helper.assertTrue(new ItemStack(ModItems.RAW_TITANIUM.get()).is(ItemTags.create(ResourceLocation.parse("c:raw_materials/titanium"))),
                "raw titanium in c:raw_materials/titanium");
        for (Block ore : List.of(ModBlocks.TITANIUM_ORE.get(), ModBlocks.DEEPSLATE_TITANIUM_ORE.get())) {
            helper.assertTrue(ore.defaultBlockState().is(BlockTags.create(ResourceLocation.parse("c:ores/titanium"))),
                    "ore block in c:ores/titanium");
            helper.assertTrue(new ItemStack(ore).is(ItemTags.create(ResourceLocation.parse("c:ores/titanium"))),
                    "ore item in c:ores/titanium");
        }
        helper.assertTrue(ModBlocks.TITANIUM_BLOCK.get().defaultBlockState().is(BlockTags.BEACON_BASE_BLOCKS),
                "titanium block works under a beacon");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void titaniumOreGeneratesInTheOverworld(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        ResourceKey<PlacedFeature> key = ResourceKey.create(Registries.PLACED_FEATURE, Ripperdoc.id("ore_titanium"));
        //? if >=26.3 {
        /*var feature = access.lookupOrThrow(Registries.PLACED_FEATURE).get(key);
        *///?} else {
        var feature = access.registryOrThrow(Registries.PLACED_FEATURE).getHolder(key);
        //?}
        helper.assertTrue(feature.isPresent(), "titanium ore feature registered");
        for (var biome : List.of(Biomes.PLAINS, Biomes.DEEP_DARK, Biomes.DESERT)) {
            //? if >=26.3 {
            /*var features = access.lookupOrThrow(Registries.BIOME).getOrThrow(biome).value()
            *///?} else {
            var features = access.registryOrThrow(Registries.BIOME).getHolderOrThrow(biome).value()
            //?}
                    .getGenerationSettings().features().get(GenerationStep.Decoration.UNDERGROUND_ORES.ordinal());
            //? if >=26.3 {
            /*helper.assertTrue(features.contains(feature.get()), "titanium ore generates in " + biome.identifier());
            *///?} else {
            helper.assertTrue(features.contains(feature.get()), "titanium ore generates in " + biome.location());
            //?}
        }
        //? if >=26.3 {
        /*var nether = access.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.NETHER_WASTES).value()
        *///?} else {
        var nether = access.registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.NETHER_WASTES).value()
        //?}
                .getGenerationSettings().features();
        helper.assertFalse(nether.stream().anyMatch(set -> set.contains(feature.get())), "no titanium in the Nether");
        helper.succeed();
    }
}
