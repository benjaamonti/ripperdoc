package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class ModTags {
    /** Every fabrication component, so other mods can add their own. */
    public static final TagKey<Item> COMPONENTS =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(Ripperdoc.MOD_ID, "components"));

    /** What an arm cannon can be loaded with. */
    /** Blocks the metal detector picks up under you: metal ores and blocks of metal. */
    public static final TagKey<net.minecraft.world.level.block.Block> METAL_DETECTABLE =
            TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(Ripperdoc.MOD_ID, "metal_detectable"));

    public static final TagKey<Item> ARM_CANNON_AMMO =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(Ripperdoc.MOD_ID, "arm_cannon_ammo"));

    private ModTags() {}
}
