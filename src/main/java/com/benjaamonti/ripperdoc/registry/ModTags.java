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
    public static final TagKey<Item> ARM_CANNON_AMMO =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(Ripperdoc.MOD_ID, "arm_cannon_ammo"));

    private ModTags() {}
}
