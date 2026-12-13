package com.benjaamonti.ripperdoc.item;

import com.benjaamonti.ripperdoc.Ripperdoc;
import net.minecraft.core.registries.BuiltInRegistries;
//? if >=26.3 {
/*import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
*///?} else {
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
//?}

/** An iron-grade sword with a chrome edge. It's repaired with Chrome Plating. */
//? if >=26.3 {
/*public class KatanaItem extends Item {
    public KatanaItem(Properties properties) {
        // Chrome plating is registered before the katana, so it can be looked up here.
        super(properties.sword(ToolMaterial.IRON, 3, -2.4f)
                .repairable(BuiltInRegistries.ITEM.get(Ripperdoc.id("chrome_plating"))));
    }
}
*///?} else {
public class KatanaItem extends SwordItem {
    public KatanaItem(Properties properties) {
        super(Tiers.IRON, properties.attributes(SwordItem.createAttributes(Tiers.IRON, 3, -2.4f)));
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
        return repairCandidate.is(BuiltInRegistries.ITEM.get(Ripperdoc.id("chrome_plating")));
    }
}
//?}
