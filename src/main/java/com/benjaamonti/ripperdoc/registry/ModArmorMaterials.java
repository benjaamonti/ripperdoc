package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.bus.api.IEventBus;
//? if >=26.3 {
/*import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.neoforged.neoforge.common.Tags;
*///?} else {
import java.util.EnumMap;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
//?}

/** The clothes from the original: light armor, mostly for the look. */
public final class ModArmorMaterials {
    /** Durability factor of every piece, as in the original. */
    public static final int DURABILITY = 5;

    //? if >=26.3 {
    /*// Armor materials are plain values here, and how they look when worn comes from assets/ripperdoc/equipment.
    public static final ArmorMaterial MIRRORSHADES =
            material("mirrorshades", SoundEvents.ARMOR_EQUIP_GENERIC, Tags.BlockItems.GLASS_BLOCKS.item());
    public static final ArmorMaterial MIRRORSHADES_ROUND =
            material("mirrorshades_round", SoundEvents.ARMOR_EQUIP_GENERIC, Tags.BlockItems.GLASS_BLOCKS.item());
    public static final ArmorMaterial BIKER_JACKET =
            material("biker_jacket", SoundEvents.ARMOR_EQUIP_LEATHER, ItemTags.REPAIRS_LEATHER_ARMOR);
    public static final ArmorMaterial TRENCH_COAT =
            material("trench_coat", SoundEvents.ARMOR_EQUIP_LEATHER, ItemTags.REPAIRS_LEATHER_ARMOR);

    // Nothing to register: the materials aren't kept in a registry any more.
    public static void register(IEventBus modBus) {}

    private static ArmorMaterial material(String name, Holder<SoundEvent> sound, TagKey<Item> repair) {
        Map<ArmorType, Integer> defense = Map.of(ArmorType.BOOTS, 1, ArmorType.LEGGINGS, 2,
                ArmorType.CHESTPLATE, 3, ArmorType.HELMET, 1, ArmorType.BODY, 3);
        return new ArmorMaterial(DURABILITY, defense, 15, sound, 0.0f, 0.0f, repair,
                ResourceKey.create(EquipmentAssets.ROOT_ID, Ripperdoc.id(name)));
    }
    *///?} else {
    private static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, Ripperdoc.MOD_ID);

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> MIRRORSHADES =
            register("mirrorshades", SoundEvents.ARMOR_EQUIP_GENERIC, Items.GLASS, false);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> MIRRORSHADES_ROUND =
            register("mirrorshades_round", SoundEvents.ARMOR_EQUIP_GENERIC, Items.GLASS, false);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> BIKER_JACKET =
            register("biker_jacket", SoundEvents.ARMOR_EQUIP_LEATHER, Items.LEATHER, false);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> TRENCH_COAT =
            register("trench_coat", SoundEvents.ARMOR_EQUIP_LEATHER, Items.LEATHER, true);

    public static void register(IEventBus modBus) {
        MATERIALS.register(modBus);
    }

    private static DeferredHolder<ArmorMaterial, ArmorMaterial> register(String name, Holder<SoundEvent> sound, ItemLike repair, boolean dyeable) {
        return MATERIALS.register(name, () -> {
            EnumMap<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
            defense.put(ArmorItem.Type.BOOTS, 1);
            defense.put(ArmorItem.Type.LEGGINGS, 2);
            defense.put(ArmorItem.Type.CHESTPLATE, 3);
            defense.put(ArmorItem.Type.HELMET, 1);
            defense.put(ArmorItem.Type.BODY, 3);
            return new ArmorMaterial(defense, 15, sound, () -> Ingredient.of(repair),
                    List.of(new ArmorMaterial.Layer(Ripperdoc.id(name), "", dyeable)), 0.0f, 0.0f);
        });
    }
    //?}

    private ModArmorMaterials() {}
}
