package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The clothes from the original: light armor, mostly for the look. */
public final class ModArmorMaterials {
    public static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, Ripperdoc.MOD_ID);

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> MIRRORSHADES =
            register("mirrorshades", SoundEvents.ARMOR_EQUIP_GENERIC, Items.GLASS, false);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> MIRRORSHADES_ROUND =
            register("mirrorshades_round", SoundEvents.ARMOR_EQUIP_GENERIC, Items.GLASS, false);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> BIKER_JACKET =
            register("biker_jacket", SoundEvents.ARMOR_EQUIP_LEATHER, Items.LEATHER, false);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> TRENCH_COAT =
            register("trench_coat", SoundEvents.ARMOR_EQUIP_LEATHER, Items.LEATHER, true);

    /** Durability factor of every piece, as in the original. */
    public static final int DURABILITY = 5;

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

    private ModArmorMaterials() {}
}
